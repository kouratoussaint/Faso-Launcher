package org.fasolauncher.app.feature.customization

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import org.fasolauncher.app.R
import org.fasolauncher.app.core.designsystem.CardShape
import org.fasolauncher.app.core.designsystem.ConfirmDialog
import org.fasolauncher.app.core.designsystem.FasoFilterChip
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.PrimaryButton
import org.fasolauncher.app.core.designsystem.SecondaryButton
import org.fasolauncher.app.core.icons.IconPacks
import org.fasolauncher.app.core.icons.IconShape
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.core.theme.CustomTheme
import org.fasolauncher.app.core.theme.CustomThemeRegistry
import org.fasolauncher.app.core.theme.ThemeCatalog
import org.fasolauncher.app.core.theme.ThemeCategory
import org.fasolauncher.app.core.theme.ThemeSpec
import org.fasolauncher.app.core.wallpaper.WallpaperRef

/** F09 — Liste des thèmes avec aperçu, application et retour au thème précédent. */
@Composable
fun ThemesScreen(
    settings: LauncherSettings,
    busy: Boolean,
    onPreview: (ThemeSpec) -> Unit,
    onApply: (ThemeSpec) -> Unit,
    onRevert: () -> Unit,
    onCreate: () -> Unit = {},
    onEdit: (String) -> Unit = {},
) {
    val p = LocalFasoPalette.current
    var filter by rememberSaveable { mutableStateOf<ThemeCategory?>(null) }
    val customCount = CustomThemeRegistry.themes.size
    // Thèmes de l'utilisateur en tête, juste sous « Créer un thème ».
    val themes = (CustomThemeRegistry.all().map { it.toSpec() } + ThemeCatalog.ALL).filter { filter == null || it.category == filter }
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().testTag("themes")) {
        FasoTopBar(title = stringResource(R.string.themes_title), subtitle = stringResource(R.string.themes_subtitle))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FasoFilterChip(stringResource(R.string.theme_cat_all), filter == null, { filter = null })
            ThemeCategory.entries.filter { it != ThemeCategory.CUSTOM || customCount > 0 }
                .forEach { c -> FasoFilterChip(stringResource(c.nameRes), filter == c, { filter = c }, Modifier.testTag("theme_filter_${c.name.lowercase()}")) }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val previous = settings.previousThemeId?.let { ThemeCatalog.byId(it) }?.takeIf { it.id != settings.themeId }
            if (previous != null) {
                item {
                    SecondaryButton(
                        stringResource(R.string.theme_revert, previous.label()),
                        onClick = onRevert,
                        icon = FasoIcons.Undo,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().testTag("theme_revert"),
                    )
                }
            }
            item {
                val full = customCount >= CustomTheme.MAX_THEMES
                SecondaryButton(
                    if (full) stringResource(R.string.theme_create_limit, CustomTheme.MAX_THEMES) else stringResource(R.string.theme_create),
                    onClick = onCreate,
                    icon = FasoIcons.Plus,
                    enabled = !busy && !full,
                    modifier = Modifier.fillMaxWidth().testTag("theme_create"),
                )
            }
            items(themes, key = { it.id }) { theme ->
                ThemeCard(theme, active = theme.id == settings.themeId, busy = busy, shape = IconShape.byId(settings.iconShape), onPreview = { onPreview(theme) }, onApply = { onApply(theme) }, onEdit = { onEdit(theme.id) })
            }
        }
    }
}

@Composable
private fun ThemeCard(theme: ThemeSpec, active: Boolean, busy: Boolean, shape: IconShape, onPreview: () -> Unit, onApply: () -> Unit, onEdit: () -> Unit) {
    val p = LocalFasoPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(p.surface)
            .border(if (active) 2.dp else 1.dp, if (active) p.accent else p.outline, CardShape)
            .padding(12.dp)
            .testTag("theme_${theme.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (theme.isCustom) {
            PalettePreview(theme.dark, theme.label(), Modifier.width(108.dp).aspectRatio(0.62f), corner = 16.dp)
        } else {
            MiniHomePreview(
                wallpaper = WallpaperRef.Builtin(theme.wallpaperId),
                pack = IconPacks.byId(theme.iconPackId),
                shape = shape,
                modifier = Modifier.width(108.dp).aspectRatio(0.62f),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(theme.label(), style = MaterialTheme.typography.titleMedium, color = p.onBackground)
            Text(stringResource(theme.descriptionRes), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                theme.swatches.forEach { c ->
                    Box(Modifier.size(20.dp).clip(CircleShape).background(Color(c)).border(1.dp, p.outline, CircleShape))
                }
            }
            if (active) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 40.dp)) {
                    Icon(FasoIcons.Check, null, tint = p.secondary)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.theme_active), style = MaterialTheme.typography.labelLarge, color = p.onBackground)
                }
            }
            // Boutons empilés : lisibles sur petit écran et avec une grande taille de police.
            if (theme.isCustom) {
                SecondaryButton(stringResource(R.string.theme_edit), onEdit, icon = FasoIcons.Palette, modifier = Modifier.fillMaxWidth().testTag("theme_edit_${theme.id}"))
            } else {
                SecondaryButton(stringResource(R.string.theme_preview), onPreview, icon = FasoIcons.Eye, modifier = Modifier.fillMaxWidth().testTag("theme_preview_${theme.id}"))
            }
            if (!active) {
                PrimaryButton(stringResource(R.string.theme_apply), onApply, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("theme_apply_${theme.id}"))
            }
        }
    }
}

/** Aperçu d'un thème, puis application confirmée (avec ou sans son fond d'écran). */
@Composable
fun ThemePreviewScreen(
    theme: ThemeSpec,
    settings: LauncherSettings,
    busy: Boolean,
    onApply: (withWallpaper: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalFasoPalette.current
    var withWallpaper by rememberSaveable { mutableStateOf(true) }
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("theme_preview")) {
        FasoTopBar(title = theme.label(), subtitle = stringResource(theme.descriptionRes), onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (theme.isCustom) {
                PalettePreview(theme.dark, theme.label(), Modifier.fillMaxWidth(0.8f).aspectRatio(1.4f), corner = 28.dp)
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.theme_custom_no_wallpaper), style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceMuted)
            } else {
            MiniHomePreview(
                wallpaper = WallpaperRef.Builtin(theme.wallpaperId),
                pack = IconPacks.byId(theme.iconPackId),
                shape = IconShape.byId(settings.iconShape),
                modifier = Modifier.fillMaxWidth(0.6f).aspectRatio(0.55f).semantics { contentDescription = theme.id },
                corner = 28.dp,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(value = withWallpaper, role = Role.Checkbox, onValueChange = { withWallpaper = it })
                    .testTag("theme_with_wallpaper"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = withWallpaper, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = p.accent, checkmarkColor = p.onAccent))
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.theme_with_wallpaper), style = MaterialTheme.typography.bodyLarge, color = p.onBackground)
            }
            }
        }
        Column(Modifier.padding(16.dp)) {
            if (theme.id == settings.themeId) {
                SecondaryButton(stringResource(R.string.theme_applied), onClick = {}, enabled = false, icon = FasoIcons.Check, modifier = Modifier.fillMaxWidth())
            } else {
                PrimaryButton(stringResource(R.string.theme_apply), { confirm = true }, loading = busy, modifier = Modifier.fillMaxWidth().testTag("theme_preview_apply"))
            }
        }
    }
    if (confirm) {
        ConfirmDialog(
            title = stringResource(R.string.theme_apply_confirm_title, theme.label()),
            message = stringResource(if (withWallpaper && !theme.isCustom) R.string.theme_apply_confirm_body_wallpaper else R.string.theme_apply_confirm_body),
            confirmLabel = stringResource(R.string.theme_apply),
            onConfirm = {
                confirm = false
                onApply(withWallpaper && !theme.isCustom)
            },
            onDismiss = { confirm = false },
        )
    }
}

/** Nom affiché d'un thème (nom choisi pour un thème personnalisé). */
@Composable
fun ThemeSpec.label(): String = customName ?: stringResource(nameRes)
