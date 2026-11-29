package org.fasolauncher.app.feature.home

import android.content.Context
import android.graphics.Rect
import android.view.View
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fasolauncher.app.AppContainer
import org.fasolauncher.app.R
import org.fasolauncher.app.core.apps.AppsState
import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.core.system.LaunchResult

class HomeViewModel(private val c: AppContainer) : ViewModel() {

    val apps: StateFlow<AppsState> = c.apps.state
    val settings: StateFlow<LauncherSettings> =
        c.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings(onboardingDone = true))

    private val _dock = MutableStateFlow<List<AppKey>>(emptyList())
    val dock: StateFlow<List<AppKey>> = _dock.asStateFlow()

    private val _drawerOpen = MutableStateFlow(false)
    val drawerOpen: StateFlow<Boolean> = _drawerOpen.asStateFlow()

    /** Événement « bouton Accueil pressé alors que l'accueil est déjà affiché ». */
    private val _homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val homePressed = _homePressed.asSharedFlow()

    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            _dock.value = withContext(Dispatchers.Default) { c.defaultApps.initialDock() }
        }
    }

    fun openDrawer() { _drawerOpen.value = true }
    fun closeDrawer() { _drawerOpen.value = false }

    fun onHomeIntent() {
        _drawerOpen.value = false
        _homePressed.tryEmit(Unit)
    }

    fun labelOf(key: AppKey): String =
        c.apps.currentApps().firstOrNull { it.key == key }?.label ?: key.packageName.substringAfterLast('.')

    fun launch(context: Context, key: AppKey, view: View?, bounds: Rect?) {
        val animate = !settings.value.reduceMotion
        when (c.launcher.launch(context, key, view, bounds, animate)) {
            LaunchResult.OK -> Unit
            LaunchResult.UNAVAILABLE -> message(R.string.home_app_unavailable)
            LaunchResult.ERROR -> message(R.string.home_app_error)
        }
    }

    fun openInfo(key: AppKey) {
        if (!c.launcher.openAppDetails(key)) message(R.string.home_app_unavailable)
    }

    fun uninstall(context: Context, key: AppKey) {
        if (!c.launcher.requestUninstall(context, key)) message(R.string.home_app_error)
    }

    fun retryApps() = c.apps.refreshNow()

    private fun message(@StringRes id: Int) { _messages.tryEmit(id) }
}
