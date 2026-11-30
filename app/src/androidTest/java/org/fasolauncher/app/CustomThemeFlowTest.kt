package org.fasolauncher.app

import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.FileInputStream
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.designsystem.Contrast
import org.fasolauncher.app.core.theme.CustomThemeRegistry
import org.fasolauncher.app.core.theme.ThemeCatalog
import org.fasolauncher.app.core.theme.resolvePalette
import org.fasolauncher.app.feature.settings.Screen
import org.fasolauncher.app.feature.settings.SettingsActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith

/**
 * Éditeur de thèmes (lot V3) sur émulateur : création (nom, fond clair, accent trop pâle ajusté),
 * application immédiate, persistance dans le fichier, puis suppression du thème actif qui rétablit
 * le thème d'origine.
 */
@RunWith(AndroidJUnit4::class)
class CustomThemeFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val c get() = context.container
    private val timeout = 10_000L

    @get:Rule
    val failureCapture = object : TestWatcher() {
        override fun failed(e: Throwable?, description: Description) {
            runCatching {
                screenshot("ECHEC_${description.methodName}")
                val dir = context.getExternalFilesDir(null) ?: return
                val file = java.io.File(dir, "hierarchy.xml")
                device.dumpWindowHierarchy(file)
                shell("cp ${file.absolutePath} /data/local/tmp/faso-screens/api${Build.VERSION.SDK_INT}_ECHEC_${description.methodName}.xml")
            }
        }
    }

    @Before
    fun setUp() {
        device.dismissAnrDialogs()
        runBlocking {
            CustomThemeRegistry.themes.keys.toList().forEach { c.customThemes.delete(it) }
            c.settings.setOnboardingDone(true)
            c.themes.apply(ThemeCatalog.ORIGINAL, withWallpaper = false)
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            CustomThemeRegistry.themes.keys.toList().forEach { c.customThemes.delete(it) }
            c.themes.apply(ThemeCatalog.ORIGINAL, withWallpaper = false)
        }
    }

    @Test
    fun creer_appliquer_puis_supprimer_un_theme() {
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_SCREEN, Screen.THEMES.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
        assertTrue("Écran des thèmes", device.wait(Until.hasObject(By.res("themes")), timeout))
        val create = device.wait(Until.findObject(By.res("theme_create")), timeout)
        assertNotNull("Bouton « Créer un thème »", create)
        create.click()
        assertTrue(device.wait(Until.hasObject(By.res("theme_editor")), timeout))

        val nameField = device.wait(Until.findObject(By.res("theme_name")), timeout)
        (nameField.findObject(By.clazz("android.widget.EditText")) ?: nameField).text = "Harmattan"
        hideKeyboard()
        // Fond ivoire (8e pastille) et accent or : trop pâle sur fond clair, il doit être ajusté.
        find("swatch_bg_7").click()
        find("swatch_accent_0").click()
        scrollTo("theme_accent_adjusted")
        screenshot("95_editeur_theme")
        device.wait(Until.findObject(By.res("theme_save")), timeout).click()

        val id = waitFor { runBlocking { c.settings.current() }.themeId.takeIf { it.startsWith("custom_") } }
        val saved = CustomThemeRegistry.themes[id]
        assertNotNull(saved)
        assertEquals("Harmattan", saved!!.name)
        val palette = resolvePalette(runBlocking { c.settings.current() }, systemDark = false)
        assertTrue("Thème clair", !palette.isDark)
        assertTrue("Accent lisible", Contrast.ratio(palette.accent, palette.background) >= Contrast.AA_LARGE)
        assertTrue("Fichier écrit", java.io.File(context.filesDir, "custom_themes.json").readText().contains("Harmattan"))

        // Retour à la liste : la carte du thème personnalisé est proposée en modification.
        val edit = device.wait(Until.findObject(By.res("theme_edit_$id")), timeout) ?: run {
            device.findObject(By.res("theme_filter_custom"))?.click()
            device.wait(Until.findObject(By.res("theme_edit_$id")), timeout)
        }
        assertNotNull("Carte du thème", edit)
        screenshot("96_liste_themes_perso")
        edit!!.click()
        assertTrue(device.wait(Until.hasObject(By.res("theme_editor")), timeout))
        device.wait(Until.findObject(By.res("theme_delete")), timeout).click()
        device.wait(Until.findObject(By.res("dialog_confirm")), timeout).click()
        waitFor { runBlocking { c.settings.current() }.themeId.takeIf { it == ThemeCatalog.ORIGINAL.id } }
        waitFor { CustomThemeRegistry.themes.isEmpty().takeIf { it } }
        device.pressBack()
    }

    /** Élément de l'éditeur, en faisant défiler l'écran si besoin (petits écrans). */
    private fun find(tag: String): androidx.test.uiautomator.UiObject2 {
        scrollTo(tag)
        return device.wait(Until.findObject(By.res(tag)), timeout)
    }

    private fun scrollTo(tag: String) {
        repeat(5) {
            if (device.hasObject(By.res(tag))) return
            device.swipe(device.displayWidth / 2, device.displayHeight * 70 / 100, device.displayWidth / 2, device.displayHeight * 35 / 100, 20)
            device.waitForIdle()
        }
        assertTrue("$tag visible", device.wait(Until.hasObject(By.res(tag)), timeout))
    }

    private fun hideKeyboard() {
        device.waitForIdle()
        if (shell("dumpsys input_method").contains("mInputShown=true")) {
            device.pressBack()
            device.waitForIdle()
        }
        assertTrue("Éditeur toujours affiché", device.wait(Until.hasObject(By.res("theme_editor")), timeout))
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
            device.waitForIdle()
            shell("mkdir -p /data/local/tmp/faso-screens")
            shell("screencap -p /data/local/tmp/faso-screens/api${Build.VERSION.SDK_INT}_$name.png")
        }
    }
}
