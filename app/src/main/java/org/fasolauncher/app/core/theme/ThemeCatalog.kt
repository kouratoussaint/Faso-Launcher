package org.fasolauncher.app.core.theme

import androidx.annotation.StringRes
import org.fasolauncher.app.R
import org.fasolauncher.app.core.designsystem.FasoTokens

/** Catégorie de thème (filtres de l'écran Thèmes). */
enum class ThemeCategory(@StringRes val nameRes: Int) {
    CLASSIC(R.string.theme_cat_classic),
    MODERN(R.string.theme_cat_modern),
    CULTURAL(R.string.theme_cat_cultural),
    CUSTOM(R.string.theme_cat_custom),
}

/** Palette d'interface en valeurs ARGB (testables sans Android). */
data class PaletteSpec(
    val isDark: Boolean,
    val background: Int,
    val surface: Int,
    val surfaceVariant: Int,
    val onBackground: Int,
    val onSurfaceMuted: Int,
    val accent: Int,
    val onAccent: Int,
    val secondary: Int,
    val danger: Int,
    val outline: Int,
)

/**
 * Thème complet : palettes sombre et claire, pack d'icônes et fond d'écran associés.
 * L'application d'un thème est atomique (voir ThemeApplier) et réversible.
 */
data class ThemeSpec(
    val id: String,
    @StringRes val nameRes: Int,
    @StringRes val descriptionRes: Int,
    val category: ThemeCategory,
    val prefersDark: Boolean,
    val dark: PaletteSpec,
    val light: PaletteSpec,
    val iconPackId: String,
    val wallpaperId: String,
    /** Pastilles de couleur affichées sur la carte du thème. */
    val swatches: List<Int>,
    /** Nom choisi par l'utilisateur (thèmes personnalisés) ; sinon [nameRes]. */
    val customName: String? = null,
) {
    val isCustom: Boolean get() = customName != null

    fun label(resources: android.content.res.Resources): String = customName ?: resources.getString(nameRes)
}

object ThemeCatalog {
    private const val GOLD_OUTLINE = 0x66FFC400

    private fun light(accent: Int, onAccent: Int, secondary: Int = FasoTokens.GREEN) = PaletteSpec(
        isDark = false,
        background = FasoTokens.IVORY,
        surface = FasoTokens.WHITE,
        surfaceVariant = 0xFFEDE7D8.toInt(),
        onBackground = FasoTokens.BLACK,
        onSurfaceMuted = 0xFF4A544E.toInt(),
        accent = accent,
        onAccent = onAccent,
        secondary = secondary,
        danger = FasoTokens.RED,
        outline = 0x55062C20,
    )

    val ORIGINAL = ThemeSpec(
        id = "faso_original",
        nameRes = R.string.theme_original,
        descriptionRes = R.string.theme_original_desc,
        category = ThemeCategory.CLASSIC,
        prefersDark = true,
        dark = PaletteSpec(
            isDark = true,
            background = FasoTokens.DEEP_GREEN,
            surface = 0xFF0B3A2A.toInt(),
            surfaceVariant = 0xFF124633.toInt(),
            onBackground = FasoTokens.WHITE,
            onSurfaceMuted = 0xFFC9D3CD.toInt(),
            accent = FasoTokens.GOLD,
            onAccent = FasoTokens.BLACK,
            secondary = FasoTokens.GREEN,
            // Rouge éclairci : le rouge de la charte n'atteint pas 3:1 sur le vert profond.
            danger = 0xFFFF6B6B.toInt(),
            outline = GOLD_OUTLINE,
        ),
        light = light(FasoTokens.DEEP_GREEN, FasoTokens.IVORY),
        iconPackId = "original",
        wallpaperId = "abstrait_drapeau",
        swatches = listOf(FasoTokens.GREEN, FasoTokens.RED, FasoTokens.GOLD),
    )

    val PRESTIGE = ThemeSpec(
        id = "faso_prestige",
        nameRes = R.string.theme_prestige,
        descriptionRes = R.string.theme_prestige_desc,
        category = ThemeCategory.MODERN,
        prefersDark = true,
        dark = PaletteSpec(
            isDark = true,
            background = FasoTokens.BLACK,
            surface = 0xFF1B1E1A.toInt(),
            surfaceVariant = 0xFF262A24.toInt(),
            onBackground = FasoTokens.IVORY,
            onSurfaceMuted = 0xFFBDB6A4.toInt(),
            accent = FasoTokens.PRESTIGE_GOLD,
            onAccent = FasoTokens.BLACK,
            secondary = FasoTokens.PRESTIGE_GOLD,
            danger = 0xFFFF6B6B.toInt(),
            outline = 0x66D4A437,
        ),
        light = light(0xFF6B4E12.toInt(), FasoTokens.IVORY, secondary = 0xFF6B4E12.toInt()),
        iconPackId = "prestige",
        wallpaperId = "nature_savane_nuit",
        swatches = listOf(FasoTokens.BLACK, FasoTokens.PRESTIGE_GOLD, FasoTokens.IVORY),
    )

    val DAN_FANI = ThemeSpec(
        id = "faso_dan_fani",
        nameRes = R.string.theme_dan_fani,
        descriptionRes = R.string.theme_dan_fani_desc,
        category = ThemeCategory.CULTURAL,
        prefersDark = true,
        dark = PaletteSpec(
            isDark = true,
            background = 0xFF2A0B0E.toInt(),
            surface = 0xFF3A1216.toInt(),
            surfaceVariant = 0xFF4A1A1E.toInt(),
            onBackground = FasoTokens.IVORY,
            onSurfaceMuted = 0xFFE3C9C4.toInt(),
            accent = FasoTokens.GOLD,
            onAccent = FasoTokens.BLACK,
            secondary = 0xFFFF8A80.toInt(),
            danger = 0xFFFF8A80.toInt(),
            outline = GOLD_OUTLINE,
        ),
        light = light(0xFFA80C19.toInt(), FasoTokens.WHITE, secondary = 0xFFA80C19.toInt()),
        iconPackId = "rouge",
        wallpaperId = "culture_losanges",
        swatches = listOf(FasoTokens.RED, FasoTokens.IVORY, FasoTokens.BLACK),
    )

    val NATURE = ThemeSpec(
        id = "faso_nature",
        nameRes = R.string.theme_nature,
        descriptionRes = R.string.theme_nature_desc,
        category = ThemeCategory.CULTURAL,
        prefersDark = true,
        dark = PaletteSpec(
            isDark = true,
            background = 0xFF0B2A1C.toInt(),
            surface = 0xFF123826.toInt(),
            surfaceVariant = 0xFF1A4530.toInt(),
            onBackground = FasoTokens.WHITE,
            onSurfaceMuted = 0xFFCDE3D4.toInt(),
            accent = 0xFF9BF0BC.toInt(),
            onAccent = FasoTokens.DEEP_GREEN,
            secondary = 0xFF5FD38D.toInt(),
            danger = 0xFFFF8A80.toInt(),
            outline = 0x665FD38D,
        ),
        light = light(0xFF0E6B3A.toInt(), FasoTokens.WHITE),
        iconPackId = "emeraude",
        wallpaperId = "nature_savane_aube",
        swatches = listOf(FasoTokens.DEEP_GREEN, 0xFF5FD38D.toInt(), FasoTokens.IVORY),
    )

    val IVOIRE = ThemeSpec(
        id = "faso_ivoire",
        nameRes = R.string.theme_ivoire,
        descriptionRes = R.string.theme_ivoire_desc,
        category = ThemeCategory.MODERN,
        prefersDark = false,
        dark = ORIGINAL.dark,
        light = light(FasoTokens.DEEP_GREEN, FasoTokens.IVORY),
        iconPackId = "ivoire",
        wallpaperId = "abstrait_ivoire",
        swatches = listOf(FasoTokens.IVORY, FasoTokens.DEEP_GREEN, FasoTokens.RED),
    )

    val ALL = listOf(ORIGINAL, PRESTIGE, DAN_FANI, NATURE, IVOIRE)

    /** Thème intégré ou personnalisé ; le thème d'origine si l'identifiant est inconnu. */
    fun byId(id: String?): ThemeSpec = ALL.firstOrNull { it.id == id }
        ?: id?.let { CustomThemeRegistry.themes[it] }?.toSpec()
        ?: ORIGINAL

    /** Thèmes intégrés puis thèmes personnalisés. */
    fun all(): List<ThemeSpec> = ALL + CustomThemeRegistry.all().map { it.toSpec() }
}
