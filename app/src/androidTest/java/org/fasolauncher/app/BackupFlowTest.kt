package org.fasolauncher.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.File
import java.io.FileInputStream
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.core.data.HomeItemEntity
import org.fasolauncher.app.core.data.HomeLayout
import org.fasolauncher.app.feature.home.HomeActivity
import org.fasolauncher.app.feature.settings.SettingsActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Sauvegarde locale (lot V2) : fichier réel, applications réellement installées, réglages. */
@RunWith(AndroidJUnit4::class)
class BackupFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val c get() = context.container
    private val pkg = context.packageName
    private val timeout = 15_000L
    private val file = File(context.cacheDir, "sauvegarde-test.json")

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

    @After
    fun tearDown() {
        file.delete()
        runBlocking { c.resetHome() }
    }

    private fun describe(l: HomeLayout) = l.pages.map { p ->
        p.items.map { e -> listOf(e.type, e.component, e.widgetKind, e.cellX, e.cellY, e.spanX, e.spanY) }.sortedBy { it.toString() }
    } to l.dock.map { it.component to it.cellX }

    @Test
    fun sauvegarde_dans_un_fichier_puis_restauration_apres_reinitialisation() = runBlocking {
        // État personnalisé : grille 5 × 6, grandes icônes, un dossier.
        c.settings.setGrid(5, 6)
        c.settings.setIconSize(56)
        val apps = c.layout.snapshot().pages.first().items.filter { it.type == HomeItemEntity.TYPE_APP }
        assertTrue("Au moins deux applications sur l'accueil initial", apps.size >= 2)
        c.layout.dropOnItem(apps[0].id, apps[1].id, c.gridSpec(), "Sauvegardé")
        val before = c.layout.snapshot()
        val folderBefore = before.folders.values.single().map { it.component }

        val export = c.backup.export(Uri.fromFile(file))
        assertTrue("Fichier écrit", file.length() > 0)
        assertEquals(0, export.skippedAndroidWidgets)
        assertTrue(file.readText().contains("\"format\": \"faso-launcher-sauvegarde\""))

        c.resetHome() // retour à 4 × 5, sans dossier
        assertEquals(4, c.settings.current().gridColumns)

        val report = c.backup.import(Uri.fromFile(file))
        assertEquals("Toutes les applications sont présentes sur cet appareil", 0, report.missingApps)
        assertEquals(0, report.rejected)
        val after = c.layout.snapshot()
        assertEquals(describe(before), describe(after))
        assertEquals(folderBefore, after.folders.values.single().map { it.component })
        val s = c.settings.current()
        assertEquals(5, s.gridColumns)
        assertEquals(6, s.gridRows)
        assertEquals(56, s.iconSizeDp)
    }

    @Test
    fun boutons_des_reglages_ouvrent_le_selecteur_de_documents_du_systeme() {
        // Réglages > Sauvegarde et restauration (rubrique de la maquette 12).
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_SCREEN, "BACKUP")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
        assertTrue(device.wait(Until.hasObject(By.res("backup_hub")), timeout))
        val export = device.wait(Until.findObject(By.res("row_backup_export")), timeout)
        assertTrue(export != null)
        screenshot("50_reglages_sauvegarde")
        export.click()
        // Sélecteur de documents du système (DocumentsUI), au premier plan devant Faso Launcher.
        assertTrue(
            "Sélecteur de documents ouvert",
            device.wait(Until.hasObject(By.pkg(java.util.regex.Pattern.compile(".*documentsui.*"))), timeout),
        )
        screenshot("51_selecteur_sauvegarde")
        // Le sélecteur peut afficher le clavier (nom du fichier) : un premier Retour ne ferme que lui.
        repeat(3) {
            if (!device.hasObject(By.res("backup_hub"))) {
                device.pressBack()
                device.wait(Until.hasObject(By.res("backup_hub")), 3_000)
            }
        }
        assertTrue("Retour aux réglages après fermeture du sélecteur", device.hasObject(By.res("backup_hub")))
        // Retour : l'écran Réglages réorganisé s'affiche.
        device.pressBack()
        assertTrue(device.wait(Until.hasObject(By.res("settings_list")), timeout))
        screenshot("52_reglages_maquette")
    }

    private fun shell(cmd: String): String {
        val pfd: ParcelFileDescriptor = instrumentation.uiAutomation.executeShellCommand(cmd)
        return FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }.also { pfd.close() }
    }

    private fun screenshot(name: String) {
        device.waitForIdle()
        Thread.sleep(600)
        shell("mkdir -p /data/local/tmp/faso-screens")
        shell("screencap -p /data/local/tmp/faso-screens/api${Build.VERSION.SDK_INT}_$name.png")
    }
}
