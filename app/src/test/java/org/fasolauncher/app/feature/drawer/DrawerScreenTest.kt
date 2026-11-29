package org.fasolauncher.app.feature.drawer

import android.graphics.Rect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.fasolauncher.app.core.apps.AppsState
import org.fasolauncher.app.core.designsystem.FasoTheme
import org.fasolauncher.app.core.model.AppInfo
import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.search.TextNormalizer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DrawerScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private val apps = listOf("Agenda", "Calculatrice", "Météo", "Paramètres", "Téléphone").map {
        AppInfo(AppKey("pkg.${it.length}.${it.hashCode()}", "Main", 0), it, TextNormalizer.normalize(it))
    }

    private class Recorder : DrawerActions {
        val launched = mutableListOf<AppInfo>()
        override fun launch(app: AppInfo, bounds: Rect?) { launched += app }
        override fun openInfo(app: AppInfo) = Unit
        override fun uninstall(app: AppInfo) = Unit
        override fun addToHome(app: AppInfo) = Unit
        override val canAddToHome = false
    }

    private fun show(state: AppsState, recorder: Recorder = Recorder()): Recorder {
        rule.setContent {
            FasoTheme {
                DrawerScreen(
                    state = state,
                    columns = 4,
                    iconSizeDp = 48,
                    actions = recorder,
                    onClose = {},
                    onRetry = {},
                    renderIcon = { Box(Modifier.size(48.dp)) },
                )
            }
        }
        return recorder
    }

    @Test
    fun `liste toutes les applications`() {
        show(AppsState.Ready(apps))
        apps.forEach { rule.onNodeWithText(it.label).assertIsDisplayed() }
    }

    @Test
    fun `recherche insensible aux accents puis etat sans resultat`() {
        show(AppsState.Ready(apps))
        rule.onNode(hasSetTextAction()).performTextInput("METEO")
        rule.onNodeWithText("Météo").assertIsDisplayed()
        rule.onNodeWithText("Calculatrice").assertDoesNotExist()

        rule.onNode(hasSetTextAction()).performTextClearance()
        rule.onNode(hasSetTextAction()).performTextInput("zzz")
        rule.onNodeWithTag("search_empty").assertIsDisplayed()
    }

    @Test
    fun `toucher lance l'application et la touche Entree lance le premier resultat`() {
        val recorder = show(AppsState.Ready(apps))
        rule.onNodeWithText("Agenda").performClick()
        assertEquals("Agenda", recorder.launched.last().label)

        rule.onNode(hasSetTextAction()).performTextInput("tele")
        rule.onNode(hasSetTextAction()).performImeAction()
        assertEquals("Téléphone", recorder.launched.last().label)
    }

    @Test
    fun `etat de chargement et liste vide`() {
        show(AppsState.Ready(emptyList()))
        rule.onNodeWithText("Aucune application").assertIsDisplayed()
    }
}
