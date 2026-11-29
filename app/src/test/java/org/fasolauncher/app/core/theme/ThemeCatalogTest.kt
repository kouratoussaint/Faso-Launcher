package org.fasolauncher.app.core.theme

import org.fasolauncher.app.core.designsystem.Contrast
import org.fasolauncher.app.core.icons.IconPacks
import org.fasolauncher.app.core.wallpaper.WallpaperCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeCatalogTest {

    @Test
    fun `identifiants uniques et repli sur Faso Original`() {
        assertEquals(ThemeCatalog.ALL.size, ThemeCatalog.ALL.map { it.id }.toSet().size)
        assertEquals(ThemeCatalog.ORIGINAL, ThemeCatalog.byId("inconnu"))
        assertEquals(ThemeCatalog.ORIGINAL, ThemeCatalog.byId(null))
    }

    @Test
    fun `chaque theme reference un pack et un fond existants`() {
        ThemeCatalog.ALL.forEach { t ->
            assertNotNull("${t.id} : pack ${t.iconPackId}", IconPacks.byId(t.iconPackId))
            assertNotNull("${t.id} : fond ${t.wallpaperId}", WallpaperCatalog.byId(t.wallpaperId))
        }
    }

    /** Texte normal 4,5:1 ; accents (boutons, contours actifs) 3:1 sur le fond. */
    @Test
    fun `toutes les palettes respectent WCAG AA`() {
        ThemeCatalog.ALL.forEach { t ->
            listOf("sombre" to t.dark, "clair" to t.light).forEach { (mode, p) ->
                fun check(label: String, fg: Int, bg: Int, min: Double) {
                    val r = Contrast.ratio(fg, bg)
                    assertTrue("${t.id} ($mode) $label : %.2f".format(r), r >= min)
                }
                check("texte/fond", p.onBackground, p.background, Contrast.AA_NORMAL)
                check("texte/surface", p.onBackground, p.surface, Contrast.AA_NORMAL)
                check("texte secondaire/fond", p.onSurfaceMuted, p.background, Contrast.AA_NORMAL)
                check("texte secondaire/surface", p.onSurfaceMuted, p.surface, Contrast.AA_NORMAL)
                check("texte sur accent", p.onAccent, p.accent, Contrast.AA_NORMAL)
                check("accent/fond", p.accent, p.background, Contrast.AA_LARGE)
                check("accent/surface", p.accent, p.surface, Contrast.AA_LARGE)
                check("danger/surface", p.danger, p.surface, Contrast.AA_LARGE)
                assertEquals(mode == "sombre", p.isDark)
            }
        }
    }
}
