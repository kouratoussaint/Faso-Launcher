package org.fasolauncher.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.fasolauncher.app.BuildConfig
import org.fasolauncher.app.R
import org.fasolauncher.app.core.designsystem.DanFaniBand
import org.fasolauncher.app.core.designsystem.DisclaimerNote
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.FlagRibbon
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.PrimaryButton
import org.fasolauncher.app.core.designsystem.SecondaryButton
import org.fasolauncher.app.core.designsystem.SectionTitle
import org.fasolauncher.app.core.designsystem.SettingsRow
import org.fasolauncher.app.core.designsystem.StarDivider
import org.fasolauncher.app.core.designsystem.exposeTestTags
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.feature.onboarding.BrandHeader

/** À propos : version, mention d'indépendance, confidentialité, licences. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val p = LocalFasoPalette.current
    val context = LocalContext.current
    var licence by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("about")) {
        FasoTopBar(title = stringResource(R.string.settings_about), onBack = onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BrandHeader(logoSize = 96, modifier = Modifier.align(Alignment.CenterHorizontally))
            Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME), color = p.onSurfaceMuted, modifier = Modifier.align(Alignment.CenterHorizontally))
            DisclaimerNote()
            SectionTitle(stringResource(R.string.about_privacy_title))
            Text(stringResource(R.string.about_privacy_body), style = MaterialTheme.typography.bodyMedium, color = p.onBackground)
            // Mentions légales appropriées exigées par la GPL-3.0 (article 5 d) : copyright, absence
            // de garantie, licence et accès à son texte complet, emplacement du code source.
            SectionTitle(stringResource(R.string.about_app_licence_title))
            Text(stringResource(R.string.about_app_licence_body), style = MaterialTheme.typography.bodyMedium, color = p.onBackground)
            SelectionContainer {
                Text(stringResource(R.string.about_source), style = MaterialTheme.typography.bodyMedium, color = p.onBackground)
            }
            SecondaryButton(
                stringResource(R.string.about_gpl_button),
                onClick = { licence = "GPL-3.0.txt" },
                icon = FasoIcons.Eye,
                modifier = Modifier.fillMaxWidth().testTag("about_licence_gpl"),
            )
            SectionTitle(stringResource(R.string.about_contact_title))
            SelectionContainer {
                Text(stringResource(R.string.about_contact_body), style = MaterialTheme.typography.bodyMedium, color = p.onBackground)
            }
            SectionTitle(stringResource(R.string.about_licences_title))
            Text(stringResource(R.string.about_licences_body), style = MaterialTheme.typography.bodyMedium, color = p.onBackground)
            listOf("OFL-Manrope.txt", "OFL-Inter.txt", "OFL-SpaceGrotesk.txt").forEach { file ->
                SecondaryButton(file.removeSuffix(".txt"), onClick = { licence = file }, icon = FasoIcons.Eye, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    licence?.let { file ->
        val text by produceState("", file) {
            value = withContext(Dispatchers.IO) {
                runCatching { context.assets.open("licences/$file").bufferedReader().use { it.readText() } }.getOrDefault("")
            }
        }
        val title = if (file == "GPL-3.0.txt") stringResource(R.string.about_gpl_button) else file.removeSuffix(".txt")
        LicenceDialog(title, text, onDismiss = { licence = null })
    }
}

@Composable
private fun LicenceDialog(title: String, text: String, onDismiss: () -> Unit) {
    val p = LocalFasoPalette.current
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.exposeTestTags(),
        containerColor = p.surface,
        title = { Text(title, color = p.onBackground) },
        text = {
            Box(Modifier.height(360.dp).verticalScroll(rememberScrollState()).testTag("licence_text")) {
                Text(text, style = MaterialTheme.typography.bodySmall, color = p.onBackground)
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close), color = p.accent) }
        },
    )
}
