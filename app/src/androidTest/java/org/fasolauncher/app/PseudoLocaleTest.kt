package org.fasolauncher.app

import android.app.LocaleManager
import android.content.Intent
import android.os.Build
import android.os.LocaleList
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.FileInputStream
import java.util.regex.Pattern
import kotlinx.coroutines.runBlocking
import org.fasolauncher.app.feature.settings.Screen
import org.fasolauncher.app.feature.settings.SettingsActivity
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Préparation des traductions (lot V3) : avec la pseudo-langue en-XA (textes accentués, allongés
 * et encadrés de crochets), tout texte affiché qui ne passe pas par les ressources reste en clair et
 * est détecté. Nécessite le choix de langue par application (Android 13+), sinon ignoré.
 */
@RunWith(AndroidJUnit4::class)
class PseudoLocaleTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext
    private val timeout = 10_000L

    @Before
    fun setUp() {
        assumeTrue("Langue par application : Android 13 ou plus", Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        device.dismissAnrDialogs()
        runBlocking { context.container.settings.setOnboardingDone(true) }
        context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags("en-XA")
    }

    @After
    fun tearDown() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.getEmptyLocaleList()
        }
    }

    @Test
    fun aucun_texte_en_dur_dans_les_ecrans_de_reglages() {
        val screens = listOf(
            Screen.DASHBOARD to "dashboard",
            Screen.THEMES to "themes",
            Screen.GALLERY to "gallery",
            Screen.HOME_SETTINGS to "home_settings",
            Screen.APPEARANCE to "appearance",
            Screen.ROTATION to "rotation",
            Screen.LIVE to "live_wallpapers",
        )
        val offenders = mutableListOf<String>()
        for ((screen, tag) in screens) {
            context.startActivity(
                Intent(context, SettingsActivity::class.java)
                    .putExtra(SettingsActivity.EXTRA_SCREEN, screen.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            )
            device.wait(Until.hasObject(By.pkg(context.packageName)), timeout)
            device.waitForIdle()
            Thread.sleep(800)
            if (screen == Screen.DASHBOARD) screenshot("pseudo_en_XA")
            val texts = device.findObjects(By.pkg(context.packageName).text(Pattern.compile("(?s).+"))).mapNotNull { runCatching { it.text }.getOrNull() }
            assertTrue("$tag : aucun texte lu", texts.isNotEmpty())
            texts.filter(::looksHardcoded).forEach { offenders += "$tag : « $it »" }
        }
        assertTrue("Textes affichés hors ressources :\n" + offenders.distinct().joinToString("\n"), offenders.isEmpty())
    }

    /** Un mot d'au moins trois lettres latines non accentuées hors d'un texte pseudo-localisé. */
    private fun looksHardcoded(text: String): Boolean {
        if (text.contains('[')) return false
        if (text == BuildConfig.VERSION_NAME) return false
        return Regex("[A-Za-z]*[a-z][A-Za-z]*").findAll(text).any { it.value.length >= 3 }
    }

    private fun shell(cmd: String): String {
        val pfd = instrumentation.uiAutomation.executeShellCommand(cmd)
        return FileInputStream(pfd.fileDescriptor).bufferedReader().use { it.readText() }.also { pfd.close() }
    }

    private fun screenshot(name: String) {
        runCatching {
            shell("mkdir -p /data/local/tmp/faso-screens")
            shell("screencap -p /data/local/tmp/faso-screens/api${Build.VERSION.SDK_INT}_$name.png")
        }
    }
}
