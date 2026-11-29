package org.fasolauncher.app

import android.content.Intent
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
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
 * Audit d'accessibilité automatisé sur l'arbre sémantique Compose de chaque écran (fenêtres
 * contextuelles comprises) : tout élément cliquable doit offrir une cible tactile d'au moins
 * 48 × 48 dp et un libellé lisible par TalkBack. Captures à 200 % de police pour revue visuelle.
 */
@RunWith(AndroidJUnit4::class)
class AccessibilityAuditTest {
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
        runBlocking {
            c.settings.setOnboardingDone(true)
            c.resetHome()
        }
    }

    @After
    fun tearDown() {
        shell("settings put system font_scale 1.0")
    }

    private fun settings(screen: Screen) = ActivityScenario.launch<SettingsActivity>(
        Intent(context, SettingsActivity::class.java).putExtra(SettingsActivity.EXTRA_SCREEN, screen.name),
    )

    private fun check(screen: String) {
        rule.waitForIdle()
        val density = context.resources.displayMetrics.density
        val min = 48f * density - 1f
        val problems = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().mapNotNull { node ->
            val c = node.config
            if (c.getOrNull(SemanticsProperties.Disabled) != null) return@mapNotNull null
            val bounds = node.touchBoundsInRoot
            val label = c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
                ?: c.getOrNull(SemanticsProperties.Text)?.joinToString()
                ?: c.getOrNull(SemanticsActions.OnClick)?.label
            val tag = c.getOrNull(SemanticsProperties.TestTag) ?: "?"
            when {
                bounds.width < min || bounds.height < min ->
                    "$tag « ${label.orEmpty()} » : cible ${(bounds.width / density).toInt()}×${(bounds.height / density).toInt()} dp"
                label.isNullOrBlank() -> "$tag : aucun libellé accessible"
                else -> null
            }
        }
        assertTrue("$screen :\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun ecrans_de_personnalisation_et_reglages() {
        listOf(Screen.DASHBOARD, Screen.THEMES, Screen.GALLERY, Screen.ICONS, Screen.APPEARANCE, Screen.HOME_SETTINGS, Screen.ABOUT, Screen.CATALOG)
            .forEach { screen ->
                settings(screen).use { check(screen.name) }
            }
    }

    @Test
    fun bienvenue_et_choix_du_role() {
        runBlocking { c.settings.setOnboardingDone(false) }
        settings(Screen.DASHBOARD).use {
            check("Bienvenue")
            rule.onNodeWithTag("welcome_start").performClick()
            check("Choix du rôle")
        }
    }

    @Test
    fun accueil_et_tiroir() {
        ActivityScenario.launch(HomeActivity::class.java).use {
            check("Accueil")
            rule.onNodeWithTag("dock_apps_button").performClick()
            check("Tiroir")
        }
    }

    /** Police à 200 % : captures pour revue visuelle (troncatures, chevauchements). */
    @Test
    fun captures_police_200_pourcent() {
        shell("settings put system font_scale 2.0")
        Thread.sleep(1500)
        runBlocking { c.settings.setOnboardingDone(false) }
        settings(Screen.DASHBOARD).use {
            rule.waitForIdle()
            screenshot("40_police200_bienvenue")
        }
        runBlocking { c.settings.setOnboardingDone(true) }
        settings(Screen.THEMES).use {
            rule.waitForIdle()
            screenshot("41_police200_themes")
        }
        ActivityScenario.launch(HomeActivity::class.java).use {
            rule.waitForIdle()
            screenshot("42_police200_accueil")
            rule.onNodeWithTag("dock_apps_button").performClick()
            rule.waitForIdle()
            screenshot("43_police200_tiroir")
        }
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
