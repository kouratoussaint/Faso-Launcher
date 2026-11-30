package org.fasolauncher.app.core.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.fasolauncher.app.core.gestures.GestureAction
import org.fasolauncher.app.core.gestures.GestureCodec
import org.fasolauncher.app.core.gestures.GestureKind

/** Mode d'affichage de l'interface du launcher. THEME : mode préféré du thème actif. */
enum class DarkMode { THEME, SYSTEM, LIGHT, DARK }

/** Préférences locales du launcher (DataStore). Aucune n'est synchronisée hors de l'appareil. */
data class LauncherSettings(
    val onboardingDone: Boolean = false,
    val gridColumns: Int = DEFAULT_COLUMNS,
    val gridRows: Int = DEFAULT_ROWS,
    val dockSlots: Int = DEFAULT_DOCK_SLOTS,
    val showDockAppsButton: Boolean = true,
    val showLabels: Boolean = true,
    val iconSizeDp: Int = DEFAULT_ICON_SIZE,
    val iconPackId: String = DEFAULT_ICON_PACK,
    val iconShape: String = DEFAULT_ICON_SHAPE,
    val themeId: String = DEFAULT_THEME,
    val previousThemeId: String? = null,
    val darkMode: DarkMode = DarkMode.THEME,
    val reduceMotion: Boolean = false,
    val soundsEnabled: Boolean = true,
    /** Gestes de l'accueil, codés par GestureCodec (null : action par défaut). */
    val swipeUpAction: String? = null,
    val swipeDownAction: String? = null,
    val doubleTapAction: String? = null,
    /** Page affichée par le bouton Accueil (null : la première). */
    val homePageId: Long? = null,
    val drawerColumns: Int = DEFAULT_COLUMNS,
) {
    fun gesture(kind: GestureKind): GestureAction = GestureCodec.decode(
        kind,
        when (kind) {
            GestureKind.SWIPE_UP -> swipeUpAction
            GestureKind.SWIPE_DOWN -> swipeDownAction
            GestureKind.DOUBLE_TAP -> doubleTapAction
        },
    )

    companion object {
        const val DEFAULT_COLUMNS = 4
        const val DEFAULT_ROWS = 5
        const val DEFAULT_DOCK_SLOTS = 4
        const val DEFAULT_ICON_SIZE = 52
        const val DEFAULT_ICON_PACK = "original"
        const val DEFAULT_ICON_SHAPE = "squircle"
        const val DEFAULT_THEME = "faso_original"
        val COLUMN_RANGE = 4..5
        val ROW_RANGE = 4..6
        val DOCK_RANGE = 4..5
        val ICON_SIZE_RANGE = 44..60
    }
}

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_settings")

class SettingsRepository(private val store: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.launcherDataStore)

    private object Keys {
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val gridColumns = intPreferencesKey("grid_columns")
        val gridRows = intPreferencesKey("grid_rows")
        val dockSlots = intPreferencesKey("dock_slots")
        val dockAppsButton = booleanPreferencesKey("dock_apps_button")
        val showLabels = booleanPreferencesKey("show_labels")
        val iconSize = intPreferencesKey("icon_size_dp")
        val iconPack = stringPreferencesKey("icon_pack")
        val iconShape = stringPreferencesKey("icon_shape")
        val theme = stringPreferencesKey("theme")
        val previousTheme = stringPreferencesKey("previous_theme")
        val darkMode = stringPreferencesKey("dark_mode")
        val reduceMotion = booleanPreferencesKey("reduce_motion")
        val sounds = booleanPreferencesKey("ui_sounds")
        val swipeUp = stringPreferencesKey("gesture_swipe_up")
        val swipeDown = stringPreferencesKey("gesture_swipe_down")
        val doubleTap = stringPreferencesKey("gesture_double_tap")
        val homePage = longPreferencesKey("home_page_id")
        val drawerColumns = intPreferencesKey("drawer_columns")
    }

    val settings: Flow<LauncherSettings> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it.toSettings() }

    suspend fun current(): LauncherSettings = settings.first()

    private fun Preferences.toSettings(): LauncherSettings {
        val d = LauncherSettings()
        return LauncherSettings(
            onboardingDone = this[Keys.onboardingDone] ?: d.onboardingDone,
            gridColumns = (this[Keys.gridColumns] ?: d.gridColumns).coerceIn(LauncherSettings.COLUMN_RANGE),
            gridRows = (this[Keys.gridRows] ?: d.gridRows).coerceIn(LauncherSettings.ROW_RANGE),
            dockSlots = (this[Keys.dockSlots] ?: d.dockSlots).coerceIn(LauncherSettings.DOCK_RANGE),
            showDockAppsButton = this[Keys.dockAppsButton] ?: d.showDockAppsButton,
            showLabels = this[Keys.showLabels] ?: d.showLabels,
            iconSizeDp = (this[Keys.iconSize] ?: d.iconSizeDp).coerceIn(LauncherSettings.ICON_SIZE_RANGE),
            iconPackId = this[Keys.iconPack] ?: d.iconPackId,
            iconShape = this[Keys.iconShape] ?: d.iconShape,
            themeId = this[Keys.theme] ?: d.themeId,
            previousThemeId = this[Keys.previousTheme],
            darkMode = this[Keys.darkMode]?.let { runCatching { DarkMode.valueOf(it) }.getOrNull() } ?: d.darkMode,
            reduceMotion = this[Keys.reduceMotion] ?: d.reduceMotion,
            soundsEnabled = this[Keys.sounds] ?: d.soundsEnabled,
            swipeUpAction = this[Keys.swipeUp],
            swipeDownAction = this[Keys.swipeDown],
            doubleTapAction = this[Keys.doubleTap],
            homePageId = this[Keys.homePage],
            drawerColumns = (this[Keys.drawerColumns] ?: d.drawerColumns).coerceIn(LauncherSettings.COLUMN_RANGE),
        )
    }

    suspend fun setOnboardingDone(done: Boolean) = store.edit { it[Keys.onboardingDone] = done }
    suspend fun setGrid(columns: Int, rows: Int) = store.edit {
        it[Keys.gridColumns] = columns.coerceIn(LauncherSettings.COLUMN_RANGE)
        it[Keys.gridRows] = rows.coerceIn(LauncherSettings.ROW_RANGE)
    }
    suspend fun setDockSlots(slots: Int) = store.edit { it[Keys.dockSlots] = slots.coerceIn(LauncherSettings.DOCK_RANGE) }
    suspend fun setDockAppsButton(show: Boolean) = store.edit { it[Keys.dockAppsButton] = show }
    suspend fun setShowLabels(show: Boolean) = store.edit { it[Keys.showLabels] = show }
    suspend fun setIconSize(dp: Int) = store.edit { it[Keys.iconSize] = dp.coerceIn(LauncherSettings.ICON_SIZE_RANGE) }
    suspend fun setIconPack(id: String) = store.edit { it[Keys.iconPack] = id }
    suspend fun setIconShape(id: String) = store.edit { it[Keys.iconShape] = id }
    suspend fun setDarkMode(mode: DarkMode) = store.edit { it[Keys.darkMode] = mode.name }
    suspend fun setReduceMotion(reduce: Boolean) = store.edit { it[Keys.reduceMotion] = reduce }
    suspend fun setSoundsEnabled(enabled: Boolean) = store.edit { it[Keys.sounds] = enabled }

    suspend fun setHomePage(pageId: Long?) = store.edit { if (pageId == null) it.remove(Keys.homePage) else it[Keys.homePage] = pageId }

    suspend fun setGesture(kind: GestureKind, action: GestureAction) = store.edit {
        it[keyOf(kind)] = GestureCodec.encode(action)
    }

    private fun keyOf(kind: GestureKind) = when (kind) {
        GestureKind.SWIPE_UP -> Keys.swipeUp
        GestureKind.SWIPE_DOWN -> Keys.swipeDown
        GestureKind.DOUBLE_TAP -> Keys.doubleTap
    }
    suspend fun setDrawerColumns(columns: Int) = store.edit { it[Keys.drawerColumns] = columns.coerceIn(LauncherSettings.COLUMN_RANGE) }

    /**
     * Application atomique d'un thème : thème, pack d'icônes et mode sont écrits dans une seule
     * transaction DataStore ; l'ancien thème est mémorisé pour permettre le retour en arrière.
     */
    suspend fun applyTheme(themeId: String, iconPackId: String, darkMode: DarkMode) = store.edit {
        val previous = it[Keys.theme] ?: LauncherSettings.DEFAULT_THEME
        if (previous != themeId) it[Keys.previousTheme] = previous
        it[Keys.theme] = themeId
        it[Keys.iconPack] = iconPackId
        it[Keys.darkMode] = darkMode.name
    }

    /** Restaure les réglages d'une sauvegarde en une seule écriture (valeurs bornées). */
    suspend fun restore(b: org.fasolauncher.app.core.backup.BackupSettings) = store.edit {
        // Les pages restaurées reçoivent de nouveaux identifiants : la page principale redevient la première.
        it.remove(Keys.homePage)
        it[Keys.gridColumns] = b.gridColumns.coerceIn(LauncherSettings.COLUMN_RANGE)
        it[Keys.gridRows] = b.gridRows.coerceIn(LauncherSettings.ROW_RANGE)
        it[Keys.dockSlots] = b.dockSlots.coerceIn(LauncherSettings.DOCK_RANGE)
        it[Keys.dockAppsButton] = b.showDockAppsButton
        it[Keys.showLabels] = b.showLabels
        it[Keys.iconSize] = b.iconSizeDp.coerceIn(LauncherSettings.ICON_SIZE_RANGE)
        it[Keys.iconPack] = b.iconPackId
        it[Keys.iconShape] = b.iconShape
        val previous = it[Keys.theme] ?: LauncherSettings.DEFAULT_THEME
        if (previous != b.themeId) it[Keys.previousTheme] = previous
        it[Keys.theme] = b.themeId
        it[Keys.darkMode] = (runCatching { DarkMode.valueOf(b.darkMode) }.getOrNull() ?: DarkMode.THEME).name
        it[Keys.reduceMotion] = b.reduceMotion
        it[Keys.sounds] = b.soundsEnabled
        listOf(GestureKind.SWIPE_UP to b.swipeUpAction, GestureKind.SWIPE_DOWN to b.swipeDownAction, GestureKind.DOUBLE_TAP to b.doubleTapAction)
            .forEach { (kind, value) -> if (value == null) it.remove(keyOf(kind)) else it[keyOf(kind)] = value }
        it[Keys.drawerColumns] = b.drawerColumns.coerceIn(LauncherSettings.COLUMN_RANGE)
    }

    /** Réinitialise toutes les préférences (l'onboarding reste marqué comme fait). */
    suspend fun reset() = store.edit {
        it.clear()
        it[Keys.onboardingDone] = true
    }
}
