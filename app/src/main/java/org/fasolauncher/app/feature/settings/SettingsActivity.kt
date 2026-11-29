package org.fasolauncher.app.feature.settings

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.fasolauncher.app.container
import org.fasolauncher.app.core.designsystem.FasoPalette
import org.fasolauncher.app.core.designsystem.FasoTheme
import org.fasolauncher.app.core.prefs.DarkMode
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.feature.onboarding.RoleOutcome
import org.fasolauncher.app.feature.onboarding.RoleScreen
import org.fasolauncher.app.feature.onboarding.WelcomeScreen

/** Écrans de l'activité de réglages. */
enum class Screen { WELCOME, ROLE, DASHBOARD, ABOUT }

/**
 * Activité distincte de l'accueil (icône « Faso Launcher » dans la liste d'applications) :
 * bienvenue, choix du launcher par défaut, personnalisation et réglages.
 */
class SettingsActivity : ComponentActivity() {

    private val loaded = MutableStateFlow<LauncherSettings?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        // L'écran de démarrage reste affiché seulement le temps de lire les préférences locales.
        splash.setKeepOnScreenCondition { loaded.value == null }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch { container.settings.settings.collect { loaded.value = it } }
        setContent {
            val settings by loaded.collectAsStateWithLifecycle()
            val s = settings ?: return@setContent
            val dark = when (s.darkMode) {
                DarkMode.SYSTEM -> isSystemInDarkTheme()
                DarkMode.DARK -> true
                DarkMode.LIGHT -> false
            }
            FasoTheme(palette = if (dark) FasoPalette.DarkDefault else FasoPalette.LightDefault) {
                Box(Modifier.semantics { testTagsAsResourceId = true }) {
                    SettingsNavHost(initial = if (s.onboardingDone) Screen.DASHBOARD else Screen.WELCOME, settings = s)
                }
            }
        }
    }

    @Composable
    private fun SettingsNavHost(initial: Screen, settings: LauncherSettings) {
        val context = LocalContext.current
        val c = context.container
        val scope = rememberCoroutineScope()
        var stack by rememberSaveable { mutableStateOf(listOf(initial)) }
        val current = stack.last()
        fun push(s: Screen) { stack = stack + s }
        fun replaceAll(s: Screen) { stack = listOf(s) }
        BackHandler(enabled = stack.size > 1) { stack = stack.dropLast(1) }

        var isDefault by remember { mutableStateOf(c.homeRole.isDefaultHome()) }
        var outcome by rememberSaveable { mutableStateOf(RoleOutcome.NONE) }
        LifecycleResumeEffect(Unit) {
            isDefault = c.homeRole.isDefaultHome()
            onPauseOrDispose { }
        }
        val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            isDefault = c.homeRole.isDefaultHome()
            outcome = if (isDefault) RoleOutcome.GRANTED else RoleOutcome.REFUSED
        }
        val finishOnboarding: () -> Unit = {
            scope.launch { c.settings.setOnboardingDone(true) }
            replaceAll(Screen.DASHBOARD)
        }
        val requestRole: () -> Unit = {
            val intent = c.homeRole.roleRequestIntent()
            if (intent != null) {
                runCatching { roleLauncher.launch(intent) }.onFailure { outcome = RoleOutcome.UNAVAILABLE }
            } else {
                // Android 8–9 ou rôle indisponible : écran système de choix de l'application d'accueil.
                outcome = RoleOutcome.UNAVAILABLE
                runCatching { startActivity(c.homeRole.homeSettingsIntent()) }
            }
        }
        val openHome: () -> Unit = {
            scope.launch { c.settings.setOnboardingDone(true) }
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        when (current) {
            Screen.WELCOME -> WelcomeScreen(onStart = { push(Screen.ROLE) }, onQuit = { finish() })
            Screen.ROLE -> RoleScreen(
                isDefault = isDefault,
                outcome = outcome,
                onRequest = requestRole,
                onOpenSystemSettings = { runCatching { startActivity(c.homeRole.homeSettingsIntent()) } },
                onNotNow = finishOnboarding,
                onOpenHome = openHome,
            )
            Screen.DASHBOARD -> DashboardScreen(
                isDefault = isDefault,
                settings = settings,
                onSetDefault = { push(Screen.ROLE) },
                onChangeLauncher = { runCatching { startActivity(c.homeRole.homeSettingsIntent()) } },
                onOpenHome = openHome,
                onAbout = { push(Screen.ABOUT) },
            )
            Screen.ABOUT -> AboutScreen(onBack = { stack = stack.dropLast(1) })
        }
    }
}
