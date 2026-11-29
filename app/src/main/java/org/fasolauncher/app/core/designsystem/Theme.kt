package org.fasolauncher.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.fasolauncher.app.R

/** Couleurs de la charte, sous forme Compose. */
object FasoColors {
    val Red = Color(FasoTokens.RED)
    val Green = Color(FasoTokens.GREEN)
    val Gold = Color(FasoTokens.GOLD)
    val DeepGreen = Color(FasoTokens.DEEP_GREEN)
    val Black = Color(FasoTokens.BLACK)
    val Ivory = Color(FasoTokens.IVORY)
    val PrestigeGold = Color(FasoTokens.PRESTIGE_GOLD)
    val Neutral = Color(FasoTokens.NEUTRAL)
    val White = Color(FasoTokens.WHITE)
}

/**
 * Palette sémantique utilisée par les écrans. Elle dépend du thème appliqué (Faso Original,
 * Prestige, Ivoire, etc.) et du mode clair/sombre.
 */
@Immutable
data class FasoPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val onBackground: Color,
    val onSurfaceMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val secondary: Color,
    val danger: Color,
    val outline: Color,
) {
    companion object {
        val DarkDefault = FasoPalette(
            isDark = true,
            background = FasoColors.DeepGreen,
            surface = Color(0xFF0B3A2A),
            surfaceVariant = Color(0xFF124633),
            onBackground = FasoColors.White,
            onSurfaceMuted = Color(0xFFC9D3CD),
            accent = FasoColors.Gold,
            onAccent = FasoColors.Black,
            secondary = FasoColors.Green,
            danger = Color(0xFFFF6B6B),
            outline = Color(0x66FFC400),
        )
        val LightDefault = FasoPalette(
            isDark = false,
            background = FasoColors.Ivory,
            surface = FasoColors.White,
            surfaceVariant = Color(0xFFEDE7D8),
            onBackground = FasoColors.Black,
            onSurfaceMuted = Color(0xFF4A544E),
            accent = FasoColors.DeepGreen,
            onAccent = FasoColors.Ivory,
            secondary = FasoColors.Green,
            danger = FasoColors.Red,
            outline = Color(0x55062C20),
        )
    }
}

val LocalFasoPalette = staticCompositionLocalOf { FasoPalette.DarkDefault }

private fun variable(res: Int, weight: Int) = Font(
    res,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/** Manrope : titres. Polices sous licence SIL OFL 1.1 (assets/licences). */
val Manrope = FontFamily(variable(R.font.manrope, 600), variable(R.font.manrope, 700), variable(R.font.manrope, 800))

/** Inter : texte d'interface. */
val Inter = FontFamily(variable(R.font.inter, 400), variable(R.font.inter, 500), variable(R.font.inter, 600))

/** Space Grotesk : chiffres, horloge, widgets. */
val SpaceGrotesk = FontFamily(variable(R.font.space_grotesk, 500), variable(R.font.space_grotesk, 700))

val FasoTypography = Typography(
    headlineLarge = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    displayLarge = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 64.sp, lineHeight = 68.sp),
    displayMedium = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 48.sp, lineHeight = 52.sp),
)

@Composable
fun FasoTheme(
    palette: FasoPalette = if (isSystemInDarkTheme()) FasoPalette.DarkDefault else FasoPalette.LightDefault,
    content: @Composable () -> Unit,
) {
    val scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.secondary,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            onSurface = palette.onBackground,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.onSurfaceMuted,
            error = palette.danger,
            outline = palette.outline,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.secondary,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            onSurface = palette.onBackground,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.onSurfaceMuted,
            error = palette.danger,
            outline = palette.outline,
        )
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalFasoPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = FasoTypography, content = content)
    }
}
