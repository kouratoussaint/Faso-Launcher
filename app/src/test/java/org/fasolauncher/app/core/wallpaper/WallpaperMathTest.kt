package org.fasolauncher.app.core.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperMathTest {

    @Test
    fun `echantillonnage borne a la taille utile`() {
        // Photo 12 Mpx (4000×3000) vers écran 1080×2400 : on peut diviser par 1 seulement (hauteur 3000 > 2400).
        assertEquals(1, WallpaperMath.sampleSize(4000, 3000, 1080, 2400))
        // Photo 8000×6000 vers 1080×2400 : /2 => 4000×3000 ≥ cible ; /4 => 2000×1500 < 2400.
        assertEquals(2, WallpaperMath.sampleSize(8000, 6000, 1080, 2400))
        // Grande image portrait 4320×9600 vers 1080×2400 : /4 exactement.
        assertEquals(4, WallpaperMath.sampleSize(4320, 9600, 1080, 2400))
        assertEquals(1, WallpaperMath.sampleSize(0, 0, 1080, 2400))
    }

    @Test
    fun `recadrage centre sans deformation`() {
        // Paysage 4000×3000 vers portrait 1080×2400 : on garde toute la hauteur, largeur centrée.
        val r = WallpaperMath.centerCrop(4000, 3000, 1080, 2400)
        assertEquals(3000, r.height())
        assertEquals(1350, r.width())
        assertEquals((4000 - 1350) / 2, r.left)
        // Rapport identique à la cible (à l'arrondi près).
        assertEquals(1080.0 / 2400.0, r.width().toDouble() / r.height(), 0.002)
        // Image déjà au bon format : tout est conservé.
        val same = WallpaperMath.centerCrop(1080, 2400, 1080, 2400)
        assertEquals(0, same.left)
        assertEquals(1080, same.width())
    }

    @Test
    fun `noms de fichiers internes surs`() {
        assertTrue(WallpaperMath.isSafeFileName("import_1700000000000.jpg"))
        assertFalse(WallpaperMath.isSafeFileName("../shared_prefs/x.xml"))
        assertFalse(WallpaperMath.isSafeFileName("a/b.jpg"))
        assertFalse(WallpaperMath.isSafeFileName(""))
        assertFalse(WallpaperMath.isSafeFileName("a..jpg"))
    }

    @Test
    fun `references encodees et decodees`() {
        assertEquals(WallpaperRef.Builtin("nature_dunes"), WallpaperRef.decode(WallpaperRef.Builtin("nature_dunes").encode()))
        assertEquals(WallpaperRef.Imported("import_1.jpg"), WallpaperRef.decode("file:import_1.jpg"))
        assertNull(WallpaperRef.decode("file:../../etc/passwd"))
        assertNull(WallpaperRef.decode("autre"))
        assertNull(WallpaperRef.decode(null))
    }

    @Test
    fun `catalogue integre complet sauf collection documentaire vide`() {
        assertEquals(WallpaperCatalog.ALL.size, WallpaperCatalog.ALL.map { it.id }.toSet().size)
        // « Téléchargés » ne contient que les fonds des packs installés par l'utilisateur.
        assertTrue(WallpaperCatalog.ALL.none { it.collection == WallpaperCollection.TELECHARGES })
        WallpaperCollection.entries.filter { it != WallpaperCollection.DOCUMENTAIRE && it != WallpaperCollection.TELECHARGES }.forEach {
            assertTrue("$it vide", WallpaperCatalog.inCollection(it).isNotEmpty())
        }
        // Aucune ressource documentaire tant qu'aucune source/licence n'est validée.
        assertTrue(WallpaperCatalog.inCollection(WallpaperCollection.DOCUMENTAIRE).isEmpty())
    }
}
