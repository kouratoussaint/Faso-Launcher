package org.fasolauncher.app.feature.settings

import android.content.Context
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.fasolauncher.app.core.designsystem.FasoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Mentions exigées par la GPL-3.0 et contact, dans l'écran À propos. */
@RunWith(AndroidJUnit4::class)
class AboutScreenTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun `texte GPL embarque complet et identique a celui du depot`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val text = context.assets.open("licences/GPL-3.0.txt").bufferedReader().use { it.readText() }
        assertTrue(text.contains("GNU GENERAL PUBLIC LICENSE"))
        assertTrue(text.contains("Version 3, 29 June 2007"))
        assertTrue(text.contains("END OF TERMS AND CONDITIONS"))
        // Taille du texte officiel publié par la FSF (gpl-3.0.txt).
        assertEquals(35149, text.toByteArray(Charsets.UTF_8).size)
    }

    @Test
    fun `a propos affiche copyright, absence de garantie, code source, contact et licence complete`() {
        rule.setContent { FasoTheme { AboutScreen(onBack = {}) } }
        rule.onNodeWithText("© 2026 FasoSoft", substring = true).assertExists()
        rule.onNodeWithText("SANS AUCUNE GARANTIE", substring = true).assertExists()
        rule.onNodeWithText("github.com/kouratoussaint/Faso-Launcher", substring = true).assertExists()
        rule.onNodeWithText("contact@fasosoft.com", substring = true).assertExists()
        rule.onNodeWithTag("about_licence_gpl").performScrollTo().performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodesWithText("TERMS AND CONDITIONS", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
