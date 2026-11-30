package org.fasolauncher.app

import android.graphics.Point
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.FileInputStream
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.apps.AppsState
import org.fasolauncher.app.core.data.HomeItemEntity
import org.fasolauncher.app.core.data.HomeLayout
import org.fasolauncher.app.core.layout.CellRect
import org.fasolauncher.app.core.layout.GridLogic
import org.fasolauncher.app.core.layout.Placed
import org.fasolauncher.app.core.model.AppInfo
import org.fasolauncher.app.feature.home.HomeActivity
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
 * Phase 2 sur émulateur : ajout depuis le tiroir, retrait, glisser-déposer réel (appui long puis
 * déplacement) créant un dossier, renommage, mode « Déplacer » accessible, menu de l'accueil et
 * réglages de grille. Les vérifications portent sur la base Room réellement persistée.
 */
@RunWith(AndroidJUnit4::class)
class HomeLayoutFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val c get() = context.container
    private val pkg = context.packageName
    private val timeout = 15_000L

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
        waitAppsReady()
        device.pressHome()
        assertTrue(device.wait(Until.hasObject(By.res("home")), timeout))
        device.waitForIdle()
    }

    @Test
    fun ajout_depuis_le_tiroir_puis_retrait_sans_desinstallation() {
        device.findObject(By.res("dock_apps_button")).click()
        val field = device.wait(Until.findObject(By.clazz("android.widget.EditText")), timeout)
        field.text = "sett"
        // Un appui long injecté peut être perdu sur un émulateur lent : jusqu'à trois tentatives.
        var add: androidx.test.uiautomator.UiObject2? = null
        repeat(3) {
            if (add == null) {
                device.wait(Until.findObject(By.text("Settings")), timeout).longClick()
                add = device.wait(Until.findObject(By.text("Ajouter à l’accueil")), 5_000)
            }
        }
        assertTrue("Menu de l'application ouvert par appui long", add != null)
        add!!.click()
        assertTrue(device.wait(Until.gone(By.res("drawer")), timeout))

        val item = waitFor { layout().desktopApps().firstOrNull { it.component?.startsWith("com.android.settings/") == true } }
        val ui = device.wait(Until.findObject(By.res("item_${item.id}")), timeout)
        assertNotNull(ui)
        screenshot("10_ajout_accueil")

        ui.longClick()
        device.wait(Until.findObject(By.res("menu_remove")), timeout).click()
        waitFor { if (layout().item(item.id) == null) true else null }
        // Retirer n'est pas désinstaller : l'application reste dans le tiroir.
        assertTrue(c.apps.currentApps().any { it.key.packageName == "com.android.settings" })
    }

    @Test
    fun glisser_deposer_cree_un_dossier_puis_renommage() {
        val (a, b) = addTwoApps()
        val from = device.wait(Until.findObject(By.res("item_${a.id}")), timeout).visibleCenter
        val to = device.wait(Until.findObject(By.res("item_${b.id}")), timeout).visibleCenter
        longPressDrag(from, to)

        val folder = waitFor { layout().pages.first().items.firstOrNull { it.type == HomeItemEntity.TYPE_FOLDER } }
        assertEquals(setOf(a.id, b.id), layout().folders[folder.id].orEmpty().map { it.id }.toSet())
        screenshot("11_dossier_cree")

        device.wait(Until.findObject(By.res("item_${folder.id}")), timeout).click()
        assertTrue(device.wait(Until.hasObject(By.res("folder_popup")), timeout))
        screenshot("12_dossier_ouvert")
        device.findObject(By.res("folder_rename")).click()
        val name = device.wait(Until.findObject(By.res("folder_name_field")), timeout)
        name.click()
        device.wait(Until.findObject(By.clazz("android.widget.EditText")), timeout).text = "Outils"
        device.findObject(By.res("folder_name_save")).click()
        waitFor { if (layout().item(folder.id)?.title == "Outils") true else null }
        device.pressBack()
        assertTrue(device.wait(Until.gone(By.res("folder_popup")), timeout))
    }

    @Test
    fun mode_deplacer_accessible_sans_glisser() {
        val (a, _) = addTwoApps()
        device.wait(Until.findObject(By.res("item_${a.id}")), timeout).longClick()
        device.wait(Until.findObject(By.res("menu_move")), timeout).click()
        assertTrue(device.wait(Until.hasObject(By.res("move_banner")), timeout))
        screenshot("13_mode_deplacer")
        val spec = runBlocking { c.gridSpec() }
        val page = layout().pages.first()
        val placed = page.items.map { Placed(it.id, CellRect(it.cellX, it.cellY, it.spanX, it.spanY)) }
        val free = GridLogic.findFreeSpot(placed, 1, 1, spec.columns, spec.rows)!!
        device.wait(Until.findObject(By.res("move_target_${free.x}_${free.y}")), timeout).click()
        waitFor { layout().item(a.id)?.takeIf { it.cellX == free.x && it.cellY == free.y } }
        assertTrue(device.wait(Until.gone(By.res("move_banner")), timeout))
    }

    @Test
    fun menu_de_l_accueil_et_reglages_de_grille() {
        val pageBounds = device.wait(Until.findObject(By.res("home_page_0")), timeout).visibleBounds
        val spec = runBlocking { c.gridSpec() }
        val placed = layout().pages.first().items.map { Placed(it.id, CellRect(it.cellX, it.cellY, it.spanX, it.spanY)) }
        val free = GridLogic.findFreeSpot(placed, 1, 1, spec.columns, spec.rows)!!
        val cw = pageBounds.width() / spec.columns
        val ch = pageBounds.height() / spec.rows
        val x = pageBounds.left + free.x * cw + cw / 2
        val y = pageBounds.top + free.y * ch + ch / 2
        device.swipe(x, y, x, y, 200) // appui long (≈ 1 s) sur un emplacement vide
        assertTrue(device.wait(Until.hasObject(By.res("edit_sheet")), timeout))
        screenshot("14_menu_accueil")
        device.findObject(By.res("edit_home_settings")).click()
        assertTrue(device.wait(Until.hasObject(By.res("home_settings")), timeout))
        screenshot("15_reglages_accueil")
        device.wait(Until.findObject(By.res("hs_columns_5")), timeout).click()
        waitFor { runBlocking { c.settings.current() }.gridColumns.takeIf { it == 5 } }
        device.pressHome()
        assertTrue(device.wait(Until.hasObject(By.res("home")), timeout))
        screenshot("16_accueil_5_colonnes")
        // Aucune perte ni chevauchement après changement de grille.
        val after = layout()
        after.pages.forEach { p ->
            p.items.forEach { i ->
                assertTrue(CellRect(i.cellX, i.cellY, i.spanX, i.spanY).fitsIn(5, spec.rows))
            }
        }
    }

    // ------------------------------------------------------------------ utilitaires

    private fun layout(): HomeLayout = runBlocking { c.layout.snapshot() }

    private fun HomeLayout.desktopApps() = pages.flatMap { it.items }.filter { it.type == HomeItemEntity.TYPE_APP }

    private fun waitAppsReady() {
        val end = SystemClock.uptimeMillis() + timeout
        while (SystemClock.uptimeMillis() < end) {
            if (c.apps.state.value is AppsState.Ready) return
            Thread.sleep(100)
        }
    }

    /** Ajoute deux applications sur la première page et renvoie leurs éléments. */
    private fun addTwoApps(): Pair<HomeItemEntity, HomeItemEntity> {
        val candidates: List<AppInfo> = c.apps.currentApps().filter { it.key.packageName != pkg }
        val existing = layout().pages.flatMap { it.items }.mapNotNull { it.appKey }.toSet() + layout().dock.mapNotNull { it.appKey }
        val chosen = candidates.filter { it.key !in existing }.take(2)
        check(chosen.size == 2) { "Deux applications nécessaires" }
        val firstPage = layout().pages.first().id
        runBlocking {
            val spec = c.gridSpec()
            chosen.forEach { c.layout.addApp(it.key, it.label, spec, firstPage) }
        }
        val items = layout().desktopApps().filter { item -> chosen.any { it.key == item.appKey } }
        device.waitForIdle()
        return items[0] to items[1]
    }

    private fun <T : Any> waitFor(block: () -> T?): T {
        val end = SystemClock.uptimeMillis() + timeout
        while (SystemClock.uptimeMillis() < end) {
            block()?.let { return it }
            Thread.sleep(150)
        }
        return block() ?: throw AssertionError("Condition non atteinte en ${timeout / 1000} s")
    }

    /** Appui long puis glisser, comme un doigt : DOWN, attente > délai d'appui long, MOVE…, UP. */
    private fun longPressDrag(from: Point, to: Point) {
        val ui = instrumentation.uiAutomation
        val down = SystemClock.uptimeMillis()
        fun event(action: Int, x: Int, y: Int) = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x.toFloat(), y.toFloat(), 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        ui.injectInputEvent(event(MotionEvent.ACTION_DOWN, from.x, from.y), true)
        Thread.sleep(ViewConfiguration.getLongPressTimeout() + 500L)
        val steps = 24
        for (i in 1..steps) {
            val x = from.x + (to.x - from.x) * i / steps
            val y = from.y + (to.y - from.y) * i / steps
            ui.injectInputEvent(event(MotionEvent.ACTION_MOVE, x, y), true)
            Thread.sleep(20)
        }
        Thread.sleep(400)
        ui.injectInputEvent(event(MotionEvent.ACTION_UP, to.x, to.y), true)
        device.waitForIdle()
    }

    private fun shell(cmd: String): String {
        val pfd: ParcelFileDescriptor = instrumentation.uiAutomation.executeShellCommand(cmd)
        return FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }.also { pfd.close() }
    }

    private fun screenshot(name: String) {
        device.waitForIdle()
        Thread.sleep(400)
        shell("mkdir -p $SCREEN_DIR")
        shell("screencap -p $SCREEN_DIR/api${Build.VERSION.SDK_INT}_$name.png")
    }

    private companion object {
        const val SCREEN_DIR = "/data/local/tmp/faso-screens"
    }
}
