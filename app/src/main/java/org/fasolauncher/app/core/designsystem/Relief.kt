package org.fasolauncher.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Relief de la charte (maquettes du kit) : dégradés, reflet brillant, liseré lumineux et ombre
 * portée. Tout est dessiné par Compose (aucune image), à coût constant, sans flou coûteux : le rendu
 * reste fluide sur les téléphones d'entrée de gamme.
 */

fun Color.lighten(t: Float): Color = lerp(this, Color.White, t)
fun Color.darken(t: Float): Color = lerp(this, Color.Black, t)

/** Or des chiffres et des titres : du clair au profond, comme l'horloge des maquettes. */
val GoldBrush = Brush.verticalGradient(listOf(Color(0xFFFFF1B8), Color(0xFFFFD34D), Color(0xFFE0A100), Color(0xFFB57A00)))

/** Reflet brillant sur la moitié haute (verre bombé). */
fun Modifier.gloss(strength: Float = 0.32f): Modifier = drawWithContent {
    drawContent()
    drawRect(
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = strength),
            0.5f to Color.White.copy(alpha = strength * 0.18f),
            0.52f to Color.Transparent,
        ),
        size = Size(size.width, size.height * 0.56f),
    )
}

/**
 * Tuile en relief (icônes d'applications et des réglages) : dégradé de la couleur, reflet,
 * liseré plus clair en haut et ombre portée.
 */
fun Modifier.reliefTile(top: Color, bottom: Color, border: Color, shape: Shape, elevation: Dp, borderWidth: Dp = 1.5.dp): Modifier = this
    .shadow(elevation, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
    .clip(shape)
    .background(Brush.verticalGradient(listOf(top.lighten(0.14f), top, bottom, bottom.darken(0.18f))))
    .gloss()
    .border(borderWidth, Brush.verticalGradient(listOf(border.lighten(0.45f), border, border.darken(0.35f))), shape)

/** Tuile d'icône colorée des réglages (maquette 12). */
@Composable
fun ReliefIconTile(color: Color, size: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(size * 0.28f)
    Box(
        modifier.size(size).reliefTile(color.lighten(0.1f), color.darken(0.22f), color.lighten(0.2f), shape, elevation = 4.dp, borderWidth = 1.dp),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Panneau vitré : fond translucide en dégradé, liseré or dégradé et ombre douce (horloge, dock,
 * cartes). Sans flou en temps réel, pour rester léger.
 */
fun Modifier.glassPanel(shape: Shape, tint: Color = Color(0xFF062C20), alpha: Float = 0.72f, gold: Boolean = true, elevation: Dp = 10.dp): Modifier = this
    .shadow(elevation, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black.copy(alpha = 0.6f))
    .clip(shape)
    .background(Brush.verticalGradient(listOf(tint.lighten(0.08f).copy(alpha = alpha), tint.copy(alpha = alpha), tint.darken(0.25f).copy(alpha = alpha + (1 - alpha) * 0.3f))))
    .gloss(0.10f)
    .border(
        if (gold) 1.5.dp else 1.dp,
        if (gold) {
            Brush.verticalGradient(listOf(Color(0xFFFFE08A), Color(0xFFD4A437), Color(0x80D4A437)))
        } else {
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.08f)))
        },
        shape,
    )

/** Carte des écrans de réglages : surface en léger dégradé, liseré clair et ombre. */
fun Modifier.reliefCard(palette: FasoPalette, shape: Shape, elevation: Dp = 6.dp): Modifier = this
    .shadow(elevation, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.7f else 0.25f))
    .clip(shape)
    .background(
        Brush.verticalGradient(
            if (palette.isDark) listOf(palette.surface.lighten(0.07f), palette.surface, palette.surface.darken(0.12f))
            else listOf(Color.White, palette.surface, palette.surfaceVariant.lighten(0.3f)),
        ),
    )
    .border(
        1.dp,
        Brush.verticalGradient(
            if (palette.isDark) listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.03f))
            else listOf(Color.White, palette.outline.copy(alpha = 0.25f)),
        ),
        shape,
    )
