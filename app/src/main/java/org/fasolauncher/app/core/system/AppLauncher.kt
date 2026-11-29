package org.fasolauncher.app.core.system

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.net.Uri
import android.os.Process
import android.util.Log
import android.view.View
import org.fasolauncher.app.core.apps.AppsRepository
import org.fasolauncher.app.core.model.AppKey

/** Résultat d'une tentative d'ouverture : l'interface affiche un message en cas d'échec. */
enum class LaunchResult { OK, UNAVAILABLE, ERROR }

/** Lancement réel des applications et accès aux écrans système associés. */
class AppLauncher(
    context: Context,
    private val apps: AppsRepository,
) {
    private val launcherApps = context.applicationContext.getSystemService(LauncherApps::class.java)

    fun launch(context: Context, key: AppKey, sourceView: View? = null, bounds: Rect? = null, animate: Boolean = true): LaunchResult {
        val user = apps.userFor(key.userSerial) ?: return LaunchResult.UNAVAILABLE
        val component = ComponentName(key.packageName, key.className)
        val options = if (animate && sourceView != null && bounds != null) {
            ActivityOptions.makeClipRevealAnimation(sourceView, bounds.left, bounds.top, bounds.width(), bounds.height()).toBundle()
        } else {
            null
        }
        return try {
            if (!launcherApps.isActivityEnabled(component, user)) return LaunchResult.UNAVAILABLE
            launcherApps.startMainActivity(component, user, bounds, options)
            LaunchResult.OK
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "Activité introuvable : $component", e)
            LaunchResult.UNAVAILABLE
        } catch (e: SecurityException) {
            Log.w(TAG, "Lancement refusé : $component", e)
            LaunchResult.ERROR
        } catch (e: IllegalStateException) {
            // Profil verrouillé ou indisponible.
            Log.w(TAG, "Profil indisponible : $component", e)
            LaunchResult.UNAVAILABLE
        }
    }

    /** Ouvre l'écran système « Infos sur l'appli » (désactivation, stockage, désinstallation...). */
    fun openAppDetails(key: AppKey): Boolean {
        val user = apps.userFor(key.userSerial) ?: return false
        return runCatching {
            launcherApps.startAppDetailsActivity(ComponentName(key.packageName, key.className), user, null, null)
        }.isSuccess
    }

    /**
     * Demande de désinstallation via la boîte de dialogue système (confirmation obligatoire par
     * l'utilisateur). Réservée au profil principal ; les autres profils passent par les infos de l'appli.
     */
    fun requestUninstall(context: Context, key: AppKey): Boolean {
        val user = apps.userFor(key.userSerial) ?: return false
        if (user != Process.myUserHandle()) return openAppDetails(key)
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", key.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    private companion object {
        const val TAG = "AppLauncher"
    }
}
