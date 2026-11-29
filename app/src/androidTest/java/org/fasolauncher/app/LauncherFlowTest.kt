package org.fasolauncher.app

import android.content.Intent
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.FileInputStream
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.feature.home.HomeActivity
import org.fasolauncher.app.feature.settings.SettingsActivity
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
 * Parcours réels sur émulateur/appareil : Faso Launcher défini comme écran d'accueil, ouverture du
 * tiroir, recherche, lancement d'une vraie application, retour Accueil, onboarding et refus du rôle.
 * Des captures d'écran sont enregistrées dans le stockage externe de l'application (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class LauncherFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val pkg = context.packageName
    private val timeout = 15_000L

    /** En cas d'échec : capture d'écran et arborescence de l'interface, pour diagnostic en CI. */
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
        setDefaultHome(true)
        runBlocking { context.container.settings.setOnboardingDone(true) }
        device.pressHome()
        assertTrue("L'accueil Faso doit s'afficher", device.wait(Until.hasObject(By.res("home")), timeout))
    }

    @Test
    fun accueil_tiroir_recherche_lancement_et_retour() {
        assertEquals(pkg, device.currentPackageName)
        assertNotNull(device.findObject(By.res("dock")))
        screenshot("01_accueil")

        device.findObject(By.res("dock_apps_button")).click()
        assertTrue(device.wait(Until.hasObject(By.res("drawer_grid")), timeout))
        screenshot("02_tiroir")

        val field = device.wait(Until.findObject(By.clazz("android.widget.EditText")), timeout)
        field.text = "sett"
        val result = device.wait(Until.findObject(By.text("Settings")), timeout)
        screenshot("03_recherche")
        result.click()
        assertTrue("L'application Paramètres doit s'ouvrir", device.wait(Until.hasObject(By.pkg("com.android.settings").depth(0)), timeout))

        device.pressHome()
        assertTrue(device.wait(Until.hasObject(By.res("home")), timeout))
        assertEquals(pkg, device.currentPackageName)
        assertTrue("Le tiroir doit être fermé au retour Accueil", device.wait(Until.gone(By.res("drawer")), timeout))
    }

    @Test
    fun recherche_sans_resultat() {
        device.findObject(By.res("dock_apps_button")).click()
        val field = device.wait(Until.findObject(By.clazz("android.widget.EditText")), timeout)
        field.text = "zzzqqq"
        assertTrue(device.wait(Until.hasObject(By.res("search_empty")), timeout))
        screenshot("04_recherche_vide")
        device.pressBack()
        device.pressBack()
        assertTrue(device.wait(Until.gone(By.res("drawer")), timeout))
    }

    @Test
    fun onboarding_bienvenue_puis_role_deja_attribue() {
        runBlocking { context.container.settings.setOnboardingDone(false) }
        startSettings()
        assertTrue(device.wait(Until.hasObject(By.res("welcome")), timeout))
        screenshot("05_bienvenue")
        device.findObject(By.res("welcome_start")).click()
        assertTrue(device.wait(Until.hasObject(By.res("role")), timeout))
        assertTrue(device.wait(Until.hasObject(By.res("role_open_home")), timeout))
        screenshot("06_role_attribue")
        device.findObject(By.res("role_open_home")).click()
        assertTrue(device.wait(Until.hasObject(By.res("home")), timeout))

        startSettings()
        assertTrue(device.wait(Until.hasObject(By.res("dashboard")), timeout))
        screenshot("07_tableau_de_bord")
    }

    @Test
    fun refus_du_role_conserve_le_launcher_actuel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return // RoleManager : Android 10+
        setDefaultHome(false)
        try {
            runBlocking { context.container.settings.setOnboardingDone(false) }
            startSettings()
            device.wait(Until.findObject(By.res("welcome_start")), timeout).click()
            device.wait(Until.findObject(By.res("role_set_default")), timeout).click()
            // Boîte de dialogue système du rôle : l'utilisateur annule.
            device.waitForIdle()
            Thread.sleep(1500)
            screenshot("08_dialogue_systeme_role")
            // Bouton « Annuler » de la boîte de dialogue système (sinon touche Retour).
            val cancel = device.findObject(By.res("android:id/button2"))
                ?: device.findObject(By.text("Cancel"))
                ?: device.findObject(By.text("Annuler"))
            if (cancel != null) cancel.click() else device.pressBack()
            // Refus : explication visible et choix proposés, sans nouvelle demande automatique.
            assertTrue("Le refus doit être expliqué sans boucle", device.wait(Until.hasObject(By.res("role_refused")), timeout))
            assertTrue(device.wait(Until.hasObject(By.res("role_preview")), timeout))
            screenshot("09_role_refuse")
            assertTrue(!context.container.homeRole.isDefaultHome())
        } finally {
            setDefaultHome(true)
        }
    }

    private fun startSettings() {
        context.startActivity(
            Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
        )
    }

    private fun setDefaultHome(enabled: Boolean) {
        val cmd = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && enabled -> "cmd role add-role-holder android.app.role.HOME $pkg"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> "cmd role remove-role-holder android.app.role.HOME $pkg"
            enabled -> "cmd package set-home-activity $pkg/${HomeActivity::class.java.name}"
            else -> return
        }
        shell(cmd)
        device.waitForIdle()
    }

    private fun shell(cmd: String): String {
        val pfd: ParcelFileDescriptor = instrumentation.uiAutomation.executeShellCommand(cmd)
        return FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }.also { pfd.close() }
    }

    /**
     * Capture via `screencap` (exécuté par le shell) dans /data/local/tmp, qui survit à la
     * désinstallation de l'application en fin de tests ; la CI récupère ce dossier.
     */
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
