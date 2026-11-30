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
import java.util.regex.Pattern
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.data.HomeItemEntity
import org.fasolauncher.app.feature.home.HomeActivity
import org.fasolauncher.app.feature.settings.Screen
import org.fasolauncher.app.feature.settings.SettingsActivity
import org.fasolauncher.app.feature.widgets.providerTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith

/**
 * Phase 4 sur émulateur : widgets internes (ajout, redimensionnement) et widget Android réel
 * (liaison autorisée, affichage, retrait sans fuite d'identifiant), catalogue facultatif.
 */
@RunWith(AndroidJUnit4::class)
class WidgetFlowTest {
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
        device.pressHome()
        assertTrue(device.wait(Until.hasObject(By.res("home")), timeout))
    }

    @Test
    fun widget_batterie_ajoute_puis_redimensionne() {
        openPicker()
        screenshot("30_selecteur_widgets")
        device.wait(Until.findObject(By.res("pick_battery")), timeout).click()
        val item = waitFor { layout().firstOrNull { it.widgetKind == "battery" } }
        assertTrue(device.wait(Until.hasObject(By.res("item_${item.id}")), timeout))
        screenshot("31_widget_batterie")
        device.findObject(By.res("item_${item.id}")).longClick()
        device.wait(Until.findObject(By.res("menu_resize")), timeout).click()
        device.wait(Until.findObject(By.res("resize_h_minus")), timeout).click()
        device.findObject(By.res("resize_ok")).click()
        waitFor { layout().firstOrNull { it.id == item.id && it.spanY == 1 } }
    }

    @Test
    fun widget_citation_ajoute_affiche_une_citation_validee_et_sa_source() {
        openPicker()
        var pick = device.wait(Until.findObject(By.res("pick_quote")), 3_000)
        if (pick == null) {
            device.findObject(By.scrollable(true))?.scrollUntil(androidx.test.uiautomator.Direction.DOWN, Until.findObject(By.res("pick_quote")))
            pick = device.wait(Until.findObject(By.res("pick_quote")), timeout)
        }
        pick.click()
        val item = waitFor { layout().firstOrNull { it.widgetKind == "quote" } }
        assertTrue(device.wait(Until.hasObject(By.res("item_${item.id}")), timeout))
        // Citation du jour (déterministe) du catalogue validé, affichée avec son auteur.
        val expected = runBlocking { c.catalog.load().let { c.catalog.quoteOfDay(it, java.time.LocalDate.now().toEpochDay()) } }
        assertTrue("Catalogue non vide", expected != null)
        assertTrue(device.wait(Until.hasObject(By.textContains(expected!!.creator)), timeout))
        screenshot("34_widget_citation")
    }

    @Test
    fun widget_android_reel_lie_affiche_puis_retire_sans_fuite() {
        // Autorisation de liaison accordée par le shell (équivaut à l'accord de l'utilisateur).
        shell("appwidget grantbind --package $pkg --user 0")
        val spec = runBlocking { c.gridSpec() }
        val candidate = c.widgets.providers(90f, 110f, spec.columns, spec.rows)
            .firstOrNull { !c.widgets.needsConfiguration(it.info) && it.spanX <= spec.columns }
        if (candidate == null) return // aucun fournisseur sans configuration sur cette image système
        openPicker()
        val tag = providerTag(candidate.info)
        val target = device.wait(Until.findObject(By.res(tag)), 3_000) ?: run {
            device.findObject(By.scrollable(true)).scrollUntil(Direction.DOWN, Until.findObject(By.res(tag)))
        }
        target.click()
        val item = waitFor { layout().firstOrNull { it.type == HomeItemEntity.TYPE_APPWIDGET } }
        val widgetId = item.widgetId!!
        assertTrue(c.widgets.host.appWidgetIds.contains(widgetId))
        // Les vues réelles du fournisseur (RemoteViews) sont affichées par l'accueil, seul hôte de ce
        // widget : leurs nœuds d'accessibilité portent le paquet et les identifiants du fournisseur.
        val providerViews = Pattern.compile("^" + Pattern.quote(candidate.info.provider.packageName) + ":id/.+")
        assertTrue(
            "Vues du widget ${candidate.info.provider.flattenToShortString()} affichées dans l'accueil",
            device.wait(Until.hasObject(By.res(providerViews)), timeout),
        )
        screenshot("32_widget_android")

        runBlocking { c.removeHomeItem(item.id) }
        waitFor { if (layout().none { it.id == item.id }) true else null }
        assertFalse("Identifiant libéré", c.widgets.host.appWidgetIds.contains(widgetId))
    }

    @Test
    fun catalogue_facultatif_affiche_uniquement_le_contenu_valide() {
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_SCREEN, Screen.CATALOG.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
        assertTrue(device.wait(Until.hasObject(By.res("catalog")), timeout))
        // Citations validées par le propriétaire, en tête ; le brouillon de démonstration est exclu.
        val first = "it-2023-07-28-hommage"
        assertTrue(device.wait(Until.hasObject(By.res("quote_$first")), timeout))
        assertTrue(runBlocking { c.catalog.load() }.none { it.id == "demo-brouillon" })
        screenshot("33_catalogue")
        device.findObject(By.res("quote_fav_$first")).click()
        waitFor { runBlocking { c.catalog.favoriteIds.first() }.takeIf { first in it } }
    }

    private fun openPicker() {
        context.startActivity(
            Intent(context, HomeActivity::class.java)
                .putExtra(HomeActivity.EXTRA_OPEN_WIDGETS, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        assertTrue(device.wait(Until.hasObject(By.res("widget_picker")), timeout))
    }

    private fun layout(): List<HomeItemEntity> = runBlocking { c.layout.snapshot() }.pages.flatMap { it.items }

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
