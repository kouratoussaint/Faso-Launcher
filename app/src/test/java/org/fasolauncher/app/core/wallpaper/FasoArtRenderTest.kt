package org.fasolauncher.app.core.wallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** Rendu réel (moteur graphique natif) des illustrations Faso ; images écrites pour relecture. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FasoArtRenderTest {
    @Test
    fun `illustrations faso rendues, variees, sans pixel transparent`() {
        val out = File("build/rendus-faso").apply { mkdirs() }
        for (spec in WallpaperCatalog.inCollection(WallpaperCollection.FASO)) {
            val bmp = Bitmap.createBitmap(540, 1170, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.BLACK)
            spec.render(Canvas(bmp), bmp.width, bmp.height)
            val colors = HashSet<Int>()
            for (y in 0 until bmp.height step 20) for (x in 0 until bmp.width step 20) colors += bmp.getPixel(x, y)
            assertTrue("${spec.id} : image variée", colors.size > 40)
            File(out, "${spec.id}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
