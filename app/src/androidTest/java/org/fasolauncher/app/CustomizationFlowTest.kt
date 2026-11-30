package org.fasolauncher.app

import android.content.Intent
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.FileInputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.wallpaper.WallpaperRef
import org.fasolauncher.app.feature.home.HomeActivity
import org.fasolauncher.app.feature.settings.Screen
import org.fasolauncher.app.feature.settings.SettingsActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith

/**
 * Phase 3 sur émulateur : application réelle d'un thème (pack + couleurs + fond via
 * WallpaperManager), d'un fond de la galerie sur les deux écrans, d'un pack d'icônes, retour au
 * thème précédent et collection documentaire vide.
 */
@RunWith(AndroidJUnit4::class)
class CustomizationFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val c get() = context.container
    private val pkg = context.packageName
    private val timeout = 20_000L

    @get:Rule
    val failureCapture = object : TestWatcher() {
        override fun failed(e: Throwable?, description: Description) {
            runCatching {
                screenshot("ECHEC_${description.methodName}")
                val dir = context.getExternalFilesDir(null) ?: return
                val file = java.io.File(dir, "hierarchy.xml")
                device.dumpWindowHierarchy(file)
                shell("cp ${file.absolutePath} $SCREEN_DIR/api${Build.VERSION.SDK_INT}_ECHEC_${description.methodName}.xml")
            }
        }
    }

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
        }
    }

    @Test
    fun application_d_un_theme_puis_retour_au_precedent() {
        open(Screen.THEMES)
        assertTrue(device.wait(Until.hasObject(By.res("themes")), timeout))
        screenshot("20_themes")
        device.wait(Until.findObject(By.res("theme_preview_faso_prestige")), timeout)?.click()
            ?: run {
                device.findObject(By.res("themes")).scroll(Direction.DOWN, 0.6f)
                device.wait(Until.findObject(By.res("theme_preview_faso_prestige")), timeout).click()
            }
        assertTrue(device.wait(Until.hasObject(By.res("theme_preview")), timeout))
        screenshot("21_apercu_theme")
        device.findObject(By.res("theme_preview_apply")).click()
        device.wait(Until.findObject(By.res("dialog_confirm")), timeout).click()
        waitFor { runBlocking { c.settings.current() }.themeId.takeIf { it == "faso_prestige" } }
        assertEquals("prestige", runBlocking { c.settings.current() }.iconPackId)
        assertEquals(WallpaperRef.Builtin("nature_savane_nuit"), runBlocking { c.wallpapers.lastApplied.first() })

        device.pressHome()
        assertTrue(device.wait(Until.hasObject(By.res("home")), timeout))
        screenshot("22_accueil_prestige")

        // Retour au thème précédent (Faso Original).
        open(Screen.THEMES)
        device.wait(Until.findObject(By.res("theme_revert")), timeout).click()
        waitFor { runBlocking { c.settings.current() }.themeId.takeIf { it == "faso_original" } }
        assertEquals("original", runBlocking { c.settings.current() }.iconPackId)
    }

    @Test
    fun galerie_fond_applique_sur_les_deux_ecrans_et_archives_vides() {
        open(Screen.GALLERY)
        assertTrue(device.wait(Until.hasObject(By.res("gallery")), timeout))
        screenshot("23_galerie")
        revealInRow("gallery_filters", "gallery_filter_DOCUMENTAIRE").click()
        assertTrue(device.wait(Until.hasObject(By.res("gallery_doc_empty")), timeout))
        screenshot("24_archives_vides")
        revealInRow("gallery_filters", "gallery_filter_NATURE").click()
        device.wait(Until.findObject(By.res("wp_spec_nature_savane_aube")), timeout).click()
        assertTrue(device.wait(Until.hasObject(By.res("wallpaper_preview")), timeout))
        screenshot("25_apercu_fond")
        device.findObject(By.res("wp_apply")).click()
        device.wait(Until.findObject(By.res("wp_target_BOTH")), timeout).click()
        device.findObject(By.res("wp_target_confirm")).click()
        waitFor { runBlocking { c.wallpapers.lastApplied.first() }?.takeIf { it == WallpaperRef.Builtin("nature_savane_aube") } }
        device.pressHome()
        assertTrue(device.wait(Until.hasObject(By.res("home")), timeout))
        screenshot("26_accueil_fond_savane")
    }

    @Test
    fun pack_d_icones_rouge_puis_icones_du_systeme() {
        open(Screen.ICONS)
        assertTrue(device.wait(Until.hasObject(By.res("icons_screen")), timeout))
        screenshot("27_packs_icones")
        revealVertically("pack_rouge").click()
        waitFor { runBlocking { c.settings.current() }.iconPackId.takeIf { it == "rouge" } }
        device.pressHome()
        assertTrue(device.wait(Until.hasObject(By.res("home")), timeout))
        screenshot("28_accueil_pack_rouge")
        open(Screen.ICONS)
        revealVertically("pack_system").click()
        waitFor { runBlocking { c.settings.current() }.iconPackId.takeIf { it == "system" } }
    }

    /** Fait défiler une rangée horizontale (dans les deux sens) jusqu'à l'élément demandé. */
    private fun revealInRow(row: String, tag: String): androidx.test.uiautomator.UiObject2 {
        device.wait(Until.findObject(By.res(tag)), 2_000)?.let { return it }
        val container = device.wait(Until.findObject(By.res(row)), timeout)
        for (direction in listOf(Direction.RIGHT, Direction.LEFT)) {
            repeat(8) {
                container.scroll(direction, 0.6f)
                device.findObject(By.res(tag))?.let { return it }
            }
        }
        throw AssertionError("Élément $tag introuvable")
    }

    /** Fait défiler le premier conteneur défilant vertical jusqu'à l'élément demandé. */
    private fun revealVertically(tag: String): androidx.test.uiautomator.UiObject2 {
        device.wait(Until.findObject(By.res(tag)), 2_000)?.let { return it }
        repeat(8) {
            device.findObject(By.scrollable(true))?.scroll(Direction.DOWN, 0.5f)
            device.findObject(By.res(tag))?.let { return it }
        }
        throw AssertionError("Élément $tag introuvable")
    }

    private fun open(screen: Screen) {
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_SCREEN, screen.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
        device.waitForIdle()
    }

    private fun <T : Any> waitFor(block: () -> T?): T {
        val end = SystemClock.uptimeMillis() + timeout
        while (SystemClock.uptimeMillis() < end) {
            block()?.let { return it }
            Thread.sleep(150)
        }
        return block() ?: throw AssertionError("Condition non atteinte en ${timeout / 1000} s")
    }

    private fun shell(cmd: String): String {
        val pfd: ParcelFileDescriptor = instrumentation.uiAutomation.executeShellCommand(cmd)
        return FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }.also { pfd.close() }
    }

    private fun screenshot(name: String) {
        device.waitForIdle()
        Thread.sleep(600)
        shell("mkdir -p $SCREEN_DIR")
        shell("screencap -p $SCREEN_DIR/api${Build.VERSION.SDK_INT}_$name.png")
    }

    private companion object {
        const val SCREEN_DIR = "/data/local/tmp/faso-screens"
    }
}
