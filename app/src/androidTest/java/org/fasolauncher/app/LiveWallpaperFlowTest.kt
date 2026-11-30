package org.fasolauncher.app

import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.FileInputStream
import java.util.regex.Pattern
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.livewallpaper.LiveRenderer
import org.fasolauncher.app.core.livewallpaper.LiveScene
import org.fasolauncher.app.feature.settings.Screen
import org.fasolauncher.app.feature.settings.SettingsActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Fonds animés (lot V3) sur émulateur : rendu réel des scènes (image non uniforme, qui change dans
 * le temps), choix d'une scène, ouverture de l'aperçu système ; puis, si l'interface système le
 * permet, confirmation réelle et vérification que le fond animé est actif.
 */
@RunWith(AndroidJUnit4::class)
class LiveWallpaperFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val c get() = context.container
    private val timeout = 10_000L

    @After
    fun tearDown() {
        // Retour à un fond fixe si le fond animé a été appliqué pendant le test.
        if (c.liveWallpaper.isActive()) runCatching { WallpaperManager.getInstance(context).clear() }
    }

    @Test
    fun chaque_scene_est_dessinee_et_s_anime() {
        val renderer = LiveRenderer()
        for (scene in LiveScene.entries) {
            val a = render(renderer, scene, 0L)
            val again = render(renderer, scene, 0L)
            val b = render(renderer, scene, 7_000L)
            assertTrue("$scene : image non uniforme", distinctColors(a) > 8)
            assertTrue("$scene : image fixe reproductible", a.sameAs(again))
            assertFalse("$scene : l'image change avec le temps", a.sameAs(b))
        }
    }

    @Test
    fun choisir_une_scene_ouvre_l_apercu_systeme() {
        device.dismissAnrDialogs()
        runBlocking {
            c.settings.setOnboardingDone(true)
            c.liveWallpaper.setScene(LiveScene.NUIT)
        }
        if (c.liveWallpaper.isActive()) WallpaperManager.getInstance(context).clear()
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_SCREEN, Screen.LIVE.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
        assertTrue(device.wait(Until.hasObject(By.res("live_wallpapers")), timeout))
        screenshot("97_fonds_animes")
        var use = device.wait(Until.findObject(By.res("live_use_dunes_crepuscule")), 3_000)
        if (use == null) {
            device.swipe(device.displayWidth / 2, device.displayHeight * 70 / 100, device.displayWidth / 2, device.displayHeight * 35 / 100, 20)
            use = device.wait(Until.findObject(By.res("live_use_dunes_crepuscule")), timeout)
        }
        use.click()
        waitFor { runBlocking { c.liveWallpaper.current() }.takeIf { it == LiveScene.DUNES } }

        // L'aperçu appartient au système (autre application) : rien n'est appliqué sans confirmation.
        val left = device.wait(Until.gone(By.res("live_wallpapers")), timeout)
        assertTrue("Aperçu système ouvert", left)
        assertFalse("Aucune application sans confirmation", c.liveWallpaper.isActive())
        device.waitForIdle()
        screenshot("98_apercu_systeme")

        // Confirmation réelle dans l'interface système, si elle est reconnue sur cet émulateur.
        val set = device.wait(Until.findObject(By.text(Pattern.compile("(?i)(set wallpaper|définir.*fond.*|appliquer)"))), 5_000)
        assumeTrue("Bouton de l'aperçu système non reconnu (interface propre à la version d'Android)", set != null)
        set.click()
        device.wait(Until.findObject(By.text(Pattern.compile("(?i)(home screen|écran d'accueil)"))), 3_000)?.click()
        val active = runCatching { waitFor { c.liveWallpaper.isActive().takeIf { it } } }.isSuccess
        assumeTrue("Fond animé non confirmé par l'interface système", active)
        // Le changement automatique des fonds fixes est suspendu pendant l'utilisation.
        runBlocking {
            c.rotation.setEnabled(true)
            assertEquals(null, c.rotation.runIfDue())
            c.rotation.setEnabled(false)
        }
        device.pressHome()
        device.waitForIdle()
        Thread.sleep(1_500)
        screenshot("99_accueil_fond_anime")
    }

    private fun render(renderer: LiveRenderer, scene: LiveScene, t: Long): Bitmap {
        val bmp = Bitmap.createBitmap(180, 320, Bitmap.Config.ARGB_8888)
        renderer.draw(scene, Canvas(bmp), bmp.width, bmp.height, t, 0.5f)
        return bmp
    }

    private fun distinctColors(bmp: Bitmap): Int {
        val set = HashSet<Int>()
        for (y in 0 until bmp.height step 8) for (x in 0 until bmp.width step 8) set += bmp.getPixel(x, y)
        return set.size
    }

    private fun <T> waitFor(block: () -> T?): T {
        val end = SystemClock.uptimeMillis() + timeout
        while (SystemClock.uptimeMillis() < end) {
            block()?.let { return it }
            Thread.sleep(150)
        }
        error("Condition non atteinte en $timeout ms")
    }

    private fun shell(cmd: String): String {
        val pfd = instrumentation.uiAutomation.executeShellCommand(cmd)
        return FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }.also { pfd.close() }
    }

    private fun screenshot(name: String) {
        runCatching {
            shell("mkdir -p /data/local/tmp/faso-screens")
            shell("screencap -p /data/local/tmp/faso-screens/api${Build.VERSION.SDK_INT}_$name.png")
        }
    }
}
