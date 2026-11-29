package org.fasolauncher.app.feature.home

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import org.fasolauncher.app.container
import org.fasolauncher.app.core.designsystem.FasoPalette
import org.fasolauncher.app.core.designsystem.FasoTheme
import org.fasolauncher.app.core.prefs.DarkMode
import org.fasolauncher.app.feature.settings.Screen
import org.fasolauncher.app.feature.settings.SettingsActivity

/**
 * Écran d'accueil HOME. Le fond d'écran du système est affiché derrière l'interface
 * (thème « Wallpaper »). Appuyer sur Accueil alors qu'il est affiché ferme le tiroir.
 */
class HomeActivity : ComponentActivity() {

    private val vm: HomeViewModel by viewModels {
        viewModelFactory { initializer { HomeViewModel(applicationContext.container) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Icônes de barre d'état claires : l'accueil s'affiche sur le fond d'écran.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val dark = when (settings.darkMode) {
                DarkMode.SYSTEM -> isSystemInDarkTheme()
                DarkMode.DARK -> true
                DarkMode.LIGHT -> false
            }
            FasoTheme(palette = if (dark) FasoPalette.DarkDefault else FasoPalette.LightDefault) {
                HomeScreen(vm, onOpenSettings = ::openSettings)
            }
        }
    }

    private fun openSettings(target: SettingsTarget) {
        startActivity(
            Intent(this, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_SCREEN, if (target == SettingsTarget.HOME) Screen.HOME_SETTINGS.name else Screen.DASHBOARD.name),
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** Appui sur Accueil alors que l'accueil est déjà au premier plan. */
    internal fun handleIntent(intent: Intent) {
        if (Intent.ACTION_MAIN == intent.action && intent.hasCategory(Intent.CATEGORY_HOME)) {
            vm.onHomeIntent()
        }
    }
}
