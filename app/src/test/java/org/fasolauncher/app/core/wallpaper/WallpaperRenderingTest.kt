package org.fasolauncher.app.core.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.prefs.SettingsRepository
import org.fasolauncher.app.core.theme.ThemeApplier
import org.fasolauncher.app.core.theme.ThemeCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WallpaperRenderingTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** Chaque illustration est réellement dessinée : nombreuses couleurs distinctes, aucun pixel transparent. */
    @Test
    fun `tous les fonds integres se dessinent`() {
        val service = WallpaperService(context)
        WallpaperCatalog.ALL.forEach { spec ->
            val bmp = service.render(spec, 108, 240)
            val colors = HashSet<Int>()
            var transparent = 0
            for (y in 0 until bmp.height step 6) for (x in 0 until bmp.width step 6) {
                val px = bmp.getPixel(x, y)
                colors += px
                if (Color.alpha(px) < 255) transparent++
            }
            assertTrue("${spec.id} : ${colors.size} couleurs", colors.size >= 8)
            assertEquals("${spec.id} : pixels transparents", 0, transparent)
            bmp.recycle()
        }
    }

    @Test
    fun `import d'une image recadree a la taille de l'ecran`() = runBlocking {
        val service = WallpaperService(context)
        // Image paysage 1200×600 enregistrée dans un fichier.
        val src = Bitmap.createBitmap(1200, 600, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(200, 60, 40)) }
        val file = File(context.cacheDir, "source.png")
        file.outputStream().use { src.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val name = service.import(Uri.fromFile(file))
        assertTrue(WallpaperMath.isSafeFileName(name))
        val out = File(File(context.filesDir, "wallpapers"), name)
        assertTrue(out.exists())
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(out.path, bounds)
        val (sw, sh) = service.screenSize()
        assertEquals(sw, bounds.outWidth)
        assertEquals(sh, bounds.outHeight)
        assertTrue(service.importedFiles().contains(name))
        assertTrue(service.deleteImported(name))
        assertTrue(!out.exists())
    }

    @Test
    fun `fichier non image refuse`() = runBlocking {
        val service = WallpaperService(context)
        val file = File(context.cacheDir, "texte.txt").apply { writeText("pas une image") }
        val error = runCatching { service.import(Uri.fromFile(file)) }.exceptionOrNull()
        assertTrue(error is WallpaperException)
    }

    @Test
    fun `application d'un fond et memorisation de la reference`() = runBlocking {
        val service = WallpaperService(context)
        val spec = WallpaperCatalog.byId("nature_dunes")!!
        service.applyBuiltin(spec, WallpaperTarget.BOTH)
        val shadow = shadowOf(WallpaperManager.getInstance(context))
        assertNotNull(shadow.getBitmap(WallpaperManager.FLAG_SYSTEM))
        assertNotNull(shadow.getBitmap(WallpaperManager.FLAG_LOCK))
        assertEquals(WallpaperRef.Builtin("nature_dunes"), service.lastApplied.first())
    }

    @Test
    fun `theme applique de facon atomique puis retour au precedent`() = runBlocking {
        val store = PreferenceDataStoreFactory.create { File(context.filesDir, "test_theme_${System.nanoTime()}.preferences_pb") }
        val settings = SettingsRepository(store)
        val service = WallpaperService(context)
        val applier = ThemeApplier(settings, service)
        val shadow = shadowOf(WallpaperManager.getInstance(context))

        // Fond refusé par le système : aucune préférence ne change.
        shadow.setIsSetWallpaperAllowed(false)
        val failed = applier.apply(ThemeCatalog.PRESTIGE, withWallpaper = true)
        assertTrue(failed.isFailure)
        assertEquals(ThemeCatalog.ORIGINAL.id, settings.current().themeId)
        assertNull(settings.current().previousThemeId)

        // Fond autorisé : thème, pack et fond appliqués ensemble.
        shadow.setIsSetWallpaperAllowed(true)
        assertTrue(applier.apply(ThemeCatalog.PRESTIGE, withWallpaper = true).isSuccess)
        assertEquals("faso_prestige", settings.current().themeId)
        assertEquals("prestige", settings.current().iconPackId)
        assertEquals(ThemeCatalog.ORIGINAL.id, settings.current().previousThemeId)
        assertEquals(WallpaperRef.Builtin(ThemeCatalog.PRESTIGE.wallpaperId), service.lastApplied.first())

        // Retour au thème précédent.
        val reverted = applier.revert(withWallpaper = false).getOrThrow()
        assertEquals(ThemeCatalog.ORIGINAL.id, reverted?.id)
        assertEquals("original", settings.current().iconPackId)
    }
}
