package org.fasolauncher.app.feature.customization

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fasolauncher.app.R
import org.fasolauncher.app.container
import org.fasolauncher.app.core.designsystem.EmptyState
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.FasoFilterChip
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.PrimaryButton
import org.fasolauncher.app.core.designsystem.SecondaryButton
import org.fasolauncher.app.core.designsystem.exposeTestTags
import org.fasolauncher.app.core.icons.IconPacks
import org.fasolauncher.app.core.icons.IconShape
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.core.wallpaper.WallpaperCatalog
import org.fasolauncher.app.core.wallpaper.WallpaperCollection
import org.fasolauncher.app.core.wallpaper.WallpaperRef
import org.fasolauncher.app.core.wallpaper.WallpaperTarget

/** Filtre de la galerie : null = tout ; MINE = images importées. */
private const val FILTER_ALL = "ALL"
private const val FILTER_MINE = "MINE"

/** F08 — Galerie : collections intégrées, archives (vide sans validation), images importées. */
@Composable
fun GalleryScreen(
    onOpen: (WallpaperRef) -> Unit,
    onImport: (android.net.Uri) -> Unit,
    importing: Boolean,
    refreshKey: Int,
    onDeleteImport: (String) -> Unit,
    onRotation: () -> Unit = {},
    onLive: () -> Unit = {},
) {
    val p = LocalFasoPalette.current
    val c = LocalContext.current.container
    var filter by rememberSaveable { mutableStateOf(FILTER_ALL) }
    var imported by remember { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(refreshKey) { imported = c.wallpapers.importedFiles() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) onImport(uri) }

    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().testTag("gallery")) {
        FasoTopBar(title = stringResource(R.string.gallery_title), subtitle = stringResource(R.string.gallery_subtitle))
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Sans icône : deux libellés courts tiennent côte à côte, sans couper de mot, à 320 dp.
            SecondaryButton(
                stringResource(R.string.live_title),
                onClick = onLive,
                modifier = Modifier.weight(1f).testTag("open_live"),
            )
            SecondaryButton(
                stringResource(R.string.rotation_short),
                onClick = onRotation,
                modifier = Modifier.weight(1f).testTag("open_rotation"),
            )
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp).testTag("gallery_filters"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FasoFilterChip(stringResource(R.string.gallery_all), filter == FILTER_ALL, { filter = FILTER_ALL }, Modifier.testTag("gallery_filter_all"))
            WallpaperCollection.entries.filter { it != WallpaperCollection.TELECHARGES || WallpaperCatalog.downloaded.isNotEmpty() }.forEach { col ->
                FasoFilterChip(stringResource(col.nameRes), filter == col.name, { filter = col.name }, Modifier.testTag("gallery_filter_${col.name}"))
            }
            FasoFilterChip(stringResource(R.string.gallery_mine), filter == FILTER_MINE, { filter = FILTER_MINE }, Modifier.testTag("gallery_filter_mine"))
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().testTag("gallery_grid"),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                SecondaryButton(
                    stringResource(R.string.gallery_import),
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    icon = FasoIcons.Upload,
                    enabled = !importing,
                    modifier = Modifier.fillMaxWidth().testTag("gallery_import"),
                )
            }
            when (filter) {
                FILTER_MINE -> {
                    if (imported.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyState(stringResource(R.string.gallery_mine_empty_title), stringResource(R.string.gallery_mine_empty_body), icon = FasoIcons.Image)
                        }
                    }
                    items(imported, key = { it }) { name ->
                        WallpaperTile(WallpaperRef.Imported(name), stringResource(R.string.wp_imported_name), illustration = false, onClick = { onOpen(WallpaperRef.Imported(name)) }) {
                            IconButton(onClick = { onDeleteImport(name) }, modifier = Modifier.size(48.dp)) {
                                Icon(FasoIcons.Trash, contentDescription = stringResource(R.string.gallery_delete_import), tint = Color.White)
                            }
                        }
                    }
                }
                WallpaperCollection.DOCUMENTAIRE.name -> item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        stringResource(R.string.gallery_doc_empty_title),
                        stringResource(R.string.gallery_doc_empty_body),
                        icon = FasoIcons.Bookmark,
                        modifier = Modifier.testTag("gallery_doc_empty"),
                    )
                }
                else -> {
                    val specs = if (filter == FILTER_ALL) WallpaperCatalog.all() else WallpaperCatalog.inCollection(WallpaperCollection.valueOf(filter))
                    items(specs, key = { it.id }) { spec ->
                        WallpaperTile(WallpaperRef.Builtin(spec.id), spec.name ?: stringResource(spec.nameRes), illustration = true, onClick = { onOpen(WallpaperRef.Builtin(spec.id)) })
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperTile(ref: WallpaperRef, name: String, illustration: Boolean, onClick: () -> Unit, action: (@Composable () -> Unit)? = null) {
    val p = LocalFasoPalette.current
    Box(
        Modifier
            .aspectRatio(0.6f)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, p.outline, RoundedCornerShape(16.dp))
            .clickable(onClickLabel = name, onClick = onClick)
            .semantics { contentDescription = name }
            .testTag("wp_" + ref.encode().replace(':', '_')),
    ) {
        WallpaperImage(ref, Modifier.fillMaxSize())
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))))
                .padding(8.dp),
        ) {
            Text(name, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (illustration) Text(stringResource(R.string.gallery_illustration), color = FasoColors.Gold, style = MaterialTheme.typography.labelSmall)
        }
        if (action != null) Box(Modifier.align(Alignment.TopEnd)) { action() }
    }
}

/** Aperçu plein écran avec simulation d'accueil, puis choix de l'écran visé et confirmation. */
@Composable
fun WallpaperPreviewScreen(
    ref: WallpaperRef,
    settings: LauncherSettings,
    busy: Boolean,
    onApply: (WallpaperTarget) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalFasoPalette.current
    var chooseTarget by remember { mutableStateOf(false) }
    val name = when (ref) {
        is WallpaperRef.Builtin -> WallpaperCatalog.byId(ref.id)?.let { it.name ?: stringResource(it.nameRes) }.orEmpty()
        is WallpaperRef.Imported -> stringResource(R.string.wp_imported_name)
    }
    Box(Modifier.fillMaxSize().background(Color.Black).testTag("wallpaper_preview")) {
        MiniHomePreview(
            wallpaper = ref,
            pack = IconPacks.byId(settings.iconPackId),
            shape = IconShape.byId(settings.iconShape),
            modifier = Modifier.fillMaxSize(),
            corner = 0.dp,
        )
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.45f))) {
                FasoTopBar(title = name, subtitle = stringResource(R.string.wp_preview_title), onBack = onBack)
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton(stringResource(R.string.action_cancel), onBack, modifier = Modifier.weight(1f).background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(16.dp)))
                PrimaryButton(stringResource(R.string.wp_apply), { chooseTarget = true }, loading = busy, modifier = Modifier.weight(1f).testTag("wp_apply"))
            }
        }
    }
    if (chooseTarget) {
        TargetDialog(
            onDismiss = { chooseTarget = false },
            onConfirm = {
                chooseTarget = false
                onApply(it)
            },
        )
    }
}

@Composable
private fun TargetDialog(onDismiss: () -> Unit, onConfirm: (WallpaperTarget) -> Unit) {
    val p = LocalFasoPalette.current
    var selected by remember { mutableIntStateOf(0) }
    val options = listOf(
        WallpaperTarget.HOME to R.string.wp_target_home,
        WallpaperTarget.LOCK to R.string.wp_target_lock,
        WallpaperTarget.BOTH to R.string.wp_target_both,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.exposeTestTags(),
        containerColor = p.surface,
        title = { Text(stringResource(R.string.wp_target_title), color = p.onBackground) },
        text = {
            Column {
                options.forEachIndexed { i, (target, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(selected = selected == i, role = Role.RadioButton, onClick = { selected = i })
                            .testTag("wp_target_${target.name}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == i, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = p.accent))
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(label), color = p.onBackground)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(options[selected].first) }, modifier = Modifier.testTag("wp_target_confirm")) {
                Text(stringResource(R.string.wp_apply), color = p.accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel), color = p.onBackground) } },
    )
}
