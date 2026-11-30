package org.fasolauncher.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.fasolauncher.app.R
import org.fasolauncher.app.core.designsystem.ConfirmDialog
import org.fasolauncher.app.core.designsystem.FasoFilterChip
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.SecondaryButton
import org.fasolauncher.app.core.designsystem.SectionTitle
import org.fasolauncher.app.core.gestures.GestureAction
import org.fasolauncher.app.core.gestures.GestureKind
import org.fasolauncher.app.core.prefs.LauncherSettings

/** Actions des réglages de l'accueil. */
interface HomeSettingsActions {
    fun setGrid(columns: Int, rows: Int)
    fun setIconSize(dp: Int)
    fun setShowLabels(show: Boolean)
    fun setDockSlots(slots: Int)
    fun setDockButton(show: Boolean)
    fun setDrawerColumns(columns: Int)
    fun setReduceMotion(reduce: Boolean)
    fun setGesture(kind: GestureKind, action: GestureAction) {}
    fun resetHome()
}

/** Partie des réglages de l'accueil affichée (une rubrique par entrée de l'écran Réglages). */
enum class HomeSection { HOME, DRAWER, GESTURES }

/** F13 — Réglages de l'écran d'accueil (appliqués immédiatement, réinitialisation confirmée). */
@Composable
fun HomeSettingsScreen(settings: LauncherSettings, actions: HomeSettingsActions, onBack: () -> Unit, section: HomeSection = HomeSection.HOME) {
    val p = LocalFasoPalette.current
    var confirmReset by remember { mutableStateOf(false) }
    val tag = when (section) {
        HomeSection.HOME -> "home_settings"
        HomeSection.DRAWER -> "drawer_settings"
        HomeSection.GESTURES -> "gesture_settings"
    }
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag(tag)) {
        when (section) {
            HomeSection.HOME -> FasoTopBar(title = stringResource(R.string.hs_title), subtitle = stringResource(R.string.hs_subtitle), onBack = onBack)
            HomeSection.DRAWER -> FasoTopBar(title = stringResource(R.string.settings_drawer), subtitle = stringResource(R.string.settings_drawer_body), onBack = onBack)
            HomeSection.GESTURES -> FasoTopBar(title = stringResource(R.string.gestures_title), subtitle = stringResource(R.string.settings_gestures_body), onBack = onBack)
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (section == HomeSection.HOME) {
            SectionTitle(stringResource(R.string.hs_grid))
            ChoiceRow(stringResource(R.string.hs_columns), LauncherSettings.COLUMN_RANGE.toList(), settings.gridColumns, "hs_columns") {
                actions.setGrid(it, settings.gridRows)
            }
            ChoiceRow(stringResource(R.string.hs_rows), LauncherSettings.ROW_RANGE.toList(), settings.gridRows, "hs_rows") {
                actions.setGrid(settings.gridColumns, it)
            }

            SectionTitle(stringResource(R.string.hs_icons))
            var size by remember(settings.iconSizeDp) { mutableFloatStateOf(settings.iconSizeDp.toFloat()) }
            Text(stringResource(R.string.hs_icon_size, size.roundToInt()), color = p.onBackground, style = MaterialTheme.typography.bodyLarge)
            Slider(
                value = size,
                onValueChange = { size = it },
                onValueChangeFinished = { actions.setIconSize(size.roundToInt()) },
                valueRange = LauncherSettings.ICON_SIZE_RANGE.first.toFloat()..LauncherSettings.ICON_SIZE_RANGE.last.toFloat(),
                steps = (LauncherSettings.ICON_SIZE_RANGE.last - LauncherSettings.ICON_SIZE_RANGE.first) / 4 - 1,
                colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent),
                modifier = Modifier.testTag("hs_icon_size"),
            )
            SwitchRow(stringResource(R.string.hs_labels), null, settings.showLabels, "hs_labels", actions::setShowLabels)

            SectionTitle(stringResource(R.string.hs_dock))
            ChoiceRow(stringResource(R.string.hs_dock_slots), LauncherSettings.DOCK_RANGE.toList(), settings.dockSlots, "hs_dock") { actions.setDockSlots(it) }
            SwitchRow(stringResource(R.string.hs_dock_button), null, settings.showDockAppsButton, "hs_dock_button", actions::setDockButton)
            }
            if (section == HomeSection.DRAWER) {

            SectionTitle(stringResource(R.string.hs_drawer))
            ChoiceRow(stringResource(R.string.hs_drawer_columns), LauncherSettings.COLUMN_RANGE.toList(), settings.drawerColumns, "hs_drawer") {
                actions.setDrawerColumns(it)
            }

            }
            if (section == HomeSection.GESTURES) GestureSettings(settings, actions::setGesture)

            if (section == HomeSection.HOME) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.hs_reset_body), color = p.onSurfaceMuted, style = MaterialTheme.typography.bodyMedium)
            SecondaryButton(stringResource(R.string.hs_reset), onClick = { confirmReset = true }, icon = FasoIcons.Undo, modifier = Modifier.fillMaxWidth().testTag("hs_reset"))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (confirmReset) {
        ConfirmDialog(
            title = stringResource(R.string.hs_reset_confirm_title),
            message = stringResource(R.string.hs_reset_body),
            confirmLabel = stringResource(R.string.hs_reset),
            destructive = true,
            onConfirm = {
                confirmReset = false
                actions.resetHome()
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun ChoiceRow(label: String, options: List<Int>, selected: Int, tag: String, onSelect: (Int) -> Unit) {
    val p = LocalFasoPalette.current
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = p.onBackground, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { value ->
                FasoFilterChip(
                    label = stringResource(R.string.hs_choice, value),
                    selected = value == selected,
                    onClick = { onSelect(value) },
                    modifier = Modifier.testTag("${tag}_$value"),
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, body: String?, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    val p = LocalFasoPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = p.onBackground, style = MaterialTheme.typography.bodyLarge)
            if (body != null) Text(body, color = p.onSurfaceMuted, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedThumbColor = p.onAccent, checkedTrackColor = p.accent),
        )
    }
}
