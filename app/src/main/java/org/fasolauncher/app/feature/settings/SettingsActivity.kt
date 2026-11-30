package org.fasolauncher.app.feature.settings

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.fasolauncher.app.R
import org.fasolauncher.app.container
import org.fasolauncher.app.core.backup.BackupCodec
import org.fasolauncher.app.core.backup.BackupError
import org.fasolauncher.app.core.backup.BackupException
import org.fasolauncher.app.core.designsystem.ConfirmDialog
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoMotion
import org.fasolauncher.app.core.designsystem.LocalReduceMotion
import org.fasolauncher.app.core.designsystem.SettingsRow
import org.fasolauncher.app.core.gestures.GestureAction
import org.fasolauncher.app.core.gestures.GestureKind
import org.fasolauncher.app.core.icons.IconPacks
import org.fasolauncher.app.core.icons.IconShape
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.core.sound.UiSound
import org.fasolauncher.app.core.theme.CustomTheme
import org.fasolauncher.app.core.theme.CustomThemeRegistry
import org.fasolauncher.app.core.theme.FasoThemedContent
import org.fasolauncher.app.core.theme.ThemeCatalog
import org.fasolauncher.app.core.wallpaper.WallpaperError
import org.fasolauncher.app.core.wallpaper.WallpaperException
import org.fasolauncher.app.core.wallpaper.WallpaperRef
import org.fasolauncher.app.core.weather.WeatherState
import org.fasolauncher.app.feature.catalog.CatalogScreen
import org.fasolauncher.app.feature.customization.AppearanceScreen
import org.fasolauncher.app.feature.customization.CustomBottomBar
import org.fasolauncher.app.feature.customization.CustomTab
import org.fasolauncher.app.feature.customization.CustomizationDashboard
import org.fasolauncher.app.feature.customization.GalleryScreen
import org.fasolauncher.app.feature.customization.IconActions
import org.fasolauncher.app.feature.customization.IconsScreen
import org.fasolauncher.app.feature.customization.LiveWallpaperScreen
import org.fasolauncher.app.feature.customization.RotationScreen
import org.fasolauncher.app.feature.customization.SettingsHubScreen
import org.fasolauncher.app.feature.customization.SettingsListScreen
import org.fasolauncher.app.feature.customization.SettingsNav
import org.fasolauncher.app.feature.customization.ThemeEditorScreen
import org.fasolauncher.app.feature.customization.ThemePreviewScreen
import org.fasolauncher.app.feature.customization.ThemesScreen
import org.fasolauncher.app.feature.customization.WallpaperPreviewScreen
import org.fasolauncher.app.feature.customization.label
import org.fasolauncher.app.feature.home.HomeActivity
import org.fasolauncher.app.feature.onboarding.RoleOutcome
import org.fasolauncher.app.feature.onboarding.RoleScreen
import org.fasolauncher.app.feature.onboarding.WelcomeScreen
import org.fasolauncher.app.feature.packs.PacksScreen
import org.fasolauncher.app.feature.settings.HomeSection
import org.fasolauncher.app.feature.weather.WeatherSettingsScreen

/** Destinations directes acceptées par [SettingsActivity.EXTRA_SCREEN]. */
enum class Screen { WELCOME, ROLE, DASHBOARD, ABOUT, HOME_SETTINGS, THEMES, GALLERY, ICONS, APPEARANCE, CATALOG, WEATHER, PACKS, ROTATION, LIVE, DRAWER, GESTURES, WIDGETS_HUB, BACKUP, INFO }

/**
 * Activité distincte de l'accueil (icône « Faso Launcher » dans la liste d'applications) :
 * bienvenue, choix du launcher par défaut, personnalisation (Accueil, Thèmes, Galerie, Réglages).
 *
 * La pile de navigation est une liste de chaînes (sauvegardée) : `TAB:<onglet>`, `THEME:<id>`,
 * `WALLPAPER:<référence>` ou le nom d'un [Screen].
 */
class SettingsActivity : ComponentActivity() {

    companion object {
        /** Écran à ouvrir directement (nom d'une valeur de [Screen]). */
        const val EXTRA_SCREEN = "org.fasolauncher.app.extra.SCREEN"
    }

    private val loaded = MutableStateFlow<LauncherSettings?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        // L'écran de démarrage reste affiché seulement le temps de lire les préférences locales.
        splash.setKeepOnScreenCondition { loaded.value == null }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch { container.settings.settings.collect { loaded.value = it } }
        setContent {
            val settings by loaded.collectAsStateWithLifecycle()
            val s = settings ?: return@setContent
            FasoThemedContent(s) {
                Box(Modifier.semantics { testTagsAsResourceId = true }) {
                    SettingsNavHost(initial = initialStack(s), settings = s)
                }
            }
        }
    }

    private fun initialStack(s: LauncherSettings): List<String> {
        if (!s.onboardingDone) return listOf(Screen.WELCOME.name)
        val requested = intent.getStringExtra(EXTRA_SCREEN)?.let { runCatching { Screen.valueOf(it) }.getOrNull() }
        return when (requested) {
            Screen.HOME_SETTINGS, Screen.ICONS, Screen.APPEARANCE, Screen.CATALOG, Screen.WEATHER, Screen.PACKS, Screen.ROTATION,
            Screen.DRAWER, Screen.GESTURES, Screen.WIDGETS_HUB, Screen.BACKUP, Screen.INFO,
            -> listOf(tab(CustomTab.SETTINGS), requested.name)
            Screen.ABOUT -> listOf(tab(CustomTab.SETTINGS), Screen.INFO.name, Screen.ABOUT.name)
            Screen.THEMES -> listOf(tab(CustomTab.THEMES))
            Screen.GALLERY -> listOf(tab(CustomTab.GALLERY))
            Screen.LIVE -> listOf(tab(CustomTab.GALLERY), Screen.LIVE.name)
            else -> listOf(tab(CustomTab.HOME))
        }
    }

    private fun tab(t: CustomTab) = "TAB:${t.name}"

    @Composable
    private fun SettingsNavHost(initial: List<String>, settings: LauncherSettings) {
        val context = LocalContext.current
        val resources = LocalResources.current
        val c = context.container
        val scope = rememberCoroutineScope()
        val snackbar = remember { SnackbarHostState() }
        var stack by rememberSaveable { mutableStateOf(initial) }
        val current = stack.last()
        fun push(d: String) { stack = stack + d }
        fun pop() { stack = stack.dropLast(1) }
        fun replaceAll(d: String) { stack = listOf(d) }
        fun message(id: Int, vararg args: Any) {
            if (id in SUCCESS_MESSAGES) c.sounds.play(UiSound.SUCCESS)
            scope.launch { snackbar.showSnackbar(resources.getString(id, *args)) }
        }
        BackHandler(enabled = stack.size > 1) { pop() }

        var isDefault by remember { mutableStateOf(c.homeRole.isDefaultHome()) }
        var outcome by rememberSaveable { mutableStateOf(RoleOutcome.NONE) }
        var busy by remember { mutableStateOf(false) }
        var faswApplied by rememberSaveable { mutableStateOf(false) }
        val homeActions = remember {
            object : HomeSettingsActions {
                override fun setGrid(columns: Int, rows: Int) { scope.launch { c.settings.setGrid(columns, rows) } }
                override fun setIconSize(dp: Int) { scope.launch { c.settings.setIconSize(dp) } }
                override fun setShowLabels(show: Boolean) { scope.launch { c.settings.setShowLabels(show) } }
                override fun setDockSlots(slots: Int) { scope.launch { c.settings.setDockSlots(slots) } }
                override fun setDockButton(show: Boolean) { scope.launch { c.settings.setDockAppsButton(show) } }
                override fun setDrawerColumns(columns: Int) { scope.launch { c.settings.setDrawerColumns(columns) } }
                override fun setReduceMotion(reduce: Boolean) { scope.launch { c.settings.setReduceMotion(reduce) } }
                override fun setGesture(kind: GestureKind, action: GestureAction) { scope.launch { c.settings.setGesture(kind, action) } }
                override fun resetHome() {
                    scope.launch {
                        c.resetHome()
                        message(R.string.hs_reset_done)
                    }
                }
            }
        }
        var galleryRefresh by remember { mutableIntStateOf(0) }
        // Sauvegarde locale : documents choisis par l'utilisateur (aucune autorisation de stockage).
        var restoreUri by remember { mutableStateOf<Uri?>(null) }
        fun backupError(e: BackupException) = message(
            when (e.error) {
                BackupError.INVALID -> R.string.backup_error_invalid
                BackupError.UNSUPPORTED_VERSION -> R.string.backup_error_version
                BackupError.TOO_LARGE -> R.string.backup_error_size
                BackupError.IO -> R.string.backup_error_io
            },
        )
        val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BackupCodec.MIME)) { uri ->
            if (uri != null) {
                scope.launch {
                    try {
                        val result = c.backup.export(uri)
                        if (result.skippedAndroidWidgets > 0) message(R.string.backup_done_skipped, result.skippedAndroidWidgets)
                        else message(R.string.backup_done)
                    } catch (e: BackupException) {
                        backupError(e)
                    }
                }
            }
        }
        val openBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> restoreUri = uri }
        restoreUri?.let { uri ->
            ConfirmDialog(
                title = stringResource(R.string.backup_confirm_title),
                message = stringResource(R.string.backup_confirm_body),
                confirmLabel = stringResource(R.string.backup_confirm_action),
                destructive = true,
                onDismiss = { restoreUri = null },
                onConfirm = {
                    restoreUri = null
                    scope.launch {
                        try {
                            val r = c.backup.import(uri)
                            message(R.string.backup_restored, r.restored, r.missingApps, r.rejected)
                        } catch (e: BackupException) {
                            backupError(e)
                        }
                    }
                },
            )
        }
        val lastWallpaper by c.wallpapers.lastApplied.collectAsStateWithLifecycle(initialValue = null)
        LifecycleResumeEffect(Unit) {
            isDefault = c.homeRole.isDefaultHome()
            onPauseOrDispose { }
        }
        val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            isDefault = c.homeRole.isDefaultHome()
            outcome = if (isDefault) RoleOutcome.GRANTED else RoleOutcome.REFUSED
        }
        val finishOnboarding: () -> Unit = {
            scope.launch { c.settings.setOnboardingDone(true) }
            replaceAll(tab(CustomTab.HOME))
        }
        val requestRole: () -> Unit = {
            val intent = c.homeRole.roleRequestIntent()
            if (intent != null) {
                runCatching { roleLauncher.launch(intent) }.onFailure { outcome = RoleOutcome.UNAVAILABLE }
            } else {
                // Android 8–9 ou rôle indisponible : écran système de choix de l'application d'accueil.
                outcome = RoleOutcome.UNAVAILABLE
                runCatching { startActivity(c.homeRole.homeSettingsIntent()) }
            }
        }
        val openHome: () -> Unit = {
            scope.launch { c.settings.setOnboardingDone(true) }
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        val changeLauncher: () -> Unit = { runCatching { startActivity(c.homeRole.homeSettingsIntent()) } }
        fun wallpaperError(e: Throwable) {
            val err = (e as? WallpaperException)?.error
            message(
                when (err) {
                    WallpaperError.NOT_ALLOWED -> R.string.wp_not_allowed
                    WallpaperError.TOO_LARGE -> R.string.gallery_import_too_large
                    WallpaperError.NOT_IMAGE -> R.string.gallery_import_not_image
                    WallpaperError.DECODE_FAILED -> R.string.gallery_import_failed
                    else -> R.string.wp_failed
                },
            )
        }

        // Transitions entre écrans : vers la droite en avançant, vers la gauche au retour.
        val reduce = LocalReduceMotion.current
        var lastDepth by remember { mutableIntStateOf(stack.size) }
        val forward = stack.size >= lastDepth
        SideEffect { lastDepth = stack.size }
        Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = current,
            transitionSpec = FasoMotion.screenTransition(forward, reduce),
            label = "settingsScreen",
            modifier = Modifier.fillMaxSize(),
        ) { current ->
        Box(Modifier.fillMaxSize()) {
            when {
                current == Screen.WELCOME.name -> WelcomeScreen(onStart = { push(Screen.ROLE.name) }, onQuit = { finish() })
                current == Screen.ROLE.name -> RoleScreen(
                    isDefault = isDefault,
                    outcome = outcome,
                    onRequest = requestRole,
                    onOpenSystemSettings = changeLauncher,
                    onNotNow = finishOnboarding,
                    onOpenHome = openHome,
                    wallpaperApplied = faswApplied,
                    onApplyWallpaper = {
                        scope.launch {
                            busy = true
                            runCatching {
                                val spec = org.fasolauncher.app.core.wallpaper.WallpaperCatalog.byId("faso_paysage") ?: error("inconnu")
                                c.wallpapers.applyBuiltin(spec, org.fasolauncher.app.core.wallpaper.WallpaperTarget.HOME)
                            }.onSuccess { faswApplied = true }.onFailure { wallpaperError(it) }
                            busy = false
                        }
                    },
                )
                current.startsWith("TAB:") -> {
                    val selected = runCatching { CustomTab.valueOf(current.removePrefix("TAB:")) }.getOrDefault(CustomTab.HOME)
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) {
                            when (selected) {
                                CustomTab.HOME -> CustomizationDashboard(
                                    settings = settings,
                                    lastWallpaper = lastWallpaper,
                                    isDefault = isDefault,
                                    onThemes = { stack = stack.dropLast(1) + tab(CustomTab.THEMES) },
                                    onCustomize = { stack = stack.dropLast(1) + tab(CustomTab.SETTINGS) },
                                    onGallery = { stack = stack.dropLast(1) + tab(CustomTab.GALLERY) },
                                    onSetDefault = { push(Screen.ROLE.name) },
                                    onOpenHome = openHome,
                                )
                                CustomTab.THEMES -> ThemesScreen(
                                    settings = settings,
                                    busy = busy,
                                    onPreview = { push("THEME:${it.id}") },
                                    onApply = { push("THEME:${it.id}") },
                                    onCreate = { push("THEME_EDIT:") },
                                    onEdit = { id -> push("THEME_EDIT:$id") },
                                    onRevert = {
                                        scope.launch {
                                            busy = true
                                            c.themes.revert(withWallpaper = true)
                                                .onSuccess { if (it != null) message(R.string.theme_reverted) }
                                                .onFailure { wallpaperError(it) }
                                            busy = false
                                        }
                                    },
                                )
                                CustomTab.GALLERY -> GalleryScreen(
                                    onOpen = { push("WALLPAPER:${it.encode()}") },
                                    onRotation = { push(Screen.ROTATION.name) },
                                    onLive = { push(Screen.LIVE.name) },
                                    importing = busy,
                                    refreshKey = galleryRefresh,
                                    onImport = { uri ->
                                        scope.launch {
                                            busy = true
                                            runCatching { c.wallpapers.import(uri) }
                                                .onSuccess { name ->
                                                    galleryRefresh++
                                                    push("WALLPAPER:${WallpaperRef.Imported(name).encode()}")
                                                }
                                                .onFailure { wallpaperError(it) }
                                            busy = false
                                        }
                                    },
                                    onDeleteImport = { name ->
                                        c.thumbnails.evict(WallpaperRef.Imported(name))
                                        c.wallpapers.deleteImported(name)
                                        galleryRefresh++
                                    },
                                )
                                CustomTab.SETTINGS -> SettingsListScreen(
                                    SettingsNav(
                                        onHome = { push(Screen.HOME_SETTINGS.name) },
                                        onDrawer = { push(Screen.DRAWER.name) },
                                        onGestures = { push(Screen.GESTURES.name) },
                                        onIcons = { push(Screen.ICONS.name) },
                                        onWidgets = { push(Screen.WIDGETS_HUB.name) },
                                        onAppearance = { push(Screen.APPEARANCE.name) },
                                        onBackup = { push(Screen.BACKUP.name) },
                                        onInfo = { push(Screen.INFO.name) },
                                    ),
                                )
                            }
                        }
                        CustomBottomBar(selected) { t -> stack = stack.dropLast(1) + tab(t) }
                    }
                }
                current.startsWith("THEME_EDIT:") -> {
                    val existing = CustomThemeRegistry.themes[current.removePrefix("THEME_EDIT:")]
                    ThemeEditorScreen(
                        existing = existing,
                        defaultPackId = settings.iconPackId.takeIf { IconPacks.byId(it) != null } ?: "original",
                        busy = busy,
                        onSave = { theme ->
                            scope.launch {
                                busy = true
                                if (c.customThemes.save(theme)) {
                                    c.themes.apply(theme.toSpec(), withWallpaper = false)
                                        .onSuccess {
                                            message(R.string.theme_custom_saved, theme.name)
                                            pop()
                                        }
                                        .onFailure { wallpaperError(it) }
                                } else {
                                    message(R.string.theme_create_limit, CustomTheme.MAX_THEMES)
                                }
                                busy = false
                            }
                        },
                        onDelete = { theme ->
                            scope.launch {
                                busy = true
                                // Thème actif supprimé : retour explicite au thème d'origine (fond inchangé).
                                if (settings.themeId == theme.id) c.themes.apply(ThemeCatalog.ORIGINAL, withWallpaper = false)
                                c.customThemes.delete(theme.id)
                                message(R.string.theme_custom_deleted)
                                busy = false
                                pop()
                            }
                        },
                        onBack = ::pop,
                    )
                }
                current.startsWith("THEME:") -> {
                    val theme = ThemeCatalog.byId(current.removePrefix("THEME:"))
                    ThemePreviewScreen(
                        theme = theme,
                        settings = settings,
                        busy = busy,
                        onApply = { withWallpaper ->
                            scope.launch {
                                busy = true
                                c.themes.apply(theme, withWallpaper)
                                    .onSuccess {
                                        message(R.string.theme_applied_message, theme.label(resources))
                                        pop()
                                    }
                                    .onFailure { wallpaperError(it) }
                                busy = false
                            }
                        },
                        onBack = ::pop,
                    )
                }
                current.startsWith("WALLPAPER:") -> {
                    val ref = WallpaperRef.decode(current.removePrefix("WALLPAPER:"))
                    if (ref == null) {
                        pop()
                    } else {
                        WallpaperPreviewScreen(
                            ref = ref,
                            settings = settings,
                            busy = busy,
                            onApply = { target ->
                                scope.launch {
                                    busy = true
                                    runCatching {
                                        when (ref) {
                                            is WallpaperRef.Builtin -> c.wallpapers.applyBuiltin(
                                                org.fasolauncher.app.core.wallpaper.WallpaperCatalog.byId(ref.id) ?: error("inconnu"),
                                                target,
                                            )
                                            is WallpaperRef.Imported -> c.wallpapers.applyImported(ref.fileName, target)
                                        }
                                    }.onSuccess {
                                        message(R.string.wp_applied)
                                        pop()
                                    }.onFailure { wallpaperError(it) }
                                    busy = false
                                }
                            },
                            onBack = ::pop,
                        )
                    }
                }
                current == Screen.WIDGETS_HUB.name -> SettingsHubScreen(
                    stringResource(R.string.widgets_title), stringResource(R.string.settings_widgets_hub_body), "widgets_hub", ::pop,
                ) {
                    SettingsRow(
                        stringResource(R.string.settings_widget_add),
                        stringResource(R.string.settings_widgets_body),
                        FasoIcons.Widgets,
                        FasoColors.Green,
                        onClick = {
                            startActivity(
                                Intent(context, HomeActivity::class.java)
                                    .putExtra(HomeActivity.EXTRA_OPEN_WIDGETS, true)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        },
                        modifier = Modifier.testTag("row_widgets"),
                    )
                    val weatherState by c.weather.state.collectAsStateWithLifecycle(initialValue = WeatherState())
                    SettingsRow(
                        stringResource(R.string.weather_title),
                        weatherState.city?.takeIf { weatherState.enabled }?.let { stringResource(R.string.weather_settings_body_on, it.name) }
                            ?: stringResource(R.string.weather_settings_body),
                        FasoIcons.CloudSun,
                        FasoColors.PrestigeGold,
                        onClick = { push(Screen.WEATHER.name) },
                        modifier = Modifier.testTag("row_weather"),
                    )
                    SettingsRow(
                        stringResource(R.string.catalog_title),
                        stringResource(R.string.catalog_settings_body),
                        FasoIcons.Quote,
                        FasoColors.Red,
                        onClick = { push(Screen.CATALOG.name) },
                        modifier = Modifier.testTag("row_catalog"),
                    )
                }
                current == Screen.BACKUP.name -> SettingsHubScreen(
                    stringResource(R.string.settings_backup), stringResource(R.string.settings_backup_body), "backup_hub", ::pop,
                ) {
                    SettingsRow(
                        stringResource(R.string.backup_export_title),
                        stringResource(R.string.backup_export_body),
                        FasoIcons.Download,
                        FasoColors.Green,
                        onClick = {
                            createBackup.launch(resources.getString(R.string.backup_file_name, java.time.LocalDate.now().toString()))
                        },
                        modifier = Modifier.testTag("row_backup_export"),
                    )
                    SettingsRow(
                        stringResource(R.string.backup_import_title),
                        stringResource(R.string.backup_import_body),
                        FasoIcons.Upload,
                        FasoColors.Red,
                        onClick = { openBackup.launch(arrayOf(BackupCodec.MIME, "text/plain", "application/octet-stream")) },
                        modifier = Modifier.testTag("row_backup_import"),
                    )
                }
                current == Screen.INFO.name -> SettingsHubScreen(
                    stringResource(R.string.settings_info), stringResource(R.string.settings_info_body), "info_hub", ::pop,
                ) {
                    SettingsRow(stringResource(R.string.settings_default_launcher), stringResource(R.string.settings_default_launcher_body), FasoIcons.Home, FasoColors.Green, changeLauncher)
                    SettingsRow(stringResource(R.string.settings_about), stringResource(R.string.settings_about_body), FasoIcons.Info, FasoColors.PrestigeGold, { push(Screen.ABOUT.name) }, Modifier.testTag("row_about"))
                }
                current == Screen.DRAWER.name || current == Screen.GESTURES.name -> HomeSettingsScreen(
                    settings = settings,
                    actions = homeActions,
                    onBack = ::pop,
                    section = if (current == Screen.DRAWER.name) HomeSection.DRAWER else HomeSection.GESTURES,
                )
                current == Screen.ABOUT.name -> AboutScreen(onBack = ::pop)
                current == Screen.CATALOG.name -> CatalogScreen(onBack = ::pop)
                current == Screen.WEATHER.name -> WeatherSettingsScreen(onBack = ::pop, onMessage = { message(it) })
                current == Screen.ROTATION.name -> RotationScreen(onBack = ::pop, onMessage = { message(it) })
                current == Screen.LIVE.name -> LiveWallpaperScreen(onBack = ::pop, onMessage = { message(it) })
                current == Screen.PACKS.name -> PacksScreen(
                    settings = settings,
                    onApply = { id -> scope.launch { c.settings.setIconPack(id) } },
                    onBack = ::pop,
                    onOpenGallery = { stack = listOf(tab(CustomTab.GALLERY)) },
                )
                current == Screen.ICONS.name -> IconsScreen(
                    settings = settings,
                    actions = remember {
                        object : IconActions {
                            override fun setPack(id: String) { scope.launch { c.settings.setIconPack(id) } }
                            override fun setShape(shape: IconShape) { scope.launch { c.settings.setIconShape(shape.id) } }
                            override fun setSize(dp: Int) { scope.launch { c.settings.setIconSize(dp) } }
                            override fun setLabels(show: Boolean) { scope.launch { c.settings.setShowLabels(show) } }
                        }
                    },
                    onBack = ::pop,
                    onDownloadPacks = { push(Screen.PACKS.name) },
                    onRemovePack = { id ->
                        scope.launch {
                            if (settings.iconPackId == id) c.settings.setIconPack(LauncherSettings.DEFAULT_ICON_PACK)
                            c.packs.remove(id)
                            message(R.string.packs_removed)
                        }
                    },
                )
                current == Screen.APPEARANCE.name -> AppearanceScreen(
                    settings = settings,
                    onMode = { scope.launch { c.settings.setDarkMode(it) } },
                    onReduceMotion = { scope.launch { c.settings.setReduceMotion(it) } },
                    onBack = ::pop,
                    onSounds = { on ->
                        scope.launch {
                            c.settings.setSoundsEnabled(on)
                            c.sounds.enabled = on
                            c.sounds.play(UiSound.TAP)
                        }
                    },
                )
                current == Screen.HOME_SETTINGS.name -> HomeSettingsScreen(
                    settings = settings,
                    actions = homeActions,
                    onBack = ::pop,
                )
                else -> LaunchedEffectReset { replaceAll(tab(CustomTab.HOME)) }
            }
        }
        }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 72.dp))
        }
    }
}

@Composable
private fun LaunchedEffectReset(action: () -> Unit) {
    androidx.compose.runtime.LaunchedEffect(Unit) { action() }
}

/** Messages de réussite accompagnés du son « réussite ». */
private val SUCCESS_MESSAGES = setOf(
    R.string.theme_applied_message,
    R.string.theme_custom_saved,
    R.string.wp_applied,
    R.string.backup_done,
    R.string.backup_done_skipped,
    R.string.backup_restored,
)
