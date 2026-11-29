package org.fasolauncher.app.feature.customization

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import org.fasolauncher.app.container
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.SpaceGrotesk
import org.fasolauncher.app.core.icons.GlyphKind
import org.fasolauncher.app.core.icons.IconPack
import org.fasolauncher.app.core.icons.IconShape
import org.fasolauncher.app.core.icons.PackGlyphIcon
import org.fasolauncher.app.core.wallpaper.WallpaperRef

/** Miniature d'un fond (rendue hors du fil principal, mise en cache). */
@Composable
fun rememberWallpaperThumb(ref: WallpaperRef?, widthPx: Int, heightPx: Int): ImageBitmap? {
    val thumbs = LocalContext.current.container.thumbnails
    val initial = remember(ref, widthPx, heightPx) { ref?.let { thumbs.peek(it, widthPx, heightPx) } }
    val bmp by produceState(initial, ref, widthPx, heightPx) {
        if (value == null && ref != null) value = thumbs.get(ref, widthPx, heightPx)
    }
    return bmp
}

/** Image de fond remplissant son conteneur (repli : dégradé vert profond). */
@Composable
fun WallpaperImage(ref: WallpaperRef?, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val w = with(density) { maxWidth.roundToPx() }.coerceIn(1, 720)
        val h = with(density) { maxHeight.roundToPx() }.coerceIn(1, 1440)
        val bmp = rememberWallpaperThumb(ref, w, h)
        if (bmp != null) {
            Image(bmp, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Box(Modifier.fillMaxSize().background(FasoColors.DeepGreen))
        }
    }
}

private val SAMPLE_DOCK = listOf(GlyphKind.PHONE, GlyphKind.MESSAGES, GlyphKind.CAMERA, GlyphKind.BROWSER, GlyphKind.SETTINGS)

/**
 * Aperçu d'accueil : fond, heure réelle et dock avec le pack d'icônes (glyphes d'exemple).
 * Ce n'est pas une capture : l'accueil réel reste celui de l'appareil.
 */
@Composable
fun MiniHomePreview(
    wallpaper: WallpaperRef?,
    pack: IconPack?,
    shape: IconShape,
    modifier: Modifier = Modifier,
    corner: Dp = 18.dp,
) {
    val time = remember { LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) }
    BoxWithConstraints(modifier.clip(RoundedCornerShape(corner))) {
        WallpaperImage(wallpaper, Modifier.fillMaxSize())
        val width = maxWidth
        val iconSize = (width / 6.5f).coerceAtMost(44.dp)
        Column(Modifier.fillMaxSize().padding(width / 14), verticalArrangement = Arrangement.SpaceBetween) {
            Text(
                time,
                color = Color.White,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = SpaceGrotesk,
                    fontSize = (width.value / 5.5f).sp,
                    lineHeight = (width.value / 5f).sp,
                    shadow = Shadow(Color.Black.copy(alpha = 0.6f), blurRadius = 8f),
                ),
            )
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(corner)).background(Color.Black.copy(alpha = 0.3f)).padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SAMPLE_DOCK.forEach { g ->
                    if (pack != null) {
                        PackGlyphIcon(pack, shape, g, iconSize)
                    } else {
                        Box(Modifier.padding(2.dp).clip(RoundedCornerShape(iconSize / 3)).background(Color.White.copy(alpha = 0.85f)).padding(iconSize / 2))
                    }
                }
            }
        }
    }
}
