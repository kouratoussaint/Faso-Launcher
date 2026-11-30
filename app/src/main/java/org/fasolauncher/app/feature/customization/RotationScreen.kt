package org.fasolauncher.app.feature.customization

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.fasolauncher.app.R
import org.fasolauncher.app.container
import org.fasolauncher.app.core.designsystem.FasoFilterChip
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.SecondaryButton
import org.fasolauncher.app.core.designsystem.SectionTitle
import org.fasolauncher.app.core.sound.UiSound
import org.fasolauncher.app.core.wallpaper.RotationInterval
import org.fasolauncher.app.core.wallpaper.RotationSettings
import org.fasolauncher.app.core.wallpaper.RotationSource

private val SOURCES = listOf(
    RotationSource.ALL to R.string.rotation_source_all,
    RotationSource.PATRIMOINE to R.string.wp_col_patrimoine,
    RotationSource.CULTURE to R.string.wp_col_culture,
    RotationSource.NATURE to R.string.wp_col_nature,
    RotationSource.ABSTRAIT to R.string.wp_col_abstrait,
    RotationSource.IMPORTED to R.string.rotation_source_imported,
)

private val INTERVALS = listOf(
    RotationInterval.HOURLY to R.string.rotation_hourly,
    RotationInterval.SIX_HOURS to R.string.rotation_six_hours,
    RotationInterval.DAILY to R.string.rotation_daily,
)

/** Changement automatique du fond d'écran : réglé ici, appliqué au retour sur l'accueil. */
@Composable
fun RotationScreen(onBack: () -> Unit, onMessage: (Int) -> Unit) {
    val p = LocalFasoPalette.current
    val c = LocalContext.current.container
    val scope = rememberCoroutineScope()
    val s by c.rotation.settings.collectAsStateWithLifecycle(initialValue = RotationSettings())
    var busy by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("rotation")) {
        FasoTopBar(title = stringResource(R.string.rotation_title), subtitle = stringResource(R.string.rotation_subtitle), onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ToggleRow(
                label = stringResource(R.string.rotation_enable),
                checked = s.enabled,
                tag = "rotation_enable",
                onChange = { on -> scope.launch { c.rotation.setEnabled(on) } },
                body = stringResource(R.string.rotation_enable_body),
            )
            SectionTitle(stringResource(R.string.rotation_source))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SOURCES.forEach { (source, label) ->
                    FasoFilterChip(stringResource(label), s.source == source, { scope.launch { c.rotation.setSource(source) } }, Modifier.testTag("rotation_source_${source.name.lowercase()}"))
                }
            }
            if (s.source == RotationSource.IMPORTED) {
                Text(stringResource(R.string.rotation_imported_note), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
            }
            SectionTitle(stringResource(R.string.rotation_interval))
            // Défilement horizontal : sur petit écran, les trois choix ne tiennent pas sur une ligne.
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                INTERVALS.forEach { (interval, label) ->
                    FasoFilterChip(stringResource(label), s.interval == interval, { scope.launch { c.rotation.setInterval(interval) } }, Modifier.testTag("rotation_interval_${interval.name.lowercase()}"))
                }
            }
            ToggleRow(
                label = stringResource(R.string.rotation_lock),
                checked = s.lockScreenToo,
                tag = "rotation_lock",
                onChange = { on -> scope.launch { c.rotation.setLockScreenToo(on) } },
                body = null,
            )
            SecondaryButton(
                stringResource(R.string.rotation_now),
                onClick = {
                    if (busy) return@SecondaryButton
                    busy = true
                    scope.launch {
                        val applied = c.rotation.rotateNow()
                        busy = false
                        if (applied != null) {
                            c.sounds.play(UiSound.SUCCESS)
                            onMessage(R.string.wp_applied)
                        } else {
                            onMessage(R.string.rotation_nothing)
                        }
                    }
                },
                icon = FasoIcons.Undo,
                modifier = Modifier.fillMaxWidth().testTag("rotation_now"),
            )
            Text(stringResource(R.string.rotation_note), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
        }
    }
}
