package org.fasolauncher.app

import android.content.Intent
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import java.io.FileInputStream
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.weather.HttpsGet
import org.fasolauncher.app.core.weather.OpenMeteo
import org.fasolauncher.app.core.weather.WeatherException
import org.fasolauncher.app.feature.home.HomeActivity
import org.fasolauncher.app.feature.settings.Screen
import org.fasolauncher.app.feature.settings.SettingsActivity
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Météo facultative (lot V2) : désactivée par défaut ; activation, recherche et prévisions réelles
 * auprès d'Open-Meteo ; widget sur l'accueil ; effacement. Si le réseau ou le service est
 * indisponible sur l'émulateur, le test est ignoré (jamais déclaré réussi sans réponse réelle).
 */
@RunWith(AndroidJUnit4::class)
class WeatherFlowTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val c get() = context.container
    private val pkg = context.packageName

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
            c.weather.clear()
        }
    }

    @After
    fun tearDown() = runBlocking { c.weather.clear() }

    private fun serviceReachable(): Boolean {
        var reachable = false
        val t = Thread {
            reachable = try {
                OpenMeteo.parseCities(HttpsGet("FasoLauncher-test").get(OpenMeteo.searchUrl("Ouagadougou"))).isNotEmpty()
            } catch (e: WeatherException) {
                // Une réponse illisible est un défaut de l'intégration, pas du réseau : échec.
                assertFalse("Réponse Open-Meteo illisible", e.reason == WeatherException.Reason.INVALID_RESPONSE)
                false
            }
        }
        t.start()
        t.join(25_000)
        return reachable
    }

    @Test
    fun meteo_desactivee_par_defaut_puis_ville_reelle_et_widget_sur_l_accueil() {
        assertFalse("Désactivée par défaut", runBlocking { c.weather.current().enabled })
        assumeTrue("Réseau ou service Open-Meteo indisponible sur cet émulateur : test ignoré", serviceReachable())

        ActivityScenario.launch<SettingsActivity>(
            Intent(context, SettingsActivity::class.java).putExtra(SettingsActivity.EXTRA_SCREEN, Screen.WEATHER.name),
        ).use { scenario ->
            fun closeSoftKeyboard() {
                scenario.onActivity { a ->
                    androidx.core.view.WindowCompat.getInsetsController(a.window, a.window.decorView)
                        .hide(androidx.core.view.WindowInsetsCompat.Type.ime())
                }
                rule.waitForIdle()
            }
            rule.onNodeWithTag("weather_enable").performClick()
            rule.waitUntil(5_000) { runBlocking { c.weather.current().enabled } }
            rule.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag("weather_search"))).performTextInput("Ouagadougou")
            closeSoftKeyboard()
            rule.onNodeWithTag("weather_search_button").performScrollTo().performClick()
            rule.waitUntil(30_000) { rule.onAllNodes(hasTestTag("weather_result_0")).fetchSemanticsNodes().isNotEmpty() }
            closeSoftKeyboard()
            screenshot("60_meteo_recherche")
            rule.onNodeWithTag("weather_result_0").performScrollTo().performClick()
            rule.waitUntil(5_000) { runBlocking { c.weather.current().city != null } }
            // Prévisions ou erreur explicite ; une nouvelle tentative si l'erreur est passagère.
            repeat(2) {
                rule.waitUntil(30_000) { runBlocking { c.weather.current().let { it.snapshot != null || (!it.refreshing && it.lastError != null) } } }
                if (runBlocking { c.weather.current().snapshot } == null) runBlocking { c.weather.refresh(force = true) }
            }
            screenshot("61_meteo_ville_choisie")
            val st = runBlocking { c.weather.current() }
            if (st.snapshot == null) {
                // Indisponibilité du service gratuit (souvent HTTP 429 ou 5xx pour les adresses de CI
                // partagées) : test ignoré avec le code reçu. Une réponse illisible reste un échec.
                assertFalse("Réponse de prévision illisible", st.lastError == WeatherException.Reason.INVALID_RESPONSE)
                assumeTrue("Prévisions Open-Meteo indisponibles : ${forecastDiagnostic(st.city!!)}", false)
            }
            rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("weather_current")).fetchSemanticsNodes().isNotEmpty() }
        }
        val snapshot = runBlocking { c.weather.current().snapshot!! }
        assertTrue("Température plausible : ${snapshot.temperatureC}", snapshot.temperatureC in -40.0..60.0)
        assertTrue(snapshot.city.name.contains("Ouaga", ignoreCase = true))

        runBlocking { c.layout.addWidget("weather", c.gridSpec().columns, 2, c.gridSpec(), null) }
        ActivityScenario.launch(HomeActivity::class.java).use {
            val widget = hasContentDescription("Météo à ${snapshot.city.name}", substring = true)
            rule.waitUntil(15_000) { rule.onAllNodes(widget).fetchSemanticsNodes().isNotEmpty() }
            // Le widget peut avoir été placé sur une autre page : faire défiler jusqu'à lui.
            repeat(4) {
                val shown = runCatching { rule.onNode(widget).assertIsDisplayed() }.isSuccess
                if (!shown) {
                    device.swipe(device.displayWidth * 9 / 10, device.displayHeight / 2, device.displayWidth / 10, device.displayHeight / 2, 20)
                    rule.waitForIdle()
                }
            }
            rule.onNode(widget).assertIsDisplayed()
            screenshot("62_meteo_widget_accueil")
        }

        runBlocking { c.weather.clear() }
        val cleared = runBlocking { c.weather.current() }
        assertTrue(!cleared.enabled && cleared.city == null && cleared.snapshot == null)
    }

    private fun forecastDiagnostic(city: org.fasolauncher.app.core.weather.WeatherCity): String {
        var result = "?"
        val t = Thread {
            result = try {
                HttpsGet("FasoLauncher-test").get(OpenMeteo.forecastUrl(city))
                "réponse 200 à la nouvelle tentative"
            } catch (e: WeatherException) {
                e.message.orEmpty()
            }
        }
        t.start()
        t.join(25_000)
        return result
    }

    private fun shell(cmd: String): String {
        val pfd: ParcelFileDescriptor = instrumentation.uiAutomation.executeShellCommand(cmd)
        return FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }.also { pfd.close() }
    }

    private fun screenshot(name: String) {
        rule.waitForIdle()
        device.waitForIdle()
        Thread.sleep(800)
        shell("mkdir -p /data/local/tmp/faso-screens")
        shell("screencap -p /data/local/tmp/faso-screens/api${Build.VERSION.SDK_INT}_$name.png")
    }
}
