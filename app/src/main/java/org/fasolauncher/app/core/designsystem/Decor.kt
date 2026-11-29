package org.fasolauncher.app.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Motifs décoratifs originaux, dessinés en code (aucune image générée ni photographie) :
 * ruban aux couleurs rouge/vert/or, bande géométrique inspirée du tissage Faso Dan Fani.
 * Conformément au design system, ils restent limités aux écrans de configuration et galeries.
 */

/** Étoile pleine à cinq branches. */
fun DrawScope.drawStar(center: Offset, outer: Float, color: Color, inner: Float = outer * 0.42f) {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI / 2 + i * PI / 5
        val x = center.x + r * cos(a).toFloat()
        val y = center.y + r * sin(a).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

/** Ruban ondulé rouge / vert avec étoile or (bandeau supérieur). */
@Composable
fun FlagRibbon(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val red = Path().apply {
            moveTo(w * 0.35f, h * 0.95f)
            cubicTo(w * 0.55f, h * 0.55f, w * 0.75f, h * 0.35f, w, h * 0.05f)
            lineTo(w, h * 0.45f)
            cubicTo(w * 0.8f, h * 0.6f, w * 0.6f, h * 0.75f, w * 0.35f, h * 0.95f)
            close()
        }
        val green = Path().apply {
            moveTo(w * 0.35f, h * 0.95f)
            cubicTo(w * 0.6f, h * 0.75f, w * 0.8f, h * 0.6f, w, h * 0.45f)
            lineTo(w, h * 0.85f)
            cubicTo(w * 0.8f, h * 0.9f, w * 0.6f, h * 0.95f, w * 0.35f, h * 0.95f)
            close()
        }
        drawPath(red, Brush.horizontalGradient(listOf(FasoColors.Red.copy(alpha = 0f), FasoColors.Red), startX = w * 0.35f, endX = w))
        drawPath(green, Brush.horizontalGradient(listOf(FasoColors.Green.copy(alpha = 0f), FasoColors.Green), startX = w * 0.35f, endX = w))
        drawStar(Offset(w * 0.82f, h * 0.42f), h * 0.16f, FasoColors.Gold)
    }
}

/**
 * Bande géométrique inspirée du Faso Dan Fani : losanges concentriques alternés rouge/or/vert
 * sur fond sombre, séparés par des rayures fines.
 */
@Composable
fun DanFaniBand(modifier: Modifier = Modifier, alpha: Float = 1f) {
    Canvas(modifier) { drawDanFani(alpha) }
}

fun DrawScope.drawDanFani(alpha: Float = 1f) {
    val h = size.height
    val cell = h
    val colors = listOf(FasoColors.Red, FasoColors.Gold, FasoColors.Green, FasoColors.Ivory)
    clipRect {
        drawRect(FasoColors.Black.copy(alpha = alpha))
        var x = 0f
        var i = 0
        while (x < size.width + cell) {
            val cx = x + cell / 2
            val cy = h / 2
            for (ring in 0 until 4) {
                val r = cell / 2 * (1f - ring * 0.22f)
                val p = Path().apply {
                    moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close()
                }
                drawPath(p, colors[(ring + i) % colors.size].copy(alpha = alpha))
            }
            drawLine(FasoColors.Gold.copy(alpha = alpha * 0.8f), Offset(x, 0f), Offset(x, h), strokeWidth = 2f)
            x += cell
            i++
        }
        drawLine(FasoColors.Gold.copy(alpha = alpha), Offset(0f, 1f), Offset(size.width, 1f), strokeWidth = 3f)
        drawLine(FasoColors.Gold.copy(alpha = alpha), Offset(0f, h - 1f), Offset(size.width, h - 1f), strokeWidth = 3f)
    }
}

/** Séparateur décoratif : trait rouge, étoile or, trait vert. */
@Composable
fun StarDivider(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cy = size.height / 2
        val gap = size.height
        drawLine(FasoColors.Red, Offset(size.width * 0.1f, cy), Offset(size.width / 2 - gap, cy), strokeWidth = 6f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(FasoColors.Green, Offset(size.width / 2 + gap, cy), Offset(size.width * 0.9f, cy), strokeWidth = 6f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawStar(Offset(size.width / 2, cy), size.height * 0.5f, FasoColors.Gold)
    }
}

/** Horizon de savane stylisé (soleil couchant, baobab, ondulations) — illustration originale. */
@Composable
fun SavannaHorizon(modifier: Modifier = Modifier) {
    Canvas(modifier) { drawSavanna() }
}

fun DrawScope.drawSavanna() {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0x00062C20), Color(0xFFB8591A).copy(alpha = 0.55f), Color(0xFFFFB13B).copy(alpha = 0.75f)), startY = 0f, endY = h * 0.75f))
    drawCircle(Color(0xFFFFD36A), radius = h * 0.13f, center = Offset(w * 0.42f, h * 0.62f))
    val ground = Path().apply {
        moveTo(0f, h * 0.72f)
        cubicTo(w * 0.3f, h * 0.62f, w * 0.6f, h * 0.8f, w, h * 0.68f)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(ground, FasoColors.DeepGreen)
    // Baobab : tronc épais et branches en éventail.
    val tx = w * 0.78f
    val base = h * 0.74f
    val trunk = Path().apply {
        moveTo(tx - w * 0.035f, base)
        cubicTo(tx - w * 0.03f, base - h * 0.15f, tx - w * 0.02f, base - h * 0.25f, tx - w * 0.015f, base - h * 0.3f)
        lineTo(tx + w * 0.015f, base - h * 0.3f)
        cubicTo(tx + w * 0.02f, base - h * 0.25f, tx + w * 0.03f, base - h * 0.15f, tx + w * 0.035f, base)
        close()
    }
    drawPath(trunk, Color(0xFF1B140D))
    val crown = Stroke(width = w * 0.006f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    for (k in -3..3) {
        val endX = tx + k * w * 0.025f
        val endY = base - h * 0.42f + kotlin.math.abs(k) * h * 0.03f
        drawLine(Color(0xFF1B140D), Offset(tx, base - h * 0.28f), Offset(endX, endY), strokeWidth = crown.width, cap = crown.cap)
        drawLine(Color(0xFF1B140D), Offset(endX, endY), Offset(endX + (if (k < 0) -1 else 1) * w * 0.012f, endY - h * 0.04f), strokeWidth = crown.width * 0.7f, cap = crown.cap)
    }
}
