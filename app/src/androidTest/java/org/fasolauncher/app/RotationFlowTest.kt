package org.fasolauncher.app

import android.content.Intent
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.FileInputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.wallpaper.RotationInterval
import org.fasolauncher.app.core.wallpaper.RotationSource
import org.fasolauncher.app.core.wallpaper.WallpaperRef
import org.fasolauncher.app.feature.home.HomeActivity
import org.fasolauncher.app.feature.settings.Screen
import org.fasolauncher.app.feature.settings.SettingsActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Changement automatique du fond (lot V2) : réel, sans travail en arrière-plan. */
@RunWith(AndroidJUnit4::class)
class RotationFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val c get() = context.container
    private val pkg = context.packageName
    private val timeout = 20_000L

    @Before
    fun setUp() {
        device.dismissAnrDialogs()
        val cmd = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "cmd role add-role-holder android.app.role.HOME $pkg"
        } else {
            "cmd package set-home-activity $pkg/${HomeActivity::class.java.name}"
        }
        shell(cmd)
        runBlocking {
            c.settings.setOnboardingDone(true)
            c.resetHome()
            c.rotation.setSource(RotationSource.NATURE)
            c.rotation.setInterval(RotationInterval.HOURLY)
            c.rotation.setLockScreenToo(false)
        }
    }

    @After
    fun tearDown() {
        runBlocking { c.rotation.setEnabled(false) }
    }

    private fun waitApplied(predicate: (WallpaperRef?) -> Boolean): WallpaperRef? {
        val end = System.currentTimeMillis() + timeout
        while (System.currentTimeMillis() < end) {
            val ref = runBlocking { c.wallpapers.lastApplied.first() }
            if (predicate(ref)) return ref
            Thread.sleep(300)
        }
        return runBlocking { c.wallpapers.lastApplied.first() }
    }

    @Test
    fun fond_suivant_applique_au_retour_sur_l_accueil_quand_l_echeance_est_atteinte() {
        runBlocking {
            c.rotation.setEnabled(true)
            c.rotation.markLastAt(System.currentTimeMillis() - 2 * 60 * 60 * 1000L) // il y a 2 h
        }
        val before = runBlocking { c.rotation.settings.first().lastRef }
        device.pressHome()
        val applied = waitApplied { it != null && it.encode() != before && runBlocking { c.rotation.settings.first().lastRef } == it.encode() }
        val s = runBlocking { c.rotation.settings.first() }
        assertEquals("Fond suivant appliqué et mémorisé", applied?.encode(), s.lastRef)
        assertTrue("Fond de la collection Nature", (applied as WallpaperRef.Builtin).id.isNotBlank())
        screenshot("90_rotation_accueil")

        // Échéance non atteinte : un nouveau retour à l'accueil ne change rien.
        val lastAt = s.lastAt
        device.pressHome()
        Thread.sleep(3_000)
        assertEquals(lastAt, runBlocking { c.rotation.settings.first().lastAt })
    }

    @Test
    fun changer_maintenant_depuis_les_reglages() {
        runBlocking { c.rotation.setEnabled(true) }
        val before = runBlocking { c.rotation.settings.first().lastRef }
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_SCREEN, Screen.ROTATION.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
        assertTrue(device.wait(Until.hasObject(By.res("rotation")), timeout))
        screenshot("91_rotation_reglages")
        // Sur petit écran (API 26 : 320×640), le bouton est sous la ligne de flottaison.
        var now = device.findObject(By.res("rotation_now"))
        repeat(4) {
            if (now == null) {
                device.swipe(device.displayWidth / 2, device.displayHeight * 75 / 100, device.displayWidth / 2, device.displayHeight * 30 / 100, 20)
                now = device.wait(Until.findObject(By.res("rotation_now")), 2_000)
            }
        }
        assertNotNull("Bouton « Changer maintenant » atteint", now)
        now!!.click()
        val applied = waitApplied { it != null && runBlocking { c.rotation.settings.first().lastRef } != before }
        assertTrue("Un fond a été appliqué", applied != null && runBlocking { c.rotation.settings.first().lastRef } != before)
    }

    private fun shell(cmd: String): String {
        val pfd: ParcelFileDescriptor = instrumentation.uiAutomation.executeShellCommand(cmd)
        return FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }.also { pfd.close() }
    }

    private fun screenshot(name: String) {
        device.waitForIdle()
        Thread.sleep(800)
        shell("mkdir -p /data/local/tmp/faso-screens")
        shell("screencap -p /data/local/tmp/faso-screens/api${Build.VERSION.SDK_INT}_$name.png")
    }
}
