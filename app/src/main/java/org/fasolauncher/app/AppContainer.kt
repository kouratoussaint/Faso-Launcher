package org.fasolauncher.app

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fasolauncher.app.core.apps.AppsRepository
import org.fasolauncher.app.core.apps.DefaultApps
import org.fasolauncher.app.core.apps.IconCache
import org.fasolauncher.app.core.backup.BackupManager
import org.fasolauncher.app.core.catalog.CatalogRepository
import org.fasolauncher.app.core.data.DefaultEntry
import org.fasolauncher.app.core.data.FasoDatabase
import org.fasolauncher.app.core.data.GridSpec
import org.fasolauncher.app.core.data.HomeLayoutRepository
import org.fasolauncher.app.core.icons.IconResolver
import org.fasolauncher.app.core.net.HttpsGet
import org.fasolauncher.app.core.packs.PackRepository
import org.fasolauncher.app.core.prefs.SettingsRepository
import org.fasolauncher.app.core.sound.SoundEffects
import org.fasolauncher.app.core.system.AppLauncher
import org.fasolauncher.app.core.system.HomeRoleHelper
import org.fasolauncher.app.core.theme.ThemeApplier
import org.fasolauncher.app.core.wallpaper.ThumbnailCache
import org.fasolauncher.app.core.wallpaper.WallpaperRotation
import org.fasolauncher.app.core.wallpaper.WallpaperService
import org.fasolauncher.app.core.weather.WeatherRepository
import org.fasolauncher.app.core.widgets.WidgetHostManager

/** Conteneur de dépendances (injection manuelle, voir ADR 0001). */
class AppContainer(context: Context) {
    companion object {
        const val CLOCK_WIDGET = "clock"
    }

    private val appContext = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings by lazy { SettingsRepository(appContext) }
    val apps by lazy { AppsRepository(appContext, appScope).also { it.start() } }
    val icons by lazy { IconCache(appContext, apps) }
    val launcher by lazy { AppLauncher(appContext, apps) }
    val homeRole by lazy { HomeRoleHelper(appContext) }
    val defaultApps by lazy { DefaultApps(appContext, apps) }
    val iconResolver by lazy { IconResolver(defaultApps) }
    val wallpapers by lazy { WallpaperService(appContext) }
    val thumbnails by lazy { ThumbnailCache(wallpapers) }
    val themes by lazy { ThemeApplier(settings, wallpapers) }
    val customThemes by lazy { org.fasolauncher.app.core.theme.CustomThemeRepository(java.io.File(appContext.filesDir, "custom_themes.json")) }
    val database by lazy { FasoDatabase.build(appContext) }
    val widgets by lazy { WidgetHostManager(appContext) }
    val catalog by lazy { CatalogRepository(appContext, database.favoriteDao()) }
    val layout by lazy { HomeLayoutRepository(database) }
    val weather by lazy {
        WeatherRepository(appContext, userAgent)
    }
    private val userAgent = "FasoLauncher/${BuildConfig.VERSION_NAME} (+https://github.com/kouratoussaint/Faso-Launcher)"
    val packs by lazy { PackRepository(appContext.filesDir, HttpsGet(userAgent)) }
    val backup by lazy {
        BackupManager(appContext.contentResolver, settings, layout, database.favoriteDao(), apps, widgets, BuildConfig.VERSION_NAME, customThemes)
    }

    /**
     * Crée la disposition initiale si nécessaire (horloge, applications par défaut du système, dock),
     * puis retire les raccourcis d'applications désinstallées pendant que le launcher ne tournait pas.
     */
    suspend fun ensureLayout() = withContext(Dispatchers.Default) {
        val spec = gridSpec()
        val dock = defaultApps.initialDock()
        val desktopApps = defaultApps.initialDesktop(exclude = dock.toSet(), max = spec.columns * 2)
        layout.initializeIfEmpty(
            spec,
            desktop = listOf<DefaultEntry>(DefaultEntry.Widget(CLOCK_WIDGET, spec.columns, 2)) +
                desktopApps.map { DefaultEntry.App(it, apps.labelOf(it) ?: it.packageName) },
            dock = dock.map { DefaultEntry.App(it, apps.labelOf(it) ?: it.packageName) },
        )
        layout.pruneUninstalled(spec) { apps.isInstalled(it) }
    }

    /** Réinitialisation confirmée : disposition et préférences par défaut (applications non touchées). */
    suspend fun resetHome(): List<Int> {
        val widgetIds = layout.clearAll()
        widgetIds.forEach(widgets::deleteId)
        settings.reset()
        ensureLayout()
        return widgetIds
    }

    /** Retire un élément de l'accueil et libère ses identifiants de widget Android. */
    suspend fun removeHomeItem(id: Long) {
        layout.removeItem(id, gridSpec()).forEach(widgets::deleteId)
    }

    /** Libère les identifiants de widget alloués mais absents de l'accueil (aucune fuite). */
    suspend fun releaseOrphanWidgets(): Int = withContext(Dispatchers.Default) {
        widgets.deleteOrphans(layout.allWidgetIds().toSet())
    }

    suspend fun gridSpec(): GridSpec = settings.current().let { GridSpec(it.gridColumns, it.gridRows, it.dockSlots) }

    val sounds by lazy { SoundEffects(appContext) }
    val liveWallpaper by lazy { org.fasolauncher.app.core.livewallpaper.LiveWallpaperStore(appContext) }
    val rotation by lazy { WallpaperRotation(appContext, wallpapers, liveActive = { liveWallpaper.isActive() }) }

    /** Suit le réglage « Sons de l'interface » et prépare les sons s'ils sont autorisés. */
    fun startSounds() {
        appScope.launch {
            settings.settings.collect {
                sounds.enabled = it.soundsEnabled
                withContext(Dispatchers.IO) { sounds.preload() }
            }
        }
    }

    /** Recharge les packs téléchargés (fichiers locaux, aucune requête réseau). */
    fun loadInstalledPacks() {
        appScope.launch { packs.loadInstalled() }
    }

    /** Recalcule les glyphes des packs quand les applications changent. */
    fun startIconResolver() {
        appScope.launch {
            apps.state.collect { if (it is org.fasolauncher.app.core.apps.AppsState.Ready) iconResolver.refresh() }
        }
    }

    /** Nettoie l'accueil quand une application est désinstallée (aucun raccourci cassé). */
    fun startPackageCleanup() {
        appScope.launch {
            apps.removedPackages.collect { (pkg, serial) -> layout.removePackage(pkg, serial, gridSpec()) }
        }
    }
}

val Context.container: AppContainer
    get() = (applicationContext as FasoApp).container
