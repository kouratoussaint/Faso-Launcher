package org.fasolauncher.app.core.wallpaper

import android.graphics.Canvas
import androidx.annotation.StringRes
import org.fasolauncher.app.R

/** Collections de la galerie. */
enum class WallpaperCollection(@StringRes val nameRes: Int) {
    PATRIMOINE(R.string.wp_col_patrimoine),
    CULTURE(R.string.wp_col_culture),
    NATURE(R.string.wp_col_nature),
    ABSTRAIT(R.string.wp_col_abstrait),
    /** Portraits et archives documentaires : vide tant qu'aucune ressource n'est validée (source, licence). */
    DOCUMENTAIRE(R.string.wp_col_documentaire),
}

/**
 * Fond d'écran intégré : illustration originale dessinée en code (création Faso Launcher),
 * clairement présentée comme illustration et non comme photographie documentaire.
 */
data class WallpaperSpec(
    val id: String,
    val collection: WallpaperCollection,
    @StringRes val nameRes: Int,
    /** Fond majoritairement sombre (texte clair par-dessus). */
    val isDark: Boolean,
    val render: (Canvas, Int, Int) -> Unit,
)

object WallpaperCatalog {
    val ALL: List<WallpaperSpec> = listOf(
        WallpaperSpec("patrimoine_facade_ocre", WallpaperCollection.PATRIMOINE, R.string.wp_facade_ocre, false) { c, w, h -> WallpaperArt.facade(c, w, h, night = false) },
        WallpaperSpec("patrimoine_motifs_muraux", WallpaperCollection.PATRIMOINE, R.string.wp_motifs_muraux, true) { c, w, h -> WallpaperArt.facade(c, w, h, night = true) },
        WallpaperSpec("patrimoine_greniers", WallpaperCollection.PATRIMOINE, R.string.wp_greniers, true) { c, w, h -> WallpaperArt.granaries(c, w, h) },
        WallpaperSpec("culture_losanges", WallpaperCollection.CULTURE, R.string.wp_losanges, true) { c, w, h -> WallpaperArt.diamonds(c, w, h) },
        WallpaperSpec("culture_bandes", WallpaperCollection.CULTURE, R.string.wp_bandes, true) { c, w, h -> WallpaperArt.stripes(c, w, h) },
        WallpaperSpec("culture_chevrons", WallpaperCollection.CULTURE, R.string.wp_chevrons, true) { c, w, h -> WallpaperArt.chevrons(c, w, h) },
        WallpaperSpec("culture_damier", WallpaperCollection.CULTURE, R.string.wp_damier, true) { c, w, h -> WallpaperArt.checker(c, w, h) },
        WallpaperSpec("nature_savane_aube", WallpaperCollection.NATURE, R.string.wp_savane_aube, true) { c, w, h -> WallpaperArt.savanna(c, w, h, WallpaperArt.Sky.DAWN) },
        WallpaperSpec("nature_savane_nuit", WallpaperCollection.NATURE, R.string.wp_savane_nuit, true) { c, w, h -> WallpaperArt.savanna(c, w, h, WallpaperArt.Sky.NIGHT) },
        WallpaperSpec("nature_crepuscule", WallpaperCollection.NATURE, R.string.wp_crepuscule, true) { c, w, h -> WallpaperArt.savanna(c, w, h, WallpaperArt.Sky.DUSK) },
        WallpaperSpec("nature_dunes", WallpaperCollection.NATURE, R.string.wp_dunes, false) { c, w, h -> WallpaperArt.dunes(c, w, h) },
        WallpaperSpec("abstrait_drapeau", WallpaperCollection.ABSTRAIT, R.string.wp_drapeau, true) { c, w, h -> WallpaperArt.flagWaves(c, w, h) },
        WallpaperSpec("abstrait_lignes_or", WallpaperCollection.ABSTRAIT, R.string.wp_lignes_or, true) { c, w, h -> WallpaperArt.goldLines(c, w, h) },
        WallpaperSpec("abstrait_rayons", WallpaperCollection.ABSTRAIT, R.string.wp_rayons, true) { c, w, h -> WallpaperArt.sunburst(c, w, h) },
        WallpaperSpec("abstrait_ivoire", WallpaperCollection.ABSTRAIT, R.string.wp_ivoire, false) { c, w, h -> WallpaperArt.ivory(c, w, h) },
    )

    fun byId(id: String?): WallpaperSpec? = ALL.firstOrNull { it.id == id }

    fun inCollection(collection: WallpaperCollection): List<WallpaperSpec> = ALL.filter { it.collection == collection }
}
