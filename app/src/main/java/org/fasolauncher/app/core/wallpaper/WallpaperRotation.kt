package org.fasolauncher.app.core.wallpaper

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/*
 * Changement automatique du fond d'écran (lot V2) — SANS travail en arrière-plan : aucune alarme,
 * aucune tâche planifiée. L'échéance est vérifiée quand l'accueil redevient visible ; si le délai
 * choisi est écoulé, le fond suivant de la source choisie est appliqué.
 */

/** Fonds parcourus : toutes les illustrations, une collection, ou les images importées. */
enum class RotationSource(val collection: WallpaperCollection?) {
    ALL(null),
    PATRIMOINE(WallpaperCollection.PATRIMOINE),
    CULTURE(WallpaperCollection.CULTURE),
    NATURE(WallpaperCollection.NATURE),
    ABSTRAIT(WallpaperCollection.ABSTRAIT),
    IMPORTED(null),
}

enum class RotationInterval(val hours: Int) { HOURLY(1), SIX_HOURS(6), DAILY(24) }

data class RotationSettings(
    val enabled: Boolean = false,
    val source: RotationSource = RotationSource.ALL,
    val interval: RotationInterval = RotationInterval.DAILY,
    val lockScreenToo: Boolean = false,
    val lastRef: String? = null,
    val lastAt: Long = 0L,
)

object RotationPlan {
    fun candidates(source: RotationSource, builtins: List<WallpaperSpec>, imported: List<String>): List<WallpaperRef> = when (source) {
        RotationSource.IMPORTED -> imported.sorted().map { WallpaperRef.Imported(it) }
        RotationSource.ALL -> builtins.map { WallpaperRef.Builtin(it.id) }
        else -> builtins.filter { it.collection == source.collection }.map { WallpaperRef.Builtin(it.id) }
    }

    /** Échéance atteinte ; une horloge revenue en arrière (heure modifiée) rend aussi l'échéance due. */
    fun isDue(s: RotationSettings, now: Long): Boolean =
        s.enabled && (s.lastAt == 0L || now < s.lastAt || now - s.lastAt >= s.interval.hours * HOUR_MS)

    /** Fond suivant le dernier appliqué (ordre stable, retour au début) ; le premier sinon. */
    fun next(candidates: List<WallpaperRef>, lastRef: String?): WallpaperRef? {
        if (candidates.isEmpty()) return null
        val i = candidates.indexOfFirst { it.encode() == lastRef }
        return candidates[(i + 1).mod(candidates.size)]
    }

    const val HOUR_MS = 60 * 60 * 1000L
}

private val Context.rotationStore: DataStore<Preferences> by preferencesDataStore(name = "wallpaper_rotation")

class WallpaperRotation(
    private val store: DataStore<Preferences>,
    private val wallpapers: WallpaperService,
    private val clock: () -> Long = System::currentTimeMillis,
    /** Un fond animé choisi par l'utilisateur suspend le changement automatique (jamais écrasé). */
    private val liveActive: () -> Boolean = { false },
) {
    constructor(context: Context, wallpapers: WallpaperService, liveActive: () -> Boolean) :
        this(context.applicationContext.rotationStore, wallpapers, liveActive = liveActive)

    private object Keys {
        val enabled = booleanPreferencesKey("enabled")
        val source = stringPreferencesKey("source")
        val interval = stringPreferencesKey("interval")
        val lock = booleanPreferencesKey("lock")
        val lastRef = stringPreferencesKey("last_ref")
        val lastAt = longPreferencesKey("last_at")
    }

    private val mutex = Mutex()

    val settings: Flow<RotationSettings> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            RotationSettings(
                enabled = p[Keys.enabled] ?: false,
                source = p[Keys.source]?.let { runCatching { RotationSource.valueOf(it) }.getOrNull() } ?: RotationSource.ALL,
                interval = p[Keys.interval]?.let { runCatching { RotationInterval.valueOf(it) }.getOrNull() } ?: RotationInterval.DAILY,
                lockScreenToo = p[Keys.lock] ?: false,
                lastRef = p[Keys.lastRef],
                lastAt = p[Keys.lastAt] ?: 0L,
            )
        }

    suspend fun setEnabled(on: Boolean) = store.edit {
        it[Keys.enabled] = on
        if (on) it[Keys.lastAt] = clock() // premier changement après le délai choisi
    }

    suspend fun setSource(source: RotationSource) = store.edit { it[Keys.source] = source.name }
    suspend fun setInterval(interval: RotationInterval) = store.edit { it[Keys.interval] = interval.name }
    suspend fun setLockScreenToo(on: Boolean) = store.edit { it[Keys.lock] = on }

    /** Pour les tests : simule un dernier changement à la date [at]. */
    @androidx.annotation.VisibleForTesting
    suspend fun markLastAt(at: Long) = store.edit { it[Keys.lastAt] = at }

    /** Applique le fond suivant si l'échéance est atteinte (appelé quand l'accueil devient visible). */
    suspend fun runIfDue(): WallpaperRef? = mutex.withLock {
        val s = settings.first()
        if (!RotationPlan.isDue(s, clock()) || liveActive()) null else applyNext(s)
    }

    /** Change immédiatement de fond (bouton « Changer maintenant »). */
    suspend fun rotateNow(): WallpaperRef? = mutex.withLock { applyNext(settings.first()) }

    private suspend fun applyNext(s: RotationSettings): WallpaperRef? {
        val candidates = RotationPlan.candidates(s.source, WallpaperCatalog.all(), wallpapers.importedFiles())
        val next = RotationPlan.next(candidates, s.lastRef) ?: return null
        val target = if (s.lockScreenToo) WallpaperTarget.BOTH else WallpaperTarget.HOME
        try {
            when (next) {
                is WallpaperRef.Builtin -> WallpaperCatalog.byId(next.id)?.let { wallpapers.applyBuiltin(it, target) } ?: return null
                is WallpaperRef.Imported -> wallpapers.applyImported(next.fileName, target)
            }
        } catch (_: WallpaperException) {
            return null
        } catch (_: SecurityException) {
            return null
        }
        store.edit {
            it[Keys.lastRef] = next.encode()
            it[Keys.lastAt] = clock()
        }
        return next
    }
}
