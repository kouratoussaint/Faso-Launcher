package org.fasolauncher.app.core.system

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

/**
 * Gestion du rôle « écran d'accueil » (HOME). Le launcher par défaut est toujours choisi par
 * l'utilisateur via le système : aucune sélection n'est imposée ni répétée automatiquement.
 */
class HomeRoleHelper(context: Context) {
    private val appContext = context.applicationContext

    /** Vrai si Faso Launcher est l'écran d'accueil par défaut. */
    fun isDefaultHome(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = appContext.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) return rm.isRoleHeld(RoleManager.ROLE_HOME)
        }
        return currentHomePackage() == appContext.packageName
    }

    /** Paquet de l'écran d'accueil par défaut actuel, ou null s'il n'y en a pas (choix à faire). */
    fun currentHomePackage(): String? {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = appContext.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        val pkg = resolved?.activityInfo?.packageName
        // "android" = sélecteur système : aucun launcher par défaut n'est défini.
        return pkg?.takeUnless { it == "android" }
    }

    /**
     * Intent de demande du rôle HOME (Android 10+), à lancer via ActivityResult.
     * Null si le rôle n'est pas disponible : utiliser alors [homeSettingsIntent].
     */
    fun roleRequestIntent(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val rm = appContext.getSystemService(RoleManager::class.java) ?: return null
        if (!rm.isRoleAvailable(RoleManager.ROLE_HOME)) return null
        return rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
    }

    /**
     * Écran système de choix de l'application d'accueil : permet aussi de revenir au launcher
     * précédent à tout moment.
     */
    fun homeSettingsIntent(): Intent {
        val pm = appContext.packageManager
        val candidates = listOf(
            Intent(Settings.ACTION_HOME_SETTINGS),
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        val chosen = candidates.firstOrNull { it.resolveActivity(pm) != null } ?: candidates.last()
        return chosen.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
