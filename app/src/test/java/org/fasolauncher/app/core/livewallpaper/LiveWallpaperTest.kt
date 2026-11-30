package org.fasolauncher.app.core.livewallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LiveWallpaperTest {

    @Test
    fun `animation seulement visible, hors economie d energie et sans reduction des animations`() {
        assertTrue(LivePolicy.animate(visible = true, powerSave = false, reduceMotion = false))
        assertFalse(LivePolicy.animate(visible = false, powerSave = false, reduceMotion = false))
        assertFalse(LivePolicy.animate(visible = true, powerSave = true, reduceMotion = false))
        assertFalse(LivePolicy.animate(visible = true, powerSave = false, reduceMotion = true))
        assertEquals(50L, LivePolicy.FRAME_MS)
    }

    @Test
    fun `scenes connues, repli sur la nuit etoilee`() {
        assertEquals(LiveScene.DUNES, LiveScene.byId("dunes_crepuscule"))
        assertEquals(LiveScene.NUIT, LiveScene.byId("inconnue"))
        assertEquals(LiveScene.NUIT, LiveScene.byId(null))
        assertEquals(LiveScene.entries.size, LiveScene.entries.map { it.id }.toSet().size)
    }

    @Test
    fun `dessin de toutes les scenes sans erreur, y compris tailles nulles et defilement extreme`() {
        val renderer = LiveRenderer()
        val bitmap = Bitmap.createBitmap(90, 160, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        for (scene in LiveScene.entries) {
            for (offset in listOf(0f, 0.5f, 1f)) for (t in listOf(0L, 1_234L, 3_599_999L, Long.MAX_VALUE)) {
                renderer.draw(scene, canvas, 90, 160, t, offset)
            }
            renderer.draw(scene, canvas, 0, 0, 0L, 0f)
        }
    }
}
