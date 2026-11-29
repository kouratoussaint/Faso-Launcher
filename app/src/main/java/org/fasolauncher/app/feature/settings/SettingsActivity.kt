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
import org.fasolauncher.app.R
import org.fasolauncher.app.container
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.SettingsRow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import org.fasolauncher.app.core.designsystem.FasoPalette
import org.fasolauncher.app.core.designsystem.FasoTheme
import org.fasolauncher.app.core.prefs.DarkMode
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.feature.onboarding.RoleOutcome
import org.fasolauncher.app.feature.onboarding.RoleScreen
import org.fasolauncher.app.feature.onboarding.WelcomeScreen

/** Écrans de l'activité de réglages. */
enum class Screen { WELCOME, ROLE, DASHBOARD, ABOUT, HOME_SETTINGS }

/**
 * Activité distincte de l'accueil (icône « Faso Launcher » dans la liste d'applications) :
 * bienvenue, choix du launcher par défaut, personnalisation et réglages.
 */
class SettingsActivity : ComponentActivity() {

    companion object {
        /** Écran à ouvrir directement (nom d'une valeur de [Screen]). */
        const val EXTRA_SCREEN = "org.fasolauncher.app.extra.SCREEN"
    }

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
                    SettingsNavHost(initial = initialStack(s), settings = s)
                }
            }
        }
    }

    private fun initialStack(s: LauncherSettings): List<Screen> {
        if (!s.onboardingDone) return listOf(Screen.WELCOME)
        val requested = intent.getStringExtra(EXTRA_SCREEN)?.let { runCatching { Screen.valueOf(it) }.getOrNull() }
        return when (requested) {
            Screen.HOME_SETTINGS, Screen.ABOUT -> listOf(Screen.DASHBOARD, requested)
            else -> listOf(Screen.DASHBOARD)
        }
    }

    @Composable
    private fun SettingsNavHost(initial: List<Screen>, settings: LauncherSettings) {
        val context = LocalContext.current
        val c = context.container
        val scope = rememberCoroutineScope()
        var stack by rememberSaveable { mutableStateOf(initial) }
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
                extraRows = {
                    SettingsRow(
                        title = stringResource(R.string.hs_title),
                        subtitle = stringResource(R.string.settings_home_row_body),
                        icon = FasoIcons.Home,
                        iconBackground = FasoColors.PrestigeGold,
                        iconTint = FasoColors.Black,
                        onClick = { push(Screen.HOME_SETTINGS) },
                        modifier = Modifier.testTag("row_home_settings"),
                    )
                },
            )
            Screen.ABOUT -> AboutScreen(onBack = { stack = stack.dropLast(1) })
            Screen.HOME_SETTINGS -> HomeSettingsScreen(
                settings = settings,
                actions = remember {
                    object : HomeSettingsActions {
                        override fun setGrid(columns: Int, rows: Int) { scope.launch { c.settings.setGrid(columns, rows) } }
                        override fun setIconSize(dp: Int) { scope.launch { c.settings.setIconSize(dp) } }
                        override fun setShowLabels(show: Boolean) { scope.launch { c.settings.setShowLabels(show) } }
                        override fun setDockSlots(slots: Int) { scope.launch { c.settings.setDockSlots(slots) } }
                        override fun setDockButton(show: Boolean) { scope.launch { c.settings.setDockAppsButton(show) } }
                        override fun setDrawerColumns(columns: Int) { scope.launch { c.settings.setDrawerColumns(columns) } }
                        override fun setReduceMotion(reduce: Boolean) { scope.launch { c.settings.setReduceMotion(reduce) } }
                        override fun resetHome() {
                            scope.launch {
                                c.resetHome()
                                android.widget.Toast.makeText(context, R.string.hs_reset_done, android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                },
                onBack = { stack = stack.dropLast(1) },
            )
        }
    }
}
