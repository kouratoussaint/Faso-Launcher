package org.fasolauncher.app.core.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.net.toUri
import org.fasolauncher.app.core.model.AppKey

/**
 * Résout les applications par défaut du système (téléphone, messages, navigateur, appareil photo)
 * pour proposer un dock initial pertinent. Aucune application n'est supposée installée : les
 * rôles non résolus sont simplement ignorés.
 */
class DefaultApps(context: Context, private val apps: AppsRepository) {
    private val pm = context.applicationContext.packageManager

    enum class Role { PHONE, MESSAGES, BROWSER, CAMERA, GALLERY, SETTINGS, CONTACTS, CALENDAR, CLOCK, CALCULATOR, EMAIL, MAPS, MUSIC, FILES }

    fun intentFor(role: Role): Intent? = when (role) {
        Role.PHONE -> Intent(Intent.ACTION_DIAL)
        Role.MESSAGES -> Intent(Intent.ACTION_SENDTO, "smsto:".toUri())
        Role.BROWSER -> Intent(Intent.ACTION_VIEW, "https://".toUri())
        Role.CAMERA -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        Role.GALLERY -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)
        Role.SETTINGS -> Intent(android.provider.Settings.ACTION_SETTINGS)
        Role.CONTACTS -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CONTACTS)
        Role.CALENDAR -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
        Role.CLOCK -> Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)
        Role.CALCULATOR -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
        Role.EMAIL -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL)
        Role.MAPS -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MAPS)
        Role.MUSIC -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
        Role.FILES -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_FILES)
        } else {
            null
        }
    }

    /** Paquet de l'application par défaut pour un rôle, ou du premier candidat s'il n'y a pas de défaut. */
    fun packageFor(role: Role): String? {
        val intent = intentFor(role) ?: return null
        val resolved = runCatching { pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) }.getOrNull()
        val pkg = resolved?.activityInfo?.packageName
        if (pkg != null && pkg != "android") return pkg
        // Sélecteur système (plusieurs candidats sans défaut) : premier candidat.
        return runCatching { pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY) }
            .getOrNull()?.firstOrNull()?.activityInfo?.packageName
    }

    fun appFor(role: Role): AppKey? = packageFor(role)?.let { apps.firstActivityOf(it) }

    /** Applications proposées sur la première page (hors dock), rôles résolus uniquement. */
    fun initialDesktop(exclude: Set<AppKey>, max: Int): List<AppKey> {
        val roles = listOf(Role.GALLERY, Role.CALENDAR, Role.CLOCK, Role.CONTACTS, Role.CALCULATOR, Role.FILES, Role.MAPS, Role.SETTINGS)
        val fromRoles = roles.mapNotNull { appFor(it) }
        val store = apps.firstActivityOf("com.android.vending")
        return (fromRoles + listOfNotNull(store)).distinct().filter { it !in exclude }.take(max)
    }

    /** Dock initial : téléphone, messages, navigateur, appareil photo (rôles résolus uniquement). */
    fun initialDock(): List<AppKey> =
        listOf(Role.PHONE, Role.MESSAGES, Role.BROWSER, Role.CAMERA).mapNotNull { appFor(it) }.distinct()
}
