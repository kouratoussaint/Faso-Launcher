package org.fasolauncher.app.feature.home

import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.fasolauncher.app.R
import org.fasolauncher.app.container
import org.fasolauncher.app.core.designsystem.pressScale
import org.fasolauncher.app.core.icons.IconPacks
import org.fasolauncher.app.core.icons.PackFrame
import org.fasolauncher.app.core.icons.PackGlyphIcon
import org.fasolauncher.app.core.model.AppKey
import org.fasolauncher.app.core.theme.LocalGlyphMapping
import org.fasolauncher.app.core.theme.LocalIconStyle

/** Charge l'icône native d'une application à la taille utile (cache mémoire borné). */
@Composable
fun rememberAppIcon(key: AppKey, size: Dp): ImageBitmap? {
    val icons = LocalContext.current.container.icons
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val initial = remember(key, sizePx) { icons.peek(key, sizePx) }
    val icon by produceState(initial, key, sizePx) {
        if (value == null) value = icons.load(key, sizePx)
    }
    return icon
}

/** Icône seule (avec repli neutre pendant le chargement). */
@Composable
fun AppIconImage(key: AppKey, size: Dp, modifier: Modifier = Modifier) {
    val icon = rememberAppIcon(key, size)
    if (icon != null) {
        Image(icon, contentDescription = null, modifier = modifier.size(size))
    } else {
        Box(modifier.size(size).clip(RoundedCornerShape(size / 4)).background(Color.White.copy(alpha = 0.18f)))
    }
}

/**
 * Icône d'application selon le pack choisi : glyphe original pour les catégories reconnues
 * (téléphone, messages…), sinon icône native présentée dans le cadre du pack. Pack « système » :
 * icône native seule.
 */
@Composable
fun ThemedAppIcon(key: AppKey, size: Dp, modifier: Modifier = Modifier) {
    val style = LocalIconStyle.current
    val pack = IconPacks.byId(style.packId)
    if (pack == null) {
        AppIconImage(key, size, modifier)
        return
    }
    val glyph = LocalGlyphMapping.current[key.packageName]
    if (glyph != null) {
        PackGlyphIcon(pack, style.shape, glyph, size, modifier)
    } else {
        PackFrame(pack, style.shape, size, modifier) { AppIconImage(key, size * 0.7f) }
    }
}

/** Rectangle à l'écran d'un composant, pour l'animation d'ouverture et sourceBounds. */
class BoundsHolder {
    var coordinates: LayoutCoordinates? = null
    fun screenRect(view: android.view.View): Rect? {
        val c = coordinates?.takeIf { it.isAttached } ?: return null
        val b = c.boundsInWindow()
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        return Rect(b.left.toInt() + loc[0], b.top.toInt() + loc[1], b.right.toInt() + loc[0], b.bottom.toInt() + loc[1])
    }
}

/**
 * Tuile d'application : icône + libellé. Toucher = ouvrir ; appui long = options.
 * Le libellé est l'étiquette d'accessibilité (TalkBack).
 */
@Composable
fun AppTile(
    key: AppKey,
    label: String,
    onClick: (Rect?) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 52.dp,
    showLabel: Boolean = true,
    labelColor: Color = Color.White,
    labelShadow: Boolean = true,
    iconContent: (@Composable () -> Unit)? = null,
) {
    val view = LocalView.current
    val holder = remember { BoundsHolder() }
    val optionsLabel = stringResource(R.string.app_menu_info)
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .pressScale(interaction)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(),
                role = Role.Button,
                onClickLabel = label,
                onLongClickLabel = optionsLabel,
                onClick = { onClick(holder.screenRect(view)) },
                onLongClick = onLongClick,
            )
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Box(Modifier.onGloballyPositioned { holder.coordinates = it }) {
            if (iconContent != null) iconContent() else ThemedAppIcon(key, iconSize)
        }
        if (showLabel) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    shadow = if (labelShadow) Shadow(Color.Black.copy(alpha = 0.75f), blurRadius = 6f) else null,
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
