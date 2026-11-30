package org.fasolauncher.app.feature.customization

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.fasolauncher.app.R
import org.fasolauncher.app.core.designsystem.CardShape
import org.fasolauncher.app.core.designsystem.DanFaniBand
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.FasoFilterChip
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.FlagRibbon
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.PrimaryButton
import org.fasolauncher.app.core.designsystem.SecondaryButton
import org.fasolauncher.app.core.designsystem.SectionTitle
import org.fasolauncher.app.core.designsystem.SettingsRow
import org.fasolauncher.app.core.designsystem.StarDivider
import org.fasolauncher.app.core.designsystem.reliefCard
import org.fasolauncher.app.core.icons.GlyphKind
import org.fasolauncher.app.core.icons.IconPacks
import org.fasolauncher.app.core.icons.IconShape
import org.fasolauncher.app.core.icons.PackGlyphIcon
import org.fasolauncher.app.core.prefs.DarkMode
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.core.theme.ThemeCatalog
import org.fasolauncher.app.core.wallpaper.WallpaperRef
import org.fasolauncher.app.feature.onboarding.BrandHeader

/** Onglets de la navigation de personnalisation (design system). */
enum class CustomTab(val labelRes: Int, val icon: ImageVector) {
    HOME(R.string.nav_home, FasoIcons.Home),
    THEMES(R.string.nav_themes, FasoIcons.Palette),
    GALLERY(R.string.nav_gallery, FasoIcons.Image),
    SETTINGS(R.string.nav_settings, FasoIcons.Settings),
}

@Composable
fun CustomBottomBar(current: CustomTab, onSelect: (CustomTab) -> Unit) {
    val p = LocalFasoPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(p.surface)
            .navigationBarsPadding()
            .heightIn(min = 64.dp)
            .testTag("custom_nav"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CustomTab.entries.forEach { tab ->
            val selected = tab == current
            val label = stringResource(tab.labelRes)
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(tab) })
                    .semantics { this.selected = selected }
                    .padding(vertical = 6.dp)
                    .testTag("tab_${tab.name}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(if (selected) p.surfaceVariant else androidx.compose.ui.graphics.Color.Transparent).padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    Icon(tab.icon, contentDescription = null, tint = if (selected) p.accent else p.onSurfaceMuted)
                }
                // Une ligne, réduite si besoin avec une grande police (jamais coupée au milieu d'un mot).
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) p.onBackground else p.onSurfaceMuted,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = MaterialTheme.typography.labelSmall.fontSize, stepSize = 0.5.sp),
                )
            }
        }
    }
}

/** Tableau de personnalisation (13_personnalisation) : distinct de l'accueil HOME. */
@Composable
fun CustomizationDashboard(
    settings: LauncherSettings,
    lastWallpaper: WallpaperRef?,
    isDefault: Boolean,
    onThemes: () -> Unit,
    onCustomize: () -> Unit,
    onGallery: () -> Unit,
    onSetDefault: () -> Unit,
    onOpenHome: () -> Unit,
) {
    val p = LocalFasoPalette.current
    val theme = ThemeCatalog.byId(settings.themeId)
    Box(Modifier.fillMaxSize().background(p.background).testTag("dashboard")) {
        FlagRibbon(Modifier.fillMaxWidth().height(110.dp).align(Alignment.TopEnd))
        Column(
            Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            BrandHeader(horizontal = true, logoSize = 56)
            Row(
                Modifier.fillMaxWidth().clip(CardShape).background(p.surface).border(1.dp, p.outline, CardShape).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiniHomePreview(
                    wallpaper = lastWallpaper ?: theme.wallpaperId.takeIf { it.isNotEmpty() }?.let { WallpaperRef.Builtin(it) },
                    pack = IconPacks.byId(settings.iconPackId),
                    shape = IconShape.byId(settings.iconShape),
                    modifier = Modifier.width(110.dp).aspectRatio(0.6f),
                )
                Spacer(Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.dashboard_current_theme, theme.label()), style = MaterialTheme.typography.titleSmall, color = p.onBackground)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("dashboard_status")) {
                        Icon(if (isDefault) FasoIcons.Check else FasoIcons.Info, null, tint = if (isDefault) p.secondary else p.accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(if (isDefault) R.string.dashboard_status_default else R.string.dashboard_status_preview),
                            style = MaterialTheme.typography.bodySmall,
                            color = p.onSurfaceMuted,
                        )
                    }
                }
            }
            StarDivider(Modifier.width(120.dp).height(16.dp).align(Alignment.CenterHorizontally))
            Text(stringResource(R.string.dashboard_title), style = MaterialTheme.typography.headlineLarge, color = p.onBackground, modifier = Modifier.align(Alignment.CenterHorizontally))
            Text(stringResource(R.string.dashboard_subtitle), style = MaterialTheme.typography.bodyLarge, color = p.onSurfaceMuted, modifier = Modifier.align(Alignment.CenterHorizontally))
            PrimaryButton(stringResource(R.string.dashboard_apply_theme), onThemes, icon = FasoIcons.Palette, modifier = Modifier.fillMaxWidth().testTag("dashboard_themes"))
            SecondaryButton(stringResource(R.string.dashboard_customize), onCustomize, icon = FasoIcons.Settings, modifier = Modifier.fillMaxWidth())
            Row(
                Modifier.fillMaxWidth().clip(CardShape).background(p.surface).clickable(onClick = onGallery).padding(12.dp).testTag("dashboard_gallery"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WallpaperImage(WallpaperRef.Builtin("nature_savane_aube"), Modifier.width(96.dp).aspectRatio(1.4f).clip(RoundedCornerShape(12.dp)))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.dashboard_wallpapers), style = MaterialTheme.typography.titleSmall, color = p.onBackground)
                    Text(stringResource(R.string.dashboard_wallpapers_body), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
                }
                Icon(FasoIcons.ChevronRight, null, tint = p.onSurfaceMuted)
            }
            if (isDefault) {
                SecondaryButton(stringResource(R.string.role_open_home), onOpenHome, icon = FasoIcons.Home, modifier = Modifier.fillMaxWidth())
            } else {
                SecondaryButton(stringResource(R.string.role_set_default), onSetDefault, icon = FasoIcons.Home, modifier = Modifier.fillMaxWidth().testTag("dashboard_set_default"))
            }
            Spacer(Modifier.height(8.dp))
            DanFaniBand(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(6.dp)), alpha = 0.85f)
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Entrées de l'écran Réglages (maquette 12). */
class SettingsNav(
    val onHome: () -> Unit,
    val onDrawer: () -> Unit,
    val onGestures: () -> Unit,
    val onIcons: () -> Unit,
    val onWidgets: () -> Unit,
    val onAppearance: () -> Unit,
    val onBackup: () -> Unit,
    val onInfo: () -> Unit,
)

/** Onglet Réglages (12_parametres) : bannière illustrée puis huit rubriques. */
@Composable
fun SettingsListScreen(nav: SettingsNav) {
    val p = LocalFasoPalette.current
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().testTag("settings_list")) {
        FasoTopBar(title = stringResource(R.string.nav_settings), subtitle = stringResource(R.string.app_name))
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsBanner()
            SettingsRow(stringResource(R.string.hs_title), stringResource(R.string.settings_home_row_body), FasoIcons.Home, FasoColors.PrestigeGold, nav.onHome, Modifier.testTag("row_home_settings"))
            SettingsRow(stringResource(R.string.settings_drawer), stringResource(R.string.settings_drawer_body), FasoIcons.Grid, FasoColors.Green, nav.onDrawer, Modifier.testTag("row_drawer"))
            SettingsRow(stringResource(R.string.gestures_title), stringResource(R.string.settings_gestures_body), FasoIcons.Gesture, FasoColors.Red, nav.onGestures, Modifier.testTag("row_gestures"))
            SettingsRow(stringResource(R.string.icons_title), stringResource(R.string.icons_subtitle), FasoIcons.Layers, FasoColors.PrestigeGold, nav.onIcons, Modifier.testTag("row_icons"))
            SettingsRow(stringResource(R.string.widgets_title), stringResource(R.string.settings_widgets_hub_body), FasoIcons.Widgets, FasoColors.Green, nav.onWidgets, Modifier.testTag("row_widgets_hub"))
            SettingsRow(stringResource(R.string.appearance_title), stringResource(R.string.appearance_subtitle), FasoIcons.Palette, FasoColors.Red, nav.onAppearance, Modifier.testTag("row_appearance"))
            SettingsRow(stringResource(R.string.settings_backup), stringResource(R.string.settings_backup_body), FasoIcons.Upload, FasoColors.Green, nav.onBackup, Modifier.testTag("row_backup"))
            SettingsRow(stringResource(R.string.settings_info), stringResource(R.string.settings_info_body), FasoIcons.Info, FasoColors.PrestigeGold, nav.onInfo, Modifier.testTag("row_info"))
            Spacer(Modifier.height(8.dp))
            DanFaniBand(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)), alpha = 0.8f)
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Bannière des réglages : logo maître, nom, devise, sur le paysage Faso dessiné. */
@Composable
private fun SettingsBanner() {
    val p = LocalFasoPalette.current
    val shape = RoundedCornerShape(22.dp)
    Box(Modifier.fillMaxWidth().height(118.dp).reliefCard(p, shape, elevation = 8.dp)) {
        Canvas(Modifier.matchParentSize()) {
            // Paysage rendu à l'échelle d'un écran, cadré sur l'horizon.
            val fullH = size.width * 2.1f
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.save()
                canvas.nativeCanvas.translate(size.width * 0.25f, -fullH * 0.47f)
                org.fasolauncher.app.core.wallpaper.FasoArt.landscape(canvas.nativeCanvas, size.width.toInt(), fullH.toInt())
                canvas.nativeCanvas.restore()
            }
            drawRect(
                Brush.horizontalGradient(
                    0f to Color(0xF2062C20),
                    0.45f to Color(0xCC062C20),
                    0.75f to Color(0x00062C20),
                ),
            )
        }
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.logo_faso), contentDescription = null, modifier = Modifier.size(68.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, color = FasoColors.White, maxLines = 1)
                Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodySmall, color = FasoColors.Ivory, maxLines = 2)
            }
        }
    }
}

/** Sous-menu des réglages (Widgets, Sauvegarde, Informations). */
@Composable
fun SettingsHubScreen(title: String, subtitle: String, tag: String, onBack: () -> Unit, rows: @Composable () -> Unit) {
    val p = LocalFasoPalette.current
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag(tag)) {
        FasoTopBar(title = title, subtitle = subtitle, onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows()
            Spacer(Modifier.height(16.dp))
        }
    }
}

private val PACK_SAMPLE = listOf(GlyphKind.PHONE, GlyphKind.MESSAGES, GlyphKind.CAMERA, GlyphKind.BROWSER, GlyphKind.SETTINGS)

/** Actions de l'écran Icônes. */
interface IconActions {
    fun setPack(id: String)
    fun setShape(shape: IconShape)
    fun setSize(dp: Int)
    fun setLabels(show: Boolean)
}

/** F10 — Packs d'icônes (5 packs + icônes du système), forme, taille, étiquettes. */
@Composable
fun IconsScreen(
    settings: LauncherSettings,
    actions: IconActions,
    onBack: () -> Unit,
    onDownloadPacks: () -> Unit = {},
    onRemovePack: (String) -> Unit = {},
) {
    val p = LocalFasoPalette.current
    val shape = IconShape.byId(settings.iconShape)
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("icons_screen")) {
        FasoTopBar(title = stringResource(R.string.icons_title), subtitle = stringResource(R.string.icons_subtitle), onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle(stringResource(R.string.icons_packs))
            IconPacks.ALL.forEach { pack ->
                PackRow(
                    name = stringResource(pack.nameRes),
                    description = stringResource(pack.descriptionRes),
                    active = settings.iconPackId == pack.id,
                    tag = "pack_${pack.id}",
                    onClick = { actions.setPack(pack.id) },
                ) {
                    PACK_SAMPLE.forEach { g -> PackGlyphIcon(pack, shape, g, 36.dp) }
                }
            }
            IconPacks.installed().forEach { pack ->
                PackRow(
                    name = pack.name.orEmpty(),
                    description = stringResource(R.string.packs_downloaded_label) + " — " + pack.description.orEmpty(),
                    active = settings.iconPackId == pack.id,
                    tag = "pack_${pack.id}",
                    onClick = { actions.setPack(pack.id) },
                ) {
                    PACK_SAMPLE.forEach { g -> PackGlyphIcon(pack, shape, g, 36.dp) }
                }
                SecondaryButton(
                    stringResource(R.string.packs_remove, pack.name.orEmpty()),
                    onClick = { onRemovePack(pack.id) },
                    icon = FasoIcons.Trash,
                    modifier = Modifier.fillMaxWidth().testTag("remove_${pack.id}"),
                )
            }
            PackRow(
                name = stringResource(R.string.pack_system),
                description = stringResource(R.string.pack_system_desc),
                active = IconPacks.byId(settings.iconPackId) == null,
                tag = "pack_system",
                onClick = { actions.setPack(IconPacks.SYSTEM) },
            ) {}
            Text(stringResource(R.string.icons_fallback_note), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
            SecondaryButton(
                stringResource(R.string.packs_title),
                onClick = onDownloadPacks,
                icon = FasoIcons.Download,
                modifier = Modifier.fillMaxWidth().testTag("open_packs"),
            )

            SectionTitle(stringResource(R.string.icons_shape))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconShape.entries.forEach { s ->
                    FasoFilterChip(stringResource(s.nameRes), s == shape, { actions.setShape(s) }, Modifier.testTag("shape_${s.id}"))
                }
            }
            var size by remember(settings.iconSizeDp) { mutableFloatStateOf(settings.iconSizeDp.toFloat()) }
            Text(stringResource(R.string.hs_icon_size, size.roundToInt()), color = p.onBackground, style = MaterialTheme.typography.bodyLarge)
            Slider(
                value = size,
                onValueChange = { size = it },
                onValueChangeFinished = { actions.setSize(size.roundToInt()) },
                valueRange = LauncherSettings.ICON_SIZE_RANGE.first.toFloat()..LauncherSettings.ICON_SIZE_RANGE.last.toFloat(),
                colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent),
            )
            ToggleRow(stringResource(R.string.hs_labels), settings.showLabels, "icons_labels", actions::setLabels)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PackRow(name: String, description: String, active: Boolean, tag: String, onClick: () -> Unit, sample: @Composable () -> Unit) {
    val p = LocalFasoPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(p.surface)
            .border(if (active) 2.dp else 1.dp, if (active) p.accent else p.outline, CardShape)
            .selectable(selected = active, role = Role.RadioButton, onClick = onClick)
            .padding(14.dp)
            .testTag(tag),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, color = p.onBackground)
                Text(description, style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
            }
            if (active) {
                Row(
                    Modifier.clip(RoundedCornerShape(12.dp)).background(p.secondary).padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(FasoIcons.Check, null, tint = FasoColors.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.pack_active), color = FasoColors.White, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { sample() }
    }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit, body: String? = null) {
    val p = LocalFasoPalette.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onChange).testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = p.onBackground, style = MaterialTheme.typography.bodyLarge)
            if (body != null) Text(body, color = p.onSurfaceMuted, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = null, colors = SwitchDefaults.colors(checkedThumbColor = p.onAccent, checkedTrackColor = p.accent))
    }
}

/** Apparence : mode d'affichage et animations. */
@Composable
fun AppearanceScreen(
    settings: LauncherSettings,
    onMode: (DarkMode) -> Unit,
    onReduceMotion: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSounds: (Boolean) -> Unit = {},
) {
    val p = LocalFasoPalette.current
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("appearance")) {
        FasoTopBar(title = stringResource(R.string.appearance_title), subtitle = stringResource(R.string.appearance_subtitle), onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.appearance_mode))
            listOf(
                DarkMode.THEME to R.string.mode_theme,
                DarkMode.SYSTEM to R.string.mode_system,
                DarkMode.LIGHT to R.string.mode_light,
                DarkMode.DARK to R.string.mode_dark,
            ).forEach { (mode, label) ->
                val text = stringResource(label)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .selectable(selected = settings.darkMode == mode, role = Role.RadioButton, onClick = { onMode(mode) })
                        .semantics { contentDescription = text }
                        .testTag("mode_${mode.name}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.RadioButton(selected = settings.darkMode == mode, onClick = null, colors = androidx.compose.material3.RadioButtonDefaults.colors(selectedColor = p.accent))
                    Spacer(Modifier.width(12.dp))
                    Text(text, color = p.onBackground, style = MaterialTheme.typography.bodyLarge)
                }
            }
            ToggleRow(stringResource(R.string.hs_motion), settings.reduceMotion, "appearance_motion", onReduceMotion, body = stringResource(R.string.hs_motion_body))
            ToggleRow(stringResource(R.string.sounds_title), settings.soundsEnabled, "appearance_sounds", onSounds, body = stringResource(R.string.sounds_body))
        }
    }
}
