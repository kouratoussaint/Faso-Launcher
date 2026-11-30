package org.fasolauncher.app.feature.packs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.fasolauncher.app.R
import org.fasolauncher.app.container
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.PrimaryButton
import org.fasolauncher.app.core.designsystem.SecondaryButton
import org.fasolauncher.app.core.icons.GlyphKind
import org.fasolauncher.app.core.icons.IconPacks
import org.fasolauncher.app.core.icons.IconShape
import org.fasolauncher.app.core.icons.PackGlyphIcon
import org.fasolauncher.app.core.packs.PackEntry
import org.fasolauncher.app.core.packs.PackError
import org.fasolauncher.app.core.packs.PackException
import org.fasolauncher.app.core.packs.PackValidator
import org.fasolauncher.app.core.prefs.LauncherSettings
import org.fasolauncher.app.core.sound.UiSound
import org.fasolauncher.app.core.wallpaper.WallpaperCatalog

private val SAMPLE = listOf(GlyphKind.PHONE, GlyphKind.MESSAGES, GlyphKind.CAMERA, GlyphKind.BROWSER, GlyphKind.SETTINGS)

@Composable
private fun errorText(error: PackError): String = stringResource(
    when (error) {
        PackError.NETWORK -> R.string.packs_error_network
        PackError.SERVICE -> R.string.packs_error_service
        PackError.INVALID -> R.string.packs_error_invalid
        PackError.INTEGRITY -> R.string.packs_error_integrity
        PackError.CONTRAST -> R.string.packs_error_contrast
    },
)

/** Packs à télécharger : aucune requête avant l'appui explicite sur « Afficher les packs ». */
@Composable
fun PacksScreen(settings: LauncherSettings, onApply: (String) -> Unit, onBack: () -> Unit, onOpenGallery: () -> Unit = {}) {
    val p = LocalFasoPalette.current
    val c = LocalContext.current.container
    val scope = rememberCoroutineScope()
    val versions by c.packs.versions.collectAsStateWithLifecycle()
    var entries by remember { mutableStateOf<List<PackEntry>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<PackError?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    val installedMsg = R.string.packs_installed_msg
    val resources = LocalResources.current
    val shape = IconShape.byId(settings.iconShape)

    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("packs_screen")) {
        FasoTopBar(title = stringResource(R.string.packs_title), subtitle = stringResource(R.string.packs_subtitle), onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.packs_explain), style = MaterialTheme.typography.bodyMedium, color = p.onBackground)
            Text(stringResource(R.string.packs_privacy), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
            PrimaryButton(
                if (loading) stringResource(R.string.packs_loading) else stringResource(R.string.packs_load),
                onClick = {
                    if (loading) return@PrimaryButton
                    loading = true
                    error = null
                    scope.launch {
                        try {
                            entries = c.packs.fetchIndex()
                        } catch (e: PackException) {
                            error = e.error
                        }
                        loading = false
                    }
                },
                icon = FasoIcons.Download,
                modifier = Modifier.fillMaxWidth().testTag("packs_load"),
            )
            if (loading) CircularProgressIndicator(Modifier.size(28.dp).align(Alignment.CenterHorizontally), color = p.accent)
            error?.let { Text(errorText(it), color = p.danger, modifier = Modifier.testTag("packs_error")) }
            info?.let { Text(it, color = p.accent, modifier = Modifier.testTag("packs_info")) }
            entries?.let { list ->
                if (list.isEmpty()) Text(stringResource(R.string.packs_empty), color = p.onSurfaceMuted)
                list.forEach { entry ->
                    val installedVersion = versions[entry.id]
                    val installedPack = IconPacks.downloaded[entry.id]
                    val isWallpapers = entry.type == PackValidator.TYPE_WALLPAPERS
                    val recipes = WallpaperCatalog.downloaded.values.filter { it.packId == entry.id }.sortedBy { it.id }
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.surface).padding(14.dp).testTag("pack_entry_${entry.id}"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(entry.name, style = MaterialTheme.typography.titleMedium, color = p.onBackground)
                        Text(
                            stringResource(if (isWallpapers) R.string.packs_type_wallpapers else R.string.packs_type_icons),
                            style = MaterialTheme.typography.labelMedium,
                            color = p.accent,
                        )
                        if (entry.description.isNotBlank()) Text(entry.description, style = MaterialTheme.typography.bodyMedium, color = p.onSurfaceMuted)
                        Text(
                            stringResource(R.string.packs_by, entry.author.ifBlank { "—" }, entry.version, entry.license.ifBlank { "—" }),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.onSurfaceMuted,
                        )
                        if (isWallpapers && recipes.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                recipes.take(4).forEach { spec ->
                                    Canvas(
                                        Modifier.width(52.dp).aspectRatio(0.56f).clip(RoundedCornerShape(10.dp))
                                            .semantics { contentDescription = spec.name.orEmpty() },
                                    ) {
                                        drawIntoCanvas { spec.render(it.nativeCanvas, size.width.toInt(), size.height.toInt()) }
                                    }
                                }
                            }
                        }
                        if (installedPack != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SAMPLE.forEach { g -> PackGlyphIcon(installedPack, shape, g, 36.dp) }
                            }
                        }
                        when {
                            busyId == entry.id -> CircularProgressIndicator(Modifier.size(24.dp), color = p.accent)
                            installedVersion == null || installedVersion < entry.version -> SecondaryButton(
                                stringResource(if (installedVersion == null) R.string.packs_install else R.string.packs_update),
                                onClick = {
                                    busyId = entry.id
                                    error = null
                                    scope.launch {
                                        try {
                                            val name = c.packs.install(entry)
                                            info = resources.getString(installedMsg, name)
                                            c.sounds.play(UiSound.SUCCESS)
                                        } catch (e: PackException) {
                                            error = e.error
                                        }
                                        busyId = null
                                    }
                                },
                                icon = FasoIcons.Download,
                                modifier = Modifier.fillMaxWidth().testTag("pack_install_${entry.id}"),
                            )
                            // Boutons empilés : libellés entiers sur petit écran et en grande police.
                            isWallpapers -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SecondaryButton(
                                    stringResource(R.string.packs_open_gallery),
                                    onClick = onOpenGallery,
                                    icon = FasoIcons.Image,
                                    modifier = Modifier.fillMaxWidth().testTag("pack_gallery_${entry.id}"),
                                )
                                SecondaryButton(
                                    stringResource(R.string.packs_delete),
                                    onClick = {
                                        scope.launch {
                                            c.packs.remove(entry.id)
                                            info = resources.getString(R.string.packs_removed)
                                        }
                                    },
                                    icon = FasoIcons.Trash,
                                    modifier = Modifier.fillMaxWidth().testTag("pack_remove_${entry.id}"),
                                )
                            }
                            settings.iconPackId == entry.id -> Text(stringResource(R.string.packs_in_use), color = p.accent, modifier = Modifier.testTag("pack_in_use_${entry.id}"))
                            else -> SecondaryButton(
                                stringResource(R.string.packs_apply),
                                onClick = { onApply(entry.id) },
                                icon = FasoIcons.Check,
                                modifier = Modifier.fillMaxWidth().testTag("pack_apply_${entry.id}"),
                            )
                        }
                    }
                }
            }
        }
    }
}
