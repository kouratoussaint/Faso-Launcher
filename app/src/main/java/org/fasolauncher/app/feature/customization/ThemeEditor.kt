package org.fasolauncher.app.feature.customization

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.fasolauncher.app.R
import org.fasolauncher.app.core.designsystem.ConfirmDialog
import org.fasolauncher.app.core.designsystem.Contrast
import org.fasolauncher.app.core.designsystem.FasoFilterChip
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.PrimaryButton
import org.fasolauncher.app.core.designsystem.SecondaryButton
import org.fasolauncher.app.core.designsystem.SectionTitle
import org.fasolauncher.app.core.icons.IconPacks
import org.fasolauncher.app.core.theme.CustomTheme
import org.fasolauncher.app.core.theme.CustomThemeRepository
import org.fasolauncher.app.core.theme.PaletteSpec
import org.fasolauncher.app.core.theme.ThemeDerivation

/** Éditeur de thème : nom, fond, accent et icônes ; la lisibilité est garantie par la dérivation. */
@Composable
fun ThemeEditorScreen(
    existing: CustomTheme?,
    defaultPackId: String,
    busy: Boolean,
    onSave: (CustomTheme) -> Unit,
    onDelete: (CustomTheme) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalFasoPalette.current
    val defaultName = stringResource(R.string.theme_name_default)
    var name by rememberSaveable { mutableStateOf(existing?.name ?: defaultName) }
    var background by rememberSaveable { mutableIntStateOf(existing?.background ?: ThemeDerivation.BACKGROUNDS.first()) }
    var accent by rememberSaveable { mutableIntStateOf(existing?.accent ?: ThemeDerivation.ACCENTS.first()) }
    var pack by rememberSaveable { mutableStateOf(existing?.iconPackId ?: defaultPackId) }
    var confirmDelete by remember { mutableStateOf(false) }
    val palette = ThemeDerivation.derive(background, accent)
    val adjusted = palette.accent != ThemeDerivation.opaque(accent)

    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("theme_editor")) {
        FasoTopBar(
            title = stringResource(if (existing == null) R.string.theme_editor_new else R.string.theme_editor_edit),
            subtitle = stringResource(R.string.theme_editor_subtitle),
            onBack = onBack,
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PalettePreview(palette, name.ifBlank { defaultName }, Modifier.fillMaxWidth().height(170.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(CustomTheme.MAX_NAME) },
                label = { Text(stringResource(R.string.theme_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = p.accent,
                    focusedLabelColor = p.accent,
                    cursorColor = p.accent,
                    focusedTextColor = p.onBackground,
                    unfocusedTextColor = p.onBackground,
                    unfocusedLabelColor = p.onSurfaceMuted,
                ),
                modifier = Modifier.fillMaxWidth().testTag("theme_name"),
            )

            SectionTitle(stringResource(R.string.theme_bg))
            ColorEditor(background, ThemeDerivation.BACKGROUNDS, "bg") { background = it }

            SectionTitle(stringResource(R.string.theme_accent))
            ColorEditor(accent, ThemeDerivation.ACCENTS, "accent") { accent = it }

            val text = Contrast.ratio(palette.onBackground, palette.background)
            val acc = Contrast.ratio(palette.accent, palette.background)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.surface).padding(12.dp).testTag("theme_contrast"),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.theme_contrast_text, "%.1f".format(text)), style = MaterialTheme.typography.bodyMedium, color = p.onBackground)
                Text(stringResource(R.string.theme_contrast_accent, "%.1f".format(acc)), style = MaterialTheme.typography.bodyMedium, color = p.onBackground)
                if (adjusted) {
                    Text(stringResource(R.string.theme_accent_adjusted), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted, modifier = Modifier.testTag("theme_accent_adjusted"))
                }
            }

            SectionTitle(stringResource(R.string.theme_icons))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (IconPacks.ALL + IconPacks.installed()).forEach { ip ->
                    val label = ip.name ?: stringResource(ip.nameRes)
                    FasoFilterChip(label, pack == ip.id, { pack = ip.id }, Modifier.testTag("theme_pack_${ip.id}"))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton(
                stringResource(R.string.theme_save),
                onClick = {
                    onSave(
                        CustomTheme(
                            id = existing?.id ?: CustomThemeRepository.newId(),
                            name = name.trim().ifBlank { defaultName },
                            background = ThemeDerivation.opaque(background),
                            accent = palette.accent,
                            iconPackId = pack,
                        ),
                    )
                },
                loading = busy,
                icon = FasoIcons.Check,
                modifier = Modifier.fillMaxWidth().testTag("theme_save"),
            )
            if (existing != null) {
                SecondaryButton(
                    stringResource(R.string.theme_delete),
                    onClick = { confirmDelete = true },
                    icon = FasoIcons.Trash,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("theme_delete"),
                )
            }
        }
    }
    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = stringResource(R.string.theme_delete_title, existing.name),
            message = stringResource(R.string.theme_delete_body),
            confirmLabel = stringResource(R.string.theme_delete),
            destructive = true,
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete(existing)
            },
        )
    }
}

/** Nuancier + réglages teinte / saturation / luminosité d'une couleur. */
@Composable
private fun ColorEditor(color: Int, presets: List<Int>, tag: String, onChange: (Int) -> Unit) {
    val p = LocalFasoPalette.current
    // TSL conservés à part : la teinte n'est pas perdue quand la saturation passe à zéro.
    var hsv by remember { mutableStateOf(toHsv(color)) }
    LaunchedEffect(color) { if (fromHsv(hsv) != ThemeDerivation.opaque(color)) hsv = toHsv(color) }
    fun update(h: Float = hsv[0], s: Float = hsv[1], v: Float = hsv[2]) {
        hsv = floatArrayOf(h, s, v)
        onChange(fromHsv(hsv))
    }
    // Pastilles sur plusieurs lignes : toutes visibles, même sur un écran étroit.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        presets.forEachIndexed { i, c ->
            val selected = ThemeDerivation.opaque(c) == ThemeDerivation.opaque(color)
            val label = stringResource(R.string.theme_swatch, hex(c))
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .border(if (selected) 3.dp else 1.dp, if (selected) p.accent else p.outline, CircleShape)
                    .selectable(selected = selected, role = Role.RadioButton) { hsv = toHsv(c); onChange(ThemeDerivation.opaque(c)) }
                    .semantics { contentDescription = label }
                    .testTag("swatch_${tag}_$i"),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Icon(FasoIcons.Check, null, tint = Color(ThemeDerivation.bestText(ThemeDerivation.opaque(c))), modifier = Modifier.size(20.dp))
            }
        }
    }
    LabeledSlider(stringResource(R.string.theme_hue), hsv[0], 0f..360f, "${tag}_hue") { update(h = it) }
    LabeledSlider(stringResource(R.string.theme_saturation), hsv[1], 0f..1f, "${tag}_sat") { update(s = it) }
    LabeledSlider(stringResource(R.string.theme_brightness), hsv[2], 0f..1f, "${tag}_val") { update(v = it) }
    Text(hex(color), style = MaterialTheme.typography.labelMedium, color = p.onSurfaceMuted)
}

@Composable
private fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, tag: String, onChange: (Float) -> Unit) {
    val p = LocalFasoPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = p.onBackground, modifier = Modifier.width(96.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.surfaceVariant),
            modifier = Modifier.weight(1f).semantics { contentDescription = label }.testTag(tag),
        )
    }
}

/** Aperçu d'une palette : fond, carte, texte, texte secondaire, bouton d'accent et pastilles. */
@Composable
fun PalettePreview(palette: PaletteSpec, title: String, modifier: Modifier = Modifier, corner: Dp = 20.dp) {
    val bg = Color(palette.background)
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(bg)
            .border(1.dp, Color(palette.outline), RoundedCornerShape(corner))
            .semantics { contentDescription = title }
            .padding(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(palette.surface)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color(palette.onBackground), maxLines = 1)
                Text(stringResource(R.string.theme_preview_text), style = MaterialTheme.typography.bodySmall, color = Color(palette.onSurfaceMuted), maxLines = 1)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(Color(palette.accent)).padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(stringResource(R.string.theme_preview_button), style = MaterialTheme.typography.labelMedium, color = Color(palette.onAccent), maxLines = 1)
                }
                repeat(3) { i ->
                    Box(
                        Modifier.size(28.dp).clip(RoundedCornerShape(9.dp))
                            .background(if (i == 1) Color(palette.surfaceVariant) else Color(palette.accent).copy(alpha = 0.85f)),
                    )
                }
            }
        }
    }
}

private fun toHsv(color: Int): FloatArray = FloatArray(3).also { android.graphics.Color.colorToHSV(color, it) }

private fun fromHsv(hsv: FloatArray): Int = android.graphics.Color.HSVToColor(hsv) or 0xFF000000.toInt()

private fun hex(color: Int): String = "#%06X".format(color and 0xFFFFFF)
