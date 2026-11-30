package org.fasolauncher.app

import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.FileInputStream
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.feature.home.HomeActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Organisation des pages (lot V2) sur émulateur : ouverture depuis le menu de l'accueil,
 * déplacement, page principale utilisée par le bouton Accueil, suppression confirmée d'une page
 * non vide. Les vérifications portent sur la base Room et les réglages réellement persistés.
 */
@RunWith(AndroidJUnit4::class)
class PagesFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val c get() = context.container
    private val pkg = context.packageName
    private val timeout = 10_000L
    private var first = 0L
    private var second = 0L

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
            // Première page vide (zone libre pour l'appui long), seconde page avec une application.
            c.layout.clearAll()
            c.layout.initializeIfEmpty(c.gridSpec(), emptyList(), emptyList())
            first = c.layout.snapshot().pages.single().id
            second = c.layout.addPage()
            val app = c.apps.currentApps().firstOrNull()
            if (app != null) c.layout.addApp(app.key, app.label, c.gridSpec(), second)
        }
        device.pressHome()
        assertTrue(device.wait(Until.hasObject(By.res("home")), timeout))
        device.waitForIdle()
    }

    @After
    fun tearDown() {
        runBlocking { c.resetHome() }
    }

    private fun openOverview() {
        // Appui long au milieu de la première page (vide) puis « Organiser les pages ».
        val x = device.displayWidth / 2
        val y = device.displayHeight * 40 / 100
        repeat(3) {
            if (!device.hasObject(By.res("edit_sheet"))) {
                device.swipe(x, y, x, y, 200)
                device.wait(Until.hasObject(By.res("edit_sheet")), 3_000)
            }
        }
        assertTrue("Menu de l'accueil", device.hasObject(By.res("edit_sheet")))
        var row = device.wait(Until.findObject(By.res("edit_pages")), 3_000)
        if (row == null) {
            // Feuille partiellement dépliée sur petit écran : la déplier.
            val sheet = device.findObject(By.res("edit_sheet")).visibleBounds
            device.swipe(sheet.centerX(), sheet.top + 20, sheet.centerX(), device.displayHeight / 10, 20)
            row = device.wait(Until.findObject(By.res("edit_pages")), timeout)
        }
        row!!.click()
        assertTrue("Aperçu des pages", device.wait(Until.hasObject(By.res("pages_overview")), timeout))
    }

    @Test
    fun deplacer_definir_la_page_principale_et_supprimer() {
        openOverview()
        assertTrue(device.wait(Until.hasObject(By.res("page_card_1")), timeout))
        screenshot("90_pages_apercu")

        // Déplacer la seconde page en première position.
        device.findObject(By.res("page_left_1")).click()
        waitFor { c.layout.snapshot().pages.map { it.id }.takeIf { it == listOf(second, first) } }

        // La page désormais en seconde position (la page vide) devient la page principale.
        device.wait(Until.findObject(By.res("page_home_1")), timeout).click()
        waitFor { runBlocking { c.settings.current() }.homePageId?.takeIf { it == first } }

        // Le bouton Accueil ferme l'aperçu et ramène sur la page principale (index 1).
        device.pressHome()
        assertTrue(device.wait(Until.gone(By.res("pages_overview")), timeout))
        assertTrue("Page principale affichée", device.wait(Until.hasObject(By.res("home_page_1")), timeout))
        screenshot("91_pages_accueil_principale")

        // Suppression confirmée de la page non vide : les applications restent installées.
        openOverview()
        device.wait(Until.findObject(By.res("page_delete_0")), timeout).click()
        device.wait(Until.findObject(By.res("dialog_confirm")), timeout).click()
        waitFor { c.layout.snapshot().pages.map { it.id }.takeIf { it == listOf(first) } }
        assertEquals(1, runBlocking { c.layout.snapshot() }.pages.size)
        screenshot("92_pages_apres_suppression")
        device.pressBack()
    }

    private fun <T> waitFor(block: suspend () -> T?): T {
        val end = SystemClock.uptimeMillis() + timeout
        while (SystemClock.uptimeMillis() < end) {
            runBlocking { block() }?.let { return it }
            Thread.sleep(150)
        }
        error("Condition non atteinte en ${timeout} ms")
    }

    private fun shell(cmd: String): String {
        val pfd = instrumentation.uiAutomation.executeShellCommand(cmd)
        return FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }.also { pfd.close() }
    }

    private fun screenshot(name: String) {
        runCatching {
            shell("mkdir -p $SCREEN_DIR")
            shell("screencap -p $SCREEN_DIR/api${Build.VERSION.SDK_INT}_$name.png")
        }
    }

    private companion object {
        const val SCREEN_DIR = "/data/local/tmp/faso-screens"
    }
}
