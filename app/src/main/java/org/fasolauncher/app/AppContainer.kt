package org.fasolauncher.app

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.fasolauncher.app.core.apps.AppsRepository
import org.fasolauncher.app.core.apps.DefaultApps
import org.fasolauncher.app.core.apps.IconCache
import org.fasolauncher.app.core.prefs.SettingsRepository
import org.fasolauncher.app.core.system.AppLauncher
import org.fasolauncher.app.core.system.HomeRoleHelper

/** Conteneur de dépendances (injection manuelle, voir ADR 0001). */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings by lazy { SettingsRepository(appContext) }
    val apps by lazy { AppsRepository(appContext, appScope).also { it.start() } }
    val icons by lazy { IconCache(appContext, apps) }
    val launcher by lazy { AppLauncher(appContext, apps) }
    val homeRole by lazy { HomeRoleHelper(appContext) }
    val defaultApps by lazy { DefaultApps(appContext, apps) }
}

val Context.container: AppContainer
    get() = (applicationContext as FasoApp).container
