package org.fasolauncher.app

import android.content.Intent
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import java.io.FileInputStream
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.feature.home.HomeActivity
import org.fasolauncher.app.feature.settings.Screen
import org.fasolauncher.app.feature.settings.SettingsActivity
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Captures avec la taille de police système à 200 % (réglage d'accessibilité Android), pour revue
 * visuelle des troncatures et chevauchements. Le réglage est global : la CI exécute cette classe à
 * part, après les autres tests, et il est toujours remis à 100 %.
 */
@ModifieReglagesGlobaux
@RunWith(AndroidJUnit4::class)
class PoliceAgrandieTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val c get() = context.container
    private val pkg = context.packageName

    @Before
    fun setUp() {
        val cmd = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "cmd role add-role-holder android.app.role.HOME $pkg"
        } else {
            "cmd package set-home-activity $pkg/${HomeActivity::class.java.name}"
        }
        shell(cmd)
        runBlocking { c.resetHome() }
        shell("settings put system font_scale 2.0")
        Thread.sleep(2_000)
        device.dismissAnrDialogs()
    }

    @After
    fun tearDown() {
        shell("settings put system font_scale 1.0")
        Thread.sleep(2_000)
        device.dismissAnrDialogs()
    }

    private fun settings(screen: Screen) = ActivityScenario.launch<SettingsActivity>(
        Intent(context, SettingsActivity::class.java).putExtra(SettingsActivity.EXTRA_SCREEN, screen.name),
    )

    @Test
    fun captures_police_200_pourcent() {
        runBlocking { c.settings.setOnboardingDone(false) }
        settings(Screen.DASHBOARD).use {
            screenshot("40_police200_bienvenue")
            rule.onNodeWithTag("welcome_start").performClick()
            screenshot("41_police200_role")
        }
        runBlocking { c.settings.setOnboardingDone(true) }
        listOf(
            Screen.DASHBOARD to "42_police200_tableau_de_bord",
            Screen.THEMES to "43_police200_themes",
            Screen.HOME_SETTINGS to "44_police200_reglages_accueil",
        ).forEach { (screen, name) -> settings(screen).use { screenshot(name) } }
        ActivityScenario.launch(HomeActivity::class.java).use {
            screenshot("45_police200_accueil")
            rule.onNodeWithTag("dock_apps_button").performClick()
            screenshot("46_police200_tiroir")
        }
    }

    private fun shell(cmd: String): String {
        val pfd: ParcelFileDescriptor = instrumentation.uiAutomation.executeShellCommand(cmd)
        return FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }.also { pfd.close() }
    }

    private fun screenshot(name: String) {
        rule.waitForIdle()
        device.waitForIdle()
        device.dismissAnrDialogs()
        Thread.sleep(600)
        shell("mkdir -p $SCREEN_DIR")
        shell("screencap -p $SCREEN_DIR/api${Build.VERSION.SDK_INT}_$name.png")
    }

    private companion object {
        const val SCREEN_DIR = "/data/local/tmp/faso-screens"
    }
}
