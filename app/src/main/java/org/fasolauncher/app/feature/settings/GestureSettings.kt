package org.fasolauncher.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.fasolauncher.app.R
import org.fasolauncher.app.container
import org.fasolauncher.app.core.apps.AppsState
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.SectionTitle
import org.fasolauncher.app.core.designsystem.exposeTestTags
import org.fasolauncher.app.core.gestures.GestureAction
import org.fasolauncher.app.core.gestures.GestureKind
import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.feature.home.AppIconImage

private fun GestureKind.label(): Int = when (this) {
    GestureKind.SWIPE_UP -> R.string.gesture_swipe_up
    GestureKind.SWIPE_DOWN -> R.string.gesture_swipe_down
    GestureKind.DOUBLE_TAP -> R.string.gesture_double_tap
}

private val CHOICES = listOf(
    GestureAction.None to R.string.gesture_none,
    GestureAction.Drawer to R.string.gesture_drawer,
    GestureAction.Search to R.string.gesture_search,
    GestureAction.EditHome to R.string.gesture_edit,
    GestureAction.Settings to R.string.gesture_settings,
)

@Composable
private fun actionLabel(action: GestureAction, labelOf: (AppKey) -> String?): String = when (action) {
    is GestureAction.App -> stringResource(R.string.gesture_app_named, labelOf(action.key) ?: action.key.packageName)
    else -> stringResource(CHOICES.first { it.first == action }.second)
}

/** Section « Gestes » des réglages de l'accueil. */
@Composable
fun GestureSettings(settings: LauncherSettings, onChange: (GestureKind, GestureAction) -> Unit) {
    val p = LocalFasoPalette.current
    val apps by LocalContext.current.container.apps.state.collectAsStateWithLifecycle()
    val appList = (apps as? AppsState.Ready)?.apps.orEmpty().sortedBy { it.label.lowercase() }
    val labelOf: (AppKey) -> String? = { key -> appList.firstOrNull { it.key == key }?.label }
    var editing by remember { mutableStateOf<GestureKind?>(null) }
    var pickingAppFor by remember { mutableStateOf<GestureKind?>(null) }

    SectionTitle(stringResource(R.string.gestures_title))
    Text(stringResource(R.string.gestures_note), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
    GestureKind.entries.forEach { kind ->
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp)).background(p.surface)
                .clickable(role = Role.Button) { editing = kind }
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("gesture_${kind.name.lowercase()}"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(kind.label()), style = MaterialTheme.typography.titleSmall, color = p.onBackground)
                Text(actionLabel(settings.gesture(kind), labelOf), style = MaterialTheme.typography.bodySmall, color = p.accent)
            }
            Icon(FasoIcons.ChevronRight, null, tint = p.onSurfaceMuted)
        }
    }

    editing?.let { kind ->
        val current = settings.gesture(kind)
        AlertDialog(
            onDismissRequest = { editing = null },
            modifier = Modifier.exposeTestTags(),
            title = { Text(stringResource(kind.label())) },
            text = {
                Column {
                    (CHOICES.map { it.first to stringResource(it.second) } + (null to stringResource(R.string.gesture_app))).forEach { (action, label) ->
                        val selected = if (action == null) current is GestureAction.App else current == action
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .selectable(selected, role = Role.RadioButton) {
                                    editing = null
                                    if (action == null) pickingAppFor = kind else onChange(kind, action)
                                }
                                .testTag("gesture_choice_${(action?.let { it::class.simpleName } ?: "App").lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.action_close)) } },
        )
    }

    pickingAppFor?.let { kind ->
        AlertDialog(
            onDismissRequest = { pickingAppFor = null },
            modifier = Modifier.exposeTestTags(),
            title = { Text(stringResource(R.string.gesture_choose_app)) },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(appList, key = { it.key.flatten() }) { app ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) {
                                    pickingAppFor = null
                                    onChange(kind, GestureAction.App(app.key))
                                }
                                .padding(horizontal = 8.dp)
                                .testTag("gesture_app_${app.key.packageName}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIconImage(app.key, 36.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(app.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickingAppFor = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
