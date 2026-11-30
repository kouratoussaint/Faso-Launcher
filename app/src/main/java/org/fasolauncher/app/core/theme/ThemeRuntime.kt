package org.fasolauncher.app.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.fasolauncher.app.container
import org.fasolauncher.app.core.designsystem.FasoPalette
import org.fasolauncher.app.core.designsystem.FasoTheme
import org.fasolauncher.app.core.designsystem.LocalReduceMotion
import org.fasolauncher.app.core.designsystem.shouldReduceMotion
import org.fasolauncher.app.core.icons.GlyphKind
import org.fasolauncher.app.core.icons.IconShape
import org.fasolauncher.app.core.prefs.DarkMode
import org.fasolauncher.app.core.prefs.LauncherSettings

fun PaletteSpec.toPalette() = FasoPalette(
    isDark = isDark,
    background = Color(background),
    surface = Color(surface),
    surfaceVariant = Color(surfaceVariant),
    onBackground = Color(onBackground),
    onSurfaceMuted = Color(onSurfaceMuted),
    accent = Color(accent),
    onAccent = Color(onAccent),
    secondary = Color(secondary),
    danger = Color(danger),
    outline = Color(outline),
)

/** Palette effective selon le thème et le mode d'affichage choisi. */
fun resolvePalette(settings: LauncherSettings, systemDark: Boolean): PaletteSpec {
    val theme = ThemeCatalog.byId(settings.themeId)
    val dark = when (settings.darkMode) {
        DarkMode.THEME -> theme.prefersDark
        DarkMode.SYSTEM -> systemDark
        DarkMode.LIGHT -> false
        DarkMode.DARK -> true
    }
    return if (dark) theme.dark else theme.light
}

/** Style d'icônes courant (pack + forme), fourni à tout l'arbre Compose. */
data class IconStyle(val packId: String, val shape: IconShape)

val LocalIconStyle = staticCompositionLocalOf { IconStyle("system", IconShape.SQUIRCLE) }
val LocalGlyphMapping = staticCompositionLocalOf<Map<String, GlyphKind>> { emptyMap() }

/** Thème Faso appliqué aux écrans : palette, style d'icônes et association des glyphes. */
@Composable
fun FasoThemedContent(settings: LauncherSettings, content: @Composable () -> Unit) {
    val palette = resolvePalette(settings, isSystemInDarkTheme()).toPalette()
    val mapping by LocalContext.current.container.iconResolver.mapping.collectAsStateWithLifecycle()
    CompositionLocalProvider(
        LocalIconStyle provides IconStyle(settings.iconPackId, IconShape.byId(settings.iconShape)),
        LocalGlyphMapping provides mapping,
        LocalReduceMotion provides shouldReduceMotion(settings.reduceMotion),
    ) {
        FasoTheme(palette = palette, content = content)
    }
}
