package org.fasolauncher.app.feature.home

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Parcours HOME de base : ouverture du tiroir par le bouton du dock, fermeture par Accueil et Retour. */
@RunWith(AndroidJUnit4::class)
class HomeActivityTest {

    @get:Rule
    val rule = createAndroidComposeRule<HomeActivity>()

    @Test
    fun `bouton du dock ouvre le tiroir et Accueil le ferme`() {
        rule.onNodeWithTag("home").assertIsDisplayed()
        rule.onNodeWithTag("dock_apps_button").performClick()
        rule.onNodeWithTag("drawer").assertIsDisplayed()

        // Appui sur le bouton Accueil alors que l'accueil est affiché.
        rule.runOnUiThread {
            rule.activity.handleIntent(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
        }
        rule.waitForIdle()
        rule.onNodeWithTag("drawer").assertDoesNotExist()
    }

    @Test
    fun `retour ferme le tiroir`() {
        rule.onNodeWithTag("dock_apps_button").performClick()
        rule.onNodeWithTag("drawer").assertIsDisplayed()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTag("drawer").assertDoesNotExist()
    }
}
