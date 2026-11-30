package org.fasolauncher.app.feature.customization

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.withFrameMillis
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.fasolauncher.app.R
import org.fasolauncher.app.container
import org.fasolauncher.app.core.designsystem.CardShape
import org.fasolauncher.app.core.designsystem.FasoIcons
import org.fasolauncher.app.core.designsystem.FasoTopBar
import org.fasolauncher.app.core.designsystem.LocalFasoPalette
import org.fasolauncher.app.core.designsystem.LocalReduceMotion
import org.fasolauncher.app.core.designsystem.PrimaryButton
import org.fasolauncher.app.core.livewallpaper.LivePolicy
import org.fasolauncher.app.core.livewallpaper.LiveRenderer
import org.fasolauncher.app.core.livewallpaper.LiveScene

/** Fonds animés : aperçu animé des scènes, puis confirmation dans l'écran système. */
@Composable
fun LiveWallpaperScreen(onBack: () -> Unit, onMessage: (Int) -> Unit) {
    val p = LocalFasoPalette.current
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    val reduce = LocalReduceMotion.current
    val current by c.liveWallpaper.scene.collectAsStateWithLifecycle(initialValue = null)
    var active by remember { mutableStateOf(c.liveWallpaper.isActive()) }
    LifecycleResumeEffect(Unit) {
        active = c.liveWallpaper.isActive()
        onPauseOrDispose { }
    }
    // Horloge partagée des aperçus (20 images/s), arrêtée si les animations sont réduites.
    val time by produceState(0L, reduce) {
        if (!reduce) {
            while (true) {
                withFrameMillis { value = it }
                delay(LivePolicy.FRAME_MS)
            }
        }
    }

    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding().testTag("live_wallpapers")) {
        FasoTopBar(title = stringResource(R.string.live_title), subtitle = stringResource(R.string.live_subtitle), onBack = onBack)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(R.string.live_note), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
            }
            items(LiveScene.entries, key = { it.id }) { scene ->
                val inUse = active && current == scene
                Row(
                    Modifier.fillMaxWidth().clip(CardShape).background(p.surface)
                        .border(if (inUse) 2.dp else 1.dp, if (inUse) p.accent else p.outline, CardShape)
                        .padding(12.dp).testTag("live_${scene.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val renderer = remember { LiveRenderer() }
                    val label = stringResource(scene.nameRes)
                    Canvas(
                        Modifier.width(96.dp).aspectRatio(0.56f).clip(RoundedCornerShape(14.dp)).semantics { contentDescription = label },
                    ) {
                        drawIntoCanvas { renderer.draw(scene, it.nativeCanvas, size.width.toInt(), size.height.toInt(), time, 0.5f) }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(label, style = MaterialTheme.typography.titleMedium, color = p.onBackground)
                        Text(stringResource(scene.descriptionRes), style = MaterialTheme.typography.bodySmall, color = p.onSurfaceMuted)
                        if (inUse) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 40.dp)) {
                                Icon(FasoIcons.Check, null, tint = p.secondary)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.live_in_use), style = MaterialTheme.typography.labelLarge, color = p.onBackground)
                            }
                        } else {
                            PrimaryButton(
                                stringResource(R.string.live_use),
                                onClick = {
                                    scope.launch {
                                        c.liveWallpaper.setScene(scene)
                                        if (active) {
                                            onMessage(R.string.live_updated)
                                        } else {
                                            val opened = runCatching { context.startActivity(c.liveWallpaper.previewIntent()) }.isSuccess ||
                                                runCatching { context.startActivity(c.liveWallpaper.chooserIntent()) }.isSuccess
                                            if (!opened) onMessage(R.string.live_unavailable)
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("live_use_${scene.id}"),
                            )
                        }
                    }
                }
            }
        }
    }
}
