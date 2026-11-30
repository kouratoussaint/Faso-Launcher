package org.fasolauncher.app.feature.home

import android.content.Context
import android.graphics.Rect
import android.view.View
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.fasolauncher.app.AppContainer
import org.fasolauncher.app.R
import org.fasolauncher.app.core.apps.AppsState
import org.fasolauncher.app.core.data.DropResult
import org.fasolauncher.app.core.data.GridSpec
import org.fasolauncher.app.core.data.HomeItemEntity
import org.fasolauncher.app.core.data.HomeLayout
import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.core.sound.UiSound
import org.fasolauncher.app.core.system.LaunchResult


class HomeViewModel(private val c: AppContainer) : ViewModel() {

    val apps: StateFlow<AppsState> = c.apps.state
    val settings: StateFlow<LauncherSettings> =
        c.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings(onboardingDone = true))
    val layout: StateFlow<HomeLayout> = c.layout.layout.stateIn(viewModelScope, SharingStarted.Eagerly, HomeLayout.EMPTY)

    private val _layoutReady = MutableStateFlow(false)
    val layoutReady: StateFlow<Boolean> = _layoutReady.asStateFlow()

    private val _drawerOpen = MutableStateFlow(false)
    val drawerOpen: StateFlow<Boolean> = _drawerOpen.asStateFlow()

    /** Événement « bouton Accueil pressé alors que l'accueil est déjà affiché ». */
    private val _homePressed = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val homePressed = _homePressed.asSharedFlow()

    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    /** Page à afficher après un ajout placé ailleurs que sur la page courante. */
    private val _revealPage = MutableSharedFlow<Long>(extraBufferCapacity = 4)
    val revealPage = _revealPage.asSharedFlow()

    val spec: GridSpec get() = settings.value.let { GridSpec(it.gridColumns, it.gridRows, it.dockSlots) }

    init {
        viewModelScope.launch {
            c.ensureLayout()
            _layoutReady.value = true
        }
        // Changement de taille de grille ou de dock : réagencement sans perte ni chevauchement.
        viewModelScope.launch {
            c.settings.settings.map { GridSpec(it.gridColumns, it.gridRows, it.dockSlots) }
                .distinctUntilChanged()
                .collect { c.layout.reflow(it) }
        }
    }

    private val _drawerSearch = MutableStateFlow(false)

    /** Vrai si le tiroir a été ouvert pour une recherche (clavier affiché). */
    val drawerSearch = _drawerSearch.asStateFlow()

    fun openDrawer(search: Boolean = false) {
        if (!_drawerOpen.value) c.sounds.play(UiSound.OPEN)
        _drawerSearch.value = search
        _drawerOpen.value = true
    }

    fun closeDrawer() {
        if (_drawerOpen.value) c.sounds.play(UiSound.CLOSE)
        _drawerOpen.value = false
    }

    fun onHomeIntent() {
        _drawerOpen.value = false
        _homePressed.tryEmit(Unit)
    }

    fun launch(context: Context, key: AppKey, view: View?, bounds: Rect?) {
        val animate = !settings.value.reduceMotion
        when (c.launcher.launch(context, key, view, bounds, animate)) {
            LaunchResult.OK -> c.sounds.play(UiSound.TAP)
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

    // ----------------------------------------------------------------- disposition

    fun addToHome(key: AppKey, label: String, preferredPageId: Long?) = viewModelScope.launch {
        val pageId = c.layout.addApp(key, label, spec, preferredPageId)
        c.sounds.play(UiSound.DROP)
        _revealPage.tryEmit(pageId)
        message(R.string.home_added)
    }

    fun moveToCell(itemId: Long, pageId: Long?, x: Int, y: Int) = viewModelScope.launch {
        val target = pageId ?: c.layout.addPage()
        if (!c.layout.moveToDesktop(itemId, target, x, y, spec)) {
            message(R.string.home_no_room)
            if (pageId == null) c.layout.deletePageIfEmpty(target)
        } else {
            c.sounds.play(UiSound.DROP)
        }
    }

    fun moveToDock(itemId: Long, slot: Int) = viewModelScope.launch {
        if (!c.layout.moveToDock(itemId, slot, spec)) message(R.string.home_no_room) else c.sounds.play(UiSound.DROP)
    }

    fun dropOnItem(draggedId: Long, targetId: Long, folderTitle: String) = viewModelScope.launch {
        if (c.layout.dropOnItem(draggedId, targetId, spec, folderTitle) == DropResult.REJECTED) {
            message(R.string.home_no_room)
        } else {
            c.sounds.play(UiSound.DROP)
        }
    }

    /** Retire de l'accueil (jamais une désinstallation). */
    fun remove(item: HomeItemEntity) = viewModelScope.launch {
        c.removeHomeItem(item.id)
        c.sounds.play(UiSound.DELETE)
        message(
            when (item.type) {
                HomeItemEntity.TYPE_FOLDER -> R.string.home_folder_removed
                HomeItemEntity.TYPE_APP -> R.string.home_removed
                else -> R.string.widget_removed
            },
        )
    }

    // ----------------------------------------------------------------- widgets

    private val _widgetPicker = MutableStateFlow(false)
    val widgetPicker: StateFlow<Boolean> = _widgetPicker.asStateFlow()
    fun openWidgetPicker() { _widgetPicker.value = true }
    fun closeWidgetPicker() { _widgetPicker.value = false }

    fun addInternalWidget(kind: String, spanX: Int, spanY: Int, pageId: Long?) = viewModelScope.launch {
        val id = c.layout.addWidget(kind, spanX, spanY, spec, pageId)
        reveal(id)
        message(R.string.widget_added)
    }

    /** Place un widget Android déjà lié (et configuré) ; libère l'identifiant en cas d'échec. */
    fun placeAppWidget(appWidgetId: Int, providerKey: String, spanX: Int, spanY: Int, pageId: Long?) = viewModelScope.launch {
        val id = runCatching { c.layout.addWidget(providerKey, spanX, spanY, spec, pageId, appWidgetId) }.getOrNull()
        if (id == null) {
            c.widgets.deleteId(appWidgetId)
            message(R.string.widget_not_added)
        } else {
            reveal(id)
            message(R.string.widget_added)
        }
    }

    private suspend fun reveal(itemId: Long?) {
        itemId?.let { c.layout.pageOf(it) }?.let { _revealPage.tryEmit(it) }
    }

    fun widgetNotAdded() = message(R.string.widget_not_added)

    fun resizeWidget(itemId: Long, spanX: Int, spanY: Int) = viewModelScope.launch {
        if (!c.layout.resizeWidget(itemId, spanX, spanY, spec)) message(R.string.home_no_room)
    }

    fun releaseOrphanWidgets() = viewModelScope.launch { c.releaseOrphanWidgets() }

    fun removeFromFolder(childId: Long, preferredPageId: Long?) = viewModelScope.launch {
        c.layout.removeFromFolder(childId, spec, preferredPageId)
    }

    fun renameFolder(folderId: Long, title: String) = viewModelScope.launch { c.layout.renameFolder(folderId, title) }

    fun addPage() = viewModelScope.launch { c.layout.addPage() }

    fun movePage(pageId: Long, to: Int) = viewModelScope.launch {
        if (c.layout.movePage(pageId, to)) c.sounds.play(UiSound.DROP)
    }

    fun setHomePage(pageId: Long) = viewModelScope.launch {
        c.settings.setHomePage(pageId)
        message(R.string.pages_home_set)
    }

    /** Supprime une page et son contenu (applications retirées de l'accueil, jamais désinstallées). */
    fun deletePageWithItems(pageId: Long) = viewModelScope.launch {
        val freed = c.layout.deletePageWithItems(pageId, spec) ?: return@launch
        freed.forEach(c.widgets::deleteId)
        if (settings.value.homePageId == pageId) c.settings.setHomePage(null)
        c.sounds.play(UiSound.DELETE)
        message(R.string.pages_deleted)
    }

    fun deletePage(pageId: Long) = viewModelScope.launch {
        if (!c.layout.deletePageIfEmpty(pageId)) message(R.string.home_page_not_empty)
    }

    private fun message(@StringRes id: Int) { _messages.tryEmit(id) }
}
