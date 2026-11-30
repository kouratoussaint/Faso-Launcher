package org.fasolauncher.app.core.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RotationPlanTest {
    private val all = WallpaperCatalog.ALL

    @Test
    fun `sources toutes, une collection ou images importees`() {
        assertEquals(all.size, RotationPlan.candidates(RotationSource.ALL, all, emptyList()).size)
        val nature = RotationPlan.candidates(RotationSource.NATURE, all, emptyList())
        assertTrue(nature.isNotEmpty())
        assertTrue(nature.all { WallpaperCatalog.byId((it as WallpaperRef.Builtin).id)!!.collection == WallpaperCollection.NATURE })
        assertEquals(
            listOf(WallpaperRef.Imported("a.webp"), WallpaperRef.Imported("b.webp")),
            RotationPlan.candidates(RotationSource.IMPORTED, all, listOf("b.webp", "a.webp")),
        )
    }

    @Test
    fun `fond suivant dans l'ordre, retour au debut, premier si inconnu`() {
        val list = listOf(WallpaperRef.Builtin("a"), WallpaperRef.Builtin("b"), WallpaperRef.Builtin("c"))
        assertEquals(WallpaperRef.Builtin("a"), RotationPlan.next(list, null))
        assertEquals(WallpaperRef.Builtin("b"), RotationPlan.next(list, "spec:a"))
        assertEquals(WallpaperRef.Builtin("a"), RotationPlan.next(list, "spec:c"))
        assertEquals(WallpaperRef.Builtin("a"), RotationPlan.next(list, "file:supprime.webp"))
        assertNull(RotationPlan.next(emptyList(), "spec:a"))
    }

    @Test
    fun `echeance desactive, trop tot, ecoulee ou horloge revenue en arriere`() {
        val h = RotationPlan.HOUR_MS
        val on = RotationSettings(enabled = true, interval = RotationInterval.SIX_HOURS, lastAt = 100 * h)
        assertFalse(RotationPlan.isDue(on.copy(enabled = false), 200 * h))
        assertFalse(RotationPlan.isDue(on, 105 * h))
        assertTrue(RotationPlan.isDue(on, 106 * h))
        assertTrue("Heure du téléphone reculée", RotationPlan.isDue(on, 50 * h))
        assertTrue(RotationPlan.isDue(on.copy(lastAt = 0), 1))
    }
}
