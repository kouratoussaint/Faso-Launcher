package org.fasolauncher.app

import android.content.Intent
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import java.io.FileInputStream
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.icons.IconPacks
import org.fasolauncher.app.core.packs.PackRepository
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.feature.home.HomeActivity
import org.fasolauncher.app.feature.settings.Screen
import org.fasolauncher.app.feature.settings.SettingsActivity
import org.fasolauncher.app.core.wallpaper.WallpaperCatalog
import org.fasolauncher.app.core.wallpaper.WallpaperTarget
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Packs téléchargeables (lot V2) : liste réelle depuis le dépôt GitHub (au commit testé, transmis par
 * la CI ; « main » sinon), installation vérifiée, application, accueil, suppression. Ignoré si le
 * réseau est indisponible ; un fichier refusé (format ou empreinte) fait échouer le test.
 */
@RunWith(AndroidJUnit4::class)
class PacksFlowTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val c get() = context.container
    private val pkg = context.packageName
    private val ref = InstrumentationRegistry.getArguments().getString("packsRef")?.takeIf { it.matches(Regex("^[0-9a-f]{7,40}$")) } ?: "main"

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
            IconPacks.installed().forEach { c.packs.remove(it.id) }
            WallpaperCatalog.downloaded.values.mapNotNull { it.packId }.toSet().forEach { c.packs.remove(it) }
        }
        c.packs.baseUrl = "https://raw.githubusercontent.com/kouratoussaint/Faso-Launcher/$ref/packs/"
    }

    @After
    fun tearDown() {
        runBlocking {
            c.settings.setIconPack(LauncherSettings.DEFAULT_ICON_PACK)
            IconPacks.installed().forEach { c.packs.remove(it.id) }
            WallpaperCatalog.downloaded.values.mapNotNull { it.packId }.toSet().forEach { c.packs.remove(it) }
        }
        c.packs.baseUrl = PackRepository.OFFICIAL_BASE_URL
    }

    private fun textOf(tag: String): String = rule.onNodeWithTag(tag).fetchSemanticsNode().config
        .getOrNull(SemanticsProperties.Text)?.joinToString().orEmpty()

    @Test
    fun liste_reelle_installation_verifiee_application_et_suppression() {
        ActivityScenario.launch<SettingsActivity>(
            Intent(context, SettingsActivity::class.java).putExtra(SettingsActivity.EXTRA_SCREEN, Screen.PACKS.name),
        ).use {
            rule.onNodeWithTag("packs_load").performClick()
            rule.waitUntil(30_000) {
                rule.onAllNodes(hasTestTag("pack_entry_dl_sahel")).fetchSemanticsNodes().isNotEmpty() ||
                    rule.onAllNodes(hasTestTag("packs_error")).fetchSemanticsNodes().isNotEmpty()
            }
            if (rule.onAllNodes(hasTestTag("packs_error")).fetchSemanticsNodes().isNotEmpty()) {
                val message = textOf("packs_error")
                val external = message == context.getString(R.string.packs_error_network) || message == context.getString(R.string.packs_error_service)
                assertTrue("Index refusé : $message", external)
                assumeTrue("Dépôt GitHub injoignable depuis cet émulateur ($message) : test ignoré", false)
            }
            screenshot("70_packs_liste")
            rule.onNodeWithTag("pack_install_dl_sahel").performScrollTo().performClick()
            rule.waitUntil(30_000) {
                rule.onAllNodes(hasTestTag("pack_apply_dl_sahel")).fetchSemanticsNodes().isNotEmpty() ||
                    rule.onAllNodes(hasTestTag("packs_error")).fetchSemanticsNodes().isNotEmpty()
            }
            assertTrue(
                "Installation refusée : ${runCatching { textOf("packs_error") }.getOrDefault("")}",
                rule.onAllNodes(hasTestTag("packs_error")).fetchSemanticsNodes().isEmpty(),
            )
            assertEquals("Sahel", IconPacks.byId("dl_sahel")?.name)
            rule.onNodeWithTag("pack_apply_dl_sahel").performScrollTo().performClick()
            rule.waitUntil(5_000) { runBlocking { c.settings.current().iconPackId } == "dl_sahel" }
            rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("pack_in_use_dl_sahel")).fetchSemanticsNodes().isNotEmpty() }
            screenshot("71_packs_installe")
        }
        ActivityScenario.launch(HomeActivity::class.java).use {
            rule.waitUntil(10_000) { rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.TestTag)).fetchSemanticsNodes().isNotEmpty() }
            screenshot("72_accueil_pack_sahel")
        }
        // Suppression depuis l'écran Icônes : retour au pack par défaut.
        ActivityScenario.launch<SettingsActivity>(
            Intent(context, SettingsActivity::class.java).putExtra(SettingsActivity.EXTRA_SCREEN, Screen.ICONS.name),
        ).use {
            rule.onNodeWithTag("remove_dl_sahel").performScrollTo().performClick()
            rule.waitUntil(5_000) { IconPacks.byId("dl_sahel") == null }
            rule.waitUntil(5_000) { runBlocking { c.settings.current().iconPackId } == LauncherSettings.DEFAULT_ICON_PACK }
        }
        assertFalse(java.io.File(context.filesDir, "packs/dl_sahel.json").exists())
    }

    @Test
    fun pack_de_fonds_reel_installe_affiche_dans_la_galerie_et_applique() {
        ActivityScenario.launch<SettingsActivity>(
            Intent(context, SettingsActivity::class.java).putExtra(SettingsActivity.EXTRA_SCREEN, Screen.PACKS.name),
        ).use {
            rule.onNodeWithTag("packs_load").performClick()
            rule.waitUntil(30_000) {
                rule.onAllNodes(hasTestTag("pack_entry_dl_harmattan")).fetchSemanticsNodes().isNotEmpty() ||
                    rule.onAllNodes(hasTestTag("packs_error")).fetchSemanticsNodes().isNotEmpty()
            }
            if (rule.onAllNodes(hasTestTag("packs_error")).fetchSemanticsNodes().isNotEmpty()) {
                val message = textOf("packs_error")
                val external = message == context.getString(R.string.packs_error_network) || message == context.getString(R.string.packs_error_service)
                assertTrue("Index refusé : $message", external)
                assumeTrue("Dépôt GitHub injoignable depuis cet émulateur ($message) : test ignoré", false)
            }
            rule.onNodeWithTag("pack_install_dl_harmattan").performScrollTo().performClick()
            rule.waitUntil(30_000) {
                rule.onAllNodes(hasTestTag("pack_gallery_dl_harmattan")).fetchSemanticsNodes().isNotEmpty() ||
                    rule.onAllNodes(hasTestTag("packs_error")).fetchSemanticsNodes().isNotEmpty()
            }
            assertTrue(
                "Installation refusée : ${runCatching { textOf("packs_error") }.getOrDefault("")}",
                rule.onAllNodes(hasTestTag("packs_error")).fetchSemanticsNodes().isEmpty(),
            )
            assertEquals(5, WallpaperCatalog.downloaded.values.count { it.packId == "dl_harmattan" })
            rule.onNodeWithTag("pack_entry_dl_harmattan").performScrollTo()
            screenshot("73_pack_fonds_installe")
            // « Voir dans la galerie » : filtre « Téléchargés » proposé, fonds du pack affichés.
            rule.onNodeWithTag("pack_gallery_dl_harmattan").performScrollTo().performClick()
            rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("gallery_filter_TELECHARGES")).fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithTag("gallery_filter_TELECHARGES").performScrollTo().performClick()
            rule.waitForIdle()
            screenshot("74_galerie_telecharges")
        }
        // Application réelle d'un fond du pack (rendu à la taille de l'écran).
        val spec = WallpaperCatalog.byId("dl_harmattan__dunes")
        assertTrue("Fond du pack enregistré", spec != null)
        runBlocking { c.wallpapers.applyBuiltin(spec!!, WallpaperTarget.HOME) }
        runBlocking { c.packs.remove("dl_harmattan") }
        assertEquals(null, WallpaperCatalog.byId("dl_harmattan__dunes"))
        assertFalse(java.io.File(context.filesDir, "packs/dl_harmattan.json").exists())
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
