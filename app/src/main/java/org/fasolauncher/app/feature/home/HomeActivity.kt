package org.fasolauncher.app.feature.home

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import org.fasolauncher.app.container
import org.fasolauncher.app.core.theme.FasoThemedContent
import org.fasolauncher.app.core.widgets.WidgetProvider
import org.fasolauncher.app.feature.settings.Screen
import org.fasolauncher.app.feature.settings.SettingsActivity

/**
 * Écran d'accueil HOME. Le fond d'écran du système est affiché derrière l'interface
 * (thème « Wallpaper »). Appuyer sur Accueil alors qu'il est affiché ferme le tiroir.
 * Héberge aussi le parcours d'ajout des widgets Android (liaison et configuration système).
 */
class HomeActivity : ComponentActivity() {

    companion object {
        /** Ouvre directement le sélecteur de widgets. */
        const val EXTRA_OPEN_WIDGETS = "org.fasolauncher.app.extra.OPEN_WIDGETS"
        private const val REQUEST_CONFIGURE = 0x0FA1
        private const val STATE_PENDING_ID = "pending_widget_id"
    }

    private val vm: HomeViewModel by viewModels {
        viewModelFactory { initializer { HomeViewModel(applicationContext.container) } }
    }

    /** Widget en cours d'ajout (identifiant alloué, en attente de liaison ou de configuration). */
    private data class PendingWidget(val id: Int, val info: AppWidgetProviderInfo, val spanX: Int, val spanY: Int, val pageId: Long?)

    private var pending: PendingWidget? = null

    /** Autorisation système « Autoriser Faso Launcher à créer des widgets ». */
    private val bindLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val p = pending ?: return@registerForActivityResult
        if (result.resultCode == Activity.RESULT_OK) configureOrPlace(p) else cancelPending()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Icônes de barre d'état claires : l'accueil s'affiche sur le fond d'écran.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // Un ajout interrompu (arrêt du processus) ne doit pas laisser d'identifiant alloué.
        if (savedInstanceState?.containsKey(STATE_PENDING_ID) != true) vm.releaseOrphanWidgets()
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            FasoThemedContent(settings) {
                HomeScreen(
                    vm,
                    onOpenSettings = ::openSettings,
                    onAddProviderWidget = ::addProviderWidget,
                    onOpenCatalog = { openSettingsScreen(Screen.CATALOG) },
                    onOpenWeather = { openSettingsScreen(Screen.WEATHER) },
                )
            }
        }
        handleIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pending?.let { outState.putInt(STATE_PENDING_ID, it.id) }
    }

    override fun onStart() {
        super.onStart()
        applicationContext.container.widgets.startListening()
        // Changement automatique du fond : vérifié seulement quand l'accueil redevient visible.
        lifecycleScope.launch { applicationContext.container.rotation.runIfDue() }
    }

    override fun onStop() {
        super.onStop()
        applicationContext.container.widgets.stopListening()
    }

    private fun openSettings(target: SettingsTarget) {
        openSettingsScreen(if (target == SettingsTarget.HOME) Screen.HOME_SETTINGS else Screen.DASHBOARD)
    }

    private fun openSettingsScreen(screen: Screen) {
        startActivity(Intent(this, SettingsActivity::class.java).putExtra(SettingsActivity.EXTRA_SCREEN, screen.name))
    }

    /** Ajout d'un widget Android : allocation, liaison (silencieuse ou demandée), configuration, placement. */
    private fun addProviderWidget(provider: WidgetProvider, pageId: Long?) {
        val widgets = applicationContext.container.widgets
        val id = widgets.allocateId()
        val p = PendingWidget(id, provider.info, provider.spanX, provider.spanY, pageId)
        pending = p
        if (widgets.bindIfAllowed(id, provider.info)) {
            configureOrPlace(p)
        } else {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.info.provider)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, provider.info.profile)
            runCatching { bindLauncher.launch(intent) }.onFailure { cancelPending() }
        }
    }

    private fun configureOrPlace(p: PendingWidget) {
        val widgets = applicationContext.container.widgets
        if (widgets.needsConfiguration(p.info)) {
            try {
                widgets.host.startAppWidgetConfigureActivityForResult(this, p.id, 0, REQUEST_CONFIGURE, null)
                return
            } catch (_: ActivityNotFoundException) {
                // Configuration impossible : le widget est placé tel quel.
            } catch (_: SecurityException) {
                cancelPending()
                return
            }
        }
        place(p)
    }

    private fun place(p: PendingWidget) {
        pending = null
        vm.placeAppWidget(p.id, p.info.provider.flattenToString(), p.spanX, p.spanY, p.pageId)
    }

    private fun cancelPending() {
        pending?.let { applicationContext.container.widgets.deleteId(it.id) }
        pending = null
        vm.widgetNotAdded()
    }

    @Deprecated("Résultat de AppWidgetHost.startAppWidgetConfigureActivityForResult (API sans équivalent ActivityResult).")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == REQUEST_CONFIGURE) {
            val p = pending
            if (p != null) {
                if (resultCode == Activity.RESULT_OK) place(p) else cancelPending()
            }
            return
        }
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** Appui sur Accueil alors que l'accueil est déjà au premier plan, ou ouverture des widgets. */
    internal fun handleIntent(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_OPEN_WIDGETS, false)) {
            intent.removeExtra(EXTRA_OPEN_WIDGETS)
            vm.openWidgetPicker()
            return
        }
        if (Intent.ACTION_MAIN == intent.action && intent.hasCategory(Intent.CATEGORY_HOME)) {
            vm.onHomeIntent()
        }
    }
}
