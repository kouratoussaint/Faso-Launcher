package org.fasolauncher.app.core.apps

import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.fasolauncher.app.core.model.AppInfo
import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.search.TextNormalizer

/** État de chargement de la liste d'applications. */
sealed interface AppsState {
    data object Loading : AppsState
    data class Ready(val apps: List<AppInfo>) : AppsState
    data class Error(val message: String) : AppsState
}

/**
 * Source de vérité des applications installées et lançables, via [LauncherApps].
 * La liste est actualisée automatiquement après installation, mise à jour ou suppression
 * (LauncherApps.Callback) ; elle n'est jamais transmise hors de l'appareil.
 */
class AppsRepository(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val userManager = appContext.getSystemService(UserManager::class.java)
    private val collator = Collator.getInstance(Locale.FRENCH).apply { strength = Collator.PRIMARY }

    private val _state = MutableStateFlow<AppsState>(AppsState.Loading)
    val state: StateFlow<AppsState> = _state.asStateFlow()

    /** Paquets supprimés (pour nettoyer les raccourcis de l'accueil). */
    private val _removedPackages = MutableSharedFlow<Pair<String, Long>>(extraBufferCapacity = 16)
    val removedPackages: SharedFlow<Pair<String, Long>> = _removedPackages.asSharedFlow()

    private val infoByKey = ConcurrentHashMap<AppKey, LauncherActivityInfo>()
    private var refreshJob: Job? = null
    private var registered = false

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            _removedPackages.tryEmit(packageName to serialOf(user))
            scheduleRefresh()
        }
        override fun onPackageAdded(packageName: String, user: UserHandle) = scheduleRefresh()
        override fun onPackageChanged(packageName: String, user: UserHandle) = scheduleRefresh()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = scheduleRefresh()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = scheduleRefresh()
        override fun onPackagesSuspended(packageNames: Array<out String>, user: UserHandle) = scheduleRefresh()
        override fun onPackagesUnsuspended(packageNames: Array<out String>, user: UserHandle) = scheduleRefresh()
    }

    fun start() {
        if (!registered) {
            launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
            registered = true
        }
        scheduleRefresh(immediate = true)
    }

    fun refreshNow() = scheduleRefresh(immediate = true)

    private fun scheduleRefresh(immediate: Boolean = false) {
        refreshJob?.cancel()
        refreshJob = scope.launch(Dispatchers.Default) {
            // Regroupe les rafales d'événements (mise à jour de plusieurs paquets).
            if (!immediate) delay(250)
            runCatching { load() }
                .onSuccess { _state.value = AppsState.Ready(it) }
                .onFailure {
                    Log.w(TAG, "Chargement des applications impossible", it)
                    if (_state.value !is AppsState.Ready) _state.value = AppsState.Error(it.message.orEmpty())
                }
        }
    }

    private fun load(): List<AppInfo> {
        val result = ArrayList<AppInfo>()
        val fresh = HashMap<AppKey, LauncherActivityInfo>()
        val me = Process.myUserHandle()
        // Seuls les profils exposés au launcher par le système sont parcourus.
        for (user in launcherApps.profiles) {
            if (user != me && (userManager.isQuietModeEnabled(user) || !userManager.isUserUnlocked(user))) continue
            val serial = serialOf(user)
            val activities = runCatching { launcherApps.getActivityList(null, user) }.getOrElse { emptyList() }
            for (info in activities) {
                val component = info.componentName
                val key = AppKey(component.packageName, component.className, serial)
                val label = info.label?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: component.packageName
                val flags = info.applicationInfo.flags
                val isSystem = flags and ApplicationInfo.FLAG_SYSTEM != 0 && flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0
                fresh[key] = info
                result += AppInfo(
                    key = key,
                    label = label,
                    searchKey = TextNormalizer.normalize(label),
                    isOtherProfile = user != me,
                    isSystemApp = isSystem,
                )
            }
        }
        infoByKey.keys.retainAll(fresh.keys)
        infoByKey.putAll(fresh)
        result.sortWith { a, b ->
            val c = collator.compare(a.label, b.label)
            if (c != 0) c else a.key.flatten().compareTo(b.key.flatten())
        }
        return result
    }

    fun activityInfo(key: AppKey): LauncherActivityInfo? = infoByKey[key] ?: resolve(key)

    private fun resolve(key: AppKey): LauncherActivityInfo? {
        val user = userFor(key.userSerial) ?: return null
        return runCatching {
            launcherApps.resolveActivity(
                android.content.Intent(android.content.Intent.ACTION_MAIN)
                    .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
                    .setComponent(ComponentName(key.packageName, key.className)),
                user,
            )
        }.getOrNull()?.also { infoByKey[key] = it }
    }

    /** Première activité lançable d'un paquet (pour les raccourcis par défaut du dock). */
    fun firstActivityOf(packageName: String): AppKey? {
        val me = Process.myUserHandle()
        val info = runCatching { launcherApps.getActivityList(packageName, me) }.getOrNull()?.firstOrNull() ?: return null
        return AppKey(info.componentName.packageName, info.componentName.className, serialOf(me))
    }

    fun userFor(serial: Long): UserHandle? = userManager.getUserForSerialNumber(serial)

    /**
     * Vrai si le paquet est installé pour ce profil, faux s'il a été désinstallé, null si l'état est
     * inconnu (profil absent, verrouillé ou en pause) : dans ce cas aucun raccourci n'est supprimé.
     */
    fun isInstalled(key: AppKey): Boolean? {
        val user = userFor(key.userSerial) ?: return null
        if (user != Process.myUserHandle() && (userManager.isQuietModeEnabled(user) || !userManager.isUserUnlocked(user))) return null
        return try {
            launcherApps.getApplicationInfo(key.packageName, 0, user)
            true
        } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
            false
        } catch (_: SecurityException) {
            null
        }
    }

    /** Libellé système d'une activité (pour la disposition initiale). */
    fun labelOf(key: AppKey): String? = activityInfo(key)?.label?.toString()

    fun serialOf(user: UserHandle): Long = userManager.getSerialNumberForUser(user)

    fun currentApps(): List<AppInfo> = (state.value as? AppsState.Ready)?.apps.orEmpty()

    private companion object {
        const val TAG = "AppsRepository"
    }
}
