package org.fasolauncher.app.core.icons

import androidx.annotation.StringRes
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import org.fasolauncher.app.R
import org.fasolauncher.app.core.designsystem.FasoTokens

/** Catégorie d'application dessinée par un glyphe original (jamais un logo de marque). */
enum class GlyphKind { PHONE, MESSAGES, CAMERA, BROWSER, SETTINGS, GALLERY, CONTACTS, CALENDAR, CLOCK, CALCULATOR, EMAIL, MAPS, MUSIC, FILES, STORE }

/**
 * Pack d'icônes : fond, liseré et couleur de glyphe (valeurs ARGB testables). Les applications non
 * couvertes par un glyphe affichent leur icône native dans le cadre du pack.
 *
 * Les packs intégrés ont des noms traduits ([nameRes]) ; les packs téléchargés (données seulement,
 * jamais de code) apportent leur [name] et leur [description].
 */
data class IconPack(
    val id: String,
    @StringRes val nameRes: Int = 0,
    @StringRes val descriptionRes: Int = 0,
    val backgroundTop: Int,
    val backgroundBottom: Int,
    val border: Int,
    val glyph: Int,
    val name: String? = null,
    val description: String? = null,
)

/** Forme des icônes. */
enum class IconShape(val id: String, @StringRes val nameRes: Int, val cornerPercent: Int) {
    SQUIRCLE("squircle", R.string.shape_squircle, 30),
    ROUNDED("arrondi", R.string.shape_rounded, 18),
    CIRCLE("cercle", R.string.shape_circle, 50),
    ;

    companion object {
        fun byId(id: String?): IconShape = entries.firstOrNull { it.id == id } ?: SQUIRCLE
    }
}

object IconPacks {
    /** Icônes natives du système, sans cadre. */
    const val SYSTEM = "system"

    val ORIGINAL = IconPack(
        "original", R.string.pack_original, R.string.pack_original_desc,
        backgroundTop = 0xFF0E6B3A.toInt(), backgroundBottom = FasoTokens.DEEP_GREEN, border = FasoTokens.GOLD, glyph = FasoTokens.WHITE,
    )
    val PRESTIGE = IconPack(
        "prestige", R.string.pack_prestige, R.string.pack_prestige_desc,
        backgroundTop = 0xFF22261F.toInt(), backgroundBottom = FasoTokens.BLACK, border = FasoTokens.PRESTIGE_GOLD, glyph = FasoTokens.PRESTIGE_GOLD,
    )
    val EMERAUDE = IconPack(
        "emeraude", R.string.pack_emeraude, R.string.pack_emeraude_desc,
        backgroundTop = 0xFF0A4A31.toInt(), backgroundBottom = 0xFF06301F.toInt(), border = 0xFF5FD38D.toInt(), glyph = 0xFF9BF0BC.toInt(),
    )
    val IVOIRE = IconPack(
        "ivoire", R.string.pack_ivoire, R.string.pack_ivoire_desc,
        backgroundTop = FasoTokens.WHITE, backgroundBottom = FasoTokens.IVORY, border = FasoTokens.RED, glyph = FasoTokens.DEEP_GREEN,
    )
    val ROUGE = IconPack(
        "rouge", R.string.pack_rouge, R.string.pack_rouge_desc,
        backgroundTop = 0xFFE52234.toInt(), backgroundBottom = 0xFFA80C19.toInt(), border = FasoTokens.GOLD, glyph = FasoTokens.WHITE,
    )

    val ALL = listOf(ORIGINAL, PRESTIGE, EMERAUDE, IVOIRE, ROUGE)

    /** Packs téléchargés et installés, observés par l'interface (état Compose). */
    val downloaded: SnapshotStateMap<String, IconPack> = mutableStateMapOf()

    fun installed(): List<IconPack> = downloaded.values.sortedBy { it.name.orEmpty().lowercase() }

    fun byId(id: String?): IconPack? = ALL.firstOrNull { it.id == id } ?: id?.let { downloaded[it] }
}
