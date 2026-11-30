package org.fasolauncher.app.core.wallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecipeArtTest {
    @Test
    fun `chaque style se dessine avec son minimum de couleurs et au maximum`() {
        val bmp = Bitmap.createBitmap(60, 120, Bitmap.Config.ARGB_8888)
        val palette = listOf(0xFF102030.toInt(), 0xFFF0C040.toInt(), 0xFFA80C19.toInt(), 0xFF0E6B3A.toInt(), 0xFFF7F1E3.toInt(), 0xFF000000.toInt())
        for (style in RecipeStyle.entries) for (n in listOf(style.minColors, 6)) {
            RecipeArt.render(WallpaperRecipe("r", "R", style, palette.take(n)), Canvas(bmp), 60, 120)
        }
        RecipeArt.render(WallpaperRecipe("r", "R", RecipeStyle.RAYS, palette.take(3)), Canvas(bmp), 0, 0)
    }

    @Test
    fun `fiche de galerie et luminosite`() {
        val dark = WallpaperRecipe("nuit", "Nuit", RecipeStyle.STARS, listOf(0xFF08151E.toInt(), 0xFF123A3A.toInt(), 0xFF203040.toInt()))
        val light = WallpaperRecipe("jour", "Jour", RecipeStyle.GRADIENT, listOf(0xFFF7F1E3.toInt(), 0xFFFFFFFF.toInt()))
        assertTrue(dark.isDark)
        assertFalse(light.isDark)
        val spec = RecipeArt.toSpec("dl_pack", dark)
        assertEquals("dl_pack__nuit", spec.id)
        assertEquals("dl_pack", spec.packId)
        assertEquals(WallpaperCollection.TELECHARGES, spec.collection)
    }
}
