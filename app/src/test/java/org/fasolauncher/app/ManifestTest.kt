package org.fasolauncher.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.fasolauncher.app.feature.home.HomeActivity
import org.fasolauncher.app.feature.settings.SettingsActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Vérifie l'intégration système déclarée dans le manifeste (rôle HOME, entrée lanceur, permissions). */
@RunWith(AndroidJUnit4::class)
class ManifestTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val pm = context.packageManager

    @Test
    fun `HomeActivity repond a MAIN HOME DEFAULT et est exportee`() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(context.packageName)
        val matches = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        assertEquals(listOf(HomeActivity::class.java.name), matches.map { it.activityInfo.name })
        assertTrue(matches.single().activityInfo.exported)
    }

    @Test
    fun `activite de reglages distincte pour MAIN LAUNCHER`() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        val matches = pm.queryIntentActivities(intent, 0)
        assertEquals(listOf(SettingsActivity::class.java.name), matches.map { it.activityInfo.name })
    }

    @Test
    fun `permissions minimales, internet seulement pour la meteo facultative`() {
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val requested = info.requestedPermissions.orEmpty().toSet()
        assertFalse("QUERY_ALL_PACKAGES ne doit pas être demandée", "android.permission.QUERY_ALL_PACKAGES" in requested)
        assertFalse("Pas de service d'accessibilité", "android.permission.BIND_ACCESSIBILITY_SERVICE" in requested)
        val allowed = setOf(
            "android.permission.REQUEST_DELETE_PACKAGES",
            "android.permission.SET_WALLPAPER",
            // Météo facultative uniquement (désactivée par défaut, HTTPS).
            "android.permission.INTERNET",
            // Ajoutée automatiquement par androidx.core pour les récepteurs non exportés.
            "${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
        )
        assertTrue("Permissions inattendues : ${requested - allowed}", (requested - allowed).isEmpty())
    }
}
