package org.fasolauncher.app.core.theme

import org.fasolauncher.app.core.prefs.DarkMode
import org.fasolauncher.app.core.prefs.SettingsRepository
import org.fasolauncher.app.core.wallpaper.WallpaperCatalog
import org.fasolauncher.app.core.wallpaper.WallpaperService
import org.fasolauncher.app.core.wallpaper.WallpaperTarget

/**
 * Application atomique d'un thème : le fond (s'il est demandé) est appliqué d'abord ; en cas
 * d'échec, aucune préférence n'est modifiée. Thème, pack et mode sont ensuite écrits dans une seule
 * transaction DataStore, l'ancien thème étant mémorisé pour le retour en arrière.
 */
class ThemeApplier(
    private val settings: SettingsRepository,
    private val wallpapers: WallpaperService,
) {
    suspend fun apply(theme: ThemeSpec, withWallpaper: Boolean): Result<Unit> = runCatching {
        if (withWallpaper && theme.wallpaperId.isNotEmpty()) {
            val spec = WallpaperCatalog.byId(theme.wallpaperId) ?: error("Fond inconnu : ${theme.wallpaperId}")
            wallpapers.applyBuiltin(spec, WallpaperTarget.HOME)
        }
        settings.applyTheme(theme.id, theme.iconPackId, DarkMode.THEME)
    }

    /** Revient au thème précédent (s'il existe). Retourne le thème rétabli. */
    suspend fun revert(withWallpaper: Boolean): Result<ThemeSpec?> {
        val previous = settings.current().previousThemeId ?: return Result.success(null)
        val theme = ThemeCatalog.byId(previous)
        return apply(theme, withWallpaper).map { theme }
    }
}
