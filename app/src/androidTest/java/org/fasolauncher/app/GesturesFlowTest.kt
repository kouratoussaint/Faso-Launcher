package org.fasolauncher.app

import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.FileInputStream
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.gestures.GestureAction
import org.fasolauncher.app.core.gestures.GestureKind
import org.fasolauncher.app.feature.home.HomeActivity
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Gestes de l'accueil (lot V2), sur une page vide pour viser une zone sans icône. */
@RunWith(AndroidJUnit4::class)
class GesturesFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val c get() = context.container
    private val pkg = context.packageName
    private val timeout = 10_000L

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
            // Page vide : seul le dock reste, toute la grille est une zone libre.
            c.layout.clearAll()
            c.layout.initializeIfEmpty(c.gridSpec(), emptyList(), emptyList())
        }
        device.pressHome()
        assertTrue(device.wait(Until.hasObject(By.res("home")), timeout))
        device.waitForIdle()
    }

    @After
    fun tearDown() {
        runBlocking { c.resetHome() }
    }

    private val cx get() = device.displayWidth / 2

    @Test
    fun glisser_vers_le_bas_ouvre_la_recherche_clavier_pret() {
        device.swipe(cx, device.displayHeight * 30 / 100, cx, device.displayHeight * 60 / 100, 12)
        assertTrue("Tiroir ouvert", device.wait(Until.hasObject(By.res("drawer")), timeout))
        val field = device.wait(Until.findObject(By.clazz("android.widget.EditText").focused(true)), timeout)
        assertTrue("Champ de recherche prêt", field != null)
        screenshot("80_geste_recherche")
        device.pressBack()
        device.pressBack()
    }

    @Test
    fun double_toucher_ouvre_les_reglages_et_un_geste_desactive_ne_fait_rien() {
        runBlocking {
            c.settings.setGesture(GestureKind.DOUBLE_TAP, GestureAction.Settings)
            c.settings.setGesture(GestureKind.SWIPE_UP, GestureAction.None)
        }
        Thread.sleep(500)
        device.swipe(cx, device.displayHeight * 60 / 100, cx, device.displayHeight * 30 / 100, 12)
        Thread.sleep(1_000)
        assertFalse("Glisser vers le haut désactivé : pas de tiroir", device.hasObject(By.res("drawer")))

        doubleTap(cx.toFloat(), device.displayHeight * 0.45f)
        assertTrue("Réglages ouverts par double toucher", device.wait(Until.hasObject(By.res("dashboard")), timeout))
        screenshot("81_geste_double_toucher")
    }

    private fun doubleTap(x: Float, y: Float) {
        val ui = instrumentation.uiAutomation
        fun tap(at: Long) {
            val down = MotionEvent.obtain(at, at, MotionEvent.ACTION_DOWN, x, y, 0).apply { source = InputDevice.SOURCE_TOUCHSCREEN }
            val up = MotionEvent.obtain(at, at + 40, MotionEvent.ACTION_UP, x, y, 0).apply { source = InputDevice.SOURCE_TOUCHSCREEN }
            ui.injectInputEvent(down, true)
            ui.injectInputEvent(up, true)
            down.recycle()
            up.recycle()
        }
        val t = SystemClock.uptimeMillis()
        tap(t)
        SystemClock.sleep(90)
        tap(SystemClock.uptimeMillis())
    }

    private fun shell(cmd: String): String {
        val pfd: ParcelFileDescriptor = instrumentation.uiAutomation.executeShellCommand(cmd)
        return FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }.also { pfd.close() }
    }

    private fun screenshot(name: String) {
        device.waitForIdle()
        Thread.sleep(600)
        shell("mkdir -p /data/local/tmp/faso-screens")
        shell("screencap -p /data/local/tmp/faso-screens/api${Build.VERSION.SDK_INT}_$name.png")
    }
}
