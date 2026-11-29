package org.fasolauncher.app

import android.content.Intent
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Audit d'accessibilité automatisé sur l'arbre sémantique Compose de chaque écran (fenêtres
 * contextuelles comprises) : tout élément cliquable doit offrir une cible tactile d'au moins
 * 48 × 48 dp et un libellé lisible par TalkBack. Les captures à 200 % de police sont dans
 * [PoliceAgrandieTest].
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
        device.dismissAnrDialogs()
        runBlocking {
            c.settings.setOnboardingDone(true)
            c.resetHome()
        }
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
            // touchBoundsInRoot est rognée à la partie visible (0 × 0 sous la ligne de flottaison) :
            // on retient la plus grande des deux mesures, taille réelle du nœud ou zone tactile étendue.
            val touch = node.touchBoundsInRoot
            val width = maxOf(node.size.width.toFloat(), touch.width)
            val height = maxOf(node.size.height.toFloat(), touch.height)
            val label = c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
                ?: c.getOrNull(SemanticsProperties.Text)?.joinToString()
                ?: c.getOrNull(SemanticsActions.OnClick)?.label
            val tag = c.getOrNull(SemanticsProperties.TestTag) ?: "?"
            when {
                width < min || height < min ->
                    "$tag « ${label.orEmpty()} » : cible ${(width / density).toInt()}×${(height / density).toInt()} dp"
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

    private fun shell(cmd: String): String {
        val pfd: ParcelFileDescriptor = instrumentation.uiAutomation.executeShellCommand(cmd)
        return FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }.also { pfd.close() }
    }
}
