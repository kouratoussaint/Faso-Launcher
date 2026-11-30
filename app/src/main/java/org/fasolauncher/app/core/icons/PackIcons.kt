package org.fasolauncher.app.core.icons

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import org.fasolauncher.app.core.designsystem.reliefTile
import org.fasolauncher.app.core.designsystem.FasoIcons

fun GlyphKind.vector(): ImageVector = when (this) {
    GlyphKind.PHONE -> FasoIcons.Phone
    GlyphKind.MESSAGES -> FasoIcons.Message
    GlyphKind.CAMERA -> FasoIcons.Camera
    GlyphKind.BROWSER -> FasoIcons.Globe
    GlyphKind.SETTINGS -> FasoIcons.Settings
    GlyphKind.GALLERY -> FasoIcons.Image
    GlyphKind.CONTACTS -> FasoIcons.Person
    GlyphKind.CALENDAR -> FasoIcons.Calendar
    GlyphKind.CLOCK -> FasoIcons.Clock
    GlyphKind.CALCULATOR -> FasoIcons.Calculator
    GlyphKind.EMAIL -> FasoIcons.Mail
    GlyphKind.MAPS -> FasoIcons.MapPin
    GlyphKind.MUSIC -> FasoIcons.Music
    GlyphKind.FILES -> FasoIcons.Folder
    GlyphKind.STORE -> FasoIcons.Bag
}

fun IconShape.toShape(): Shape = if (this == IconShape.CIRCLE) CircleShape else RoundedCornerShape(cornerPercent)

/** Cadre d'un pack : dégradé, liseré et forme choisie. */
@Composable
fun PackFrame(pack: IconPack, shape: IconShape, size: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val s = shape.toShape()
    // Relief des maquettes : dégradé, reflet, liseré lumineux et ombre portée.
    Box(
        modifier
            .size(size)
            .reliefTile(Color(pack.backgroundTop), Color(pack.backgroundBottom), Color(pack.border), s, elevation = size / 9, borderWidth = size / 30),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Glyphe d'un pack (utilisé aussi pour les aperçus de thèmes et de packs). */
@Composable
fun PackGlyphIcon(pack: IconPack, shape: IconShape, glyph: GlyphKind, size: Dp, modifier: Modifier = Modifier) {
    PackFrame(pack, shape, size, modifier) {
        Icon(glyph.vector(), contentDescription = null, tint = Color(pack.glyph), modifier = Modifier.size(size * 0.56f))
    }
}
