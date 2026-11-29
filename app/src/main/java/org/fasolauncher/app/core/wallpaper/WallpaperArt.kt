package org.fasolauncher.app.core.wallpaper

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Illustrations originales dessinées en code (aucune image externe). Les motifs s'inspirent du
 * tissage Faso Dan Fani, de paysages de savane et de façades peintes, sans représenter de lieu,
 * de monument ou de personne réels. Rendu déterministe (graine fixe), à n'importe quelle taille.
 */
object WallpaperArt {
    private const val RED = 0xFFD91022.toInt()
    private const val GREEN = 0xFF008C39.toInt()
    private const val GOLD = 0xFFFFC400.toInt()
    private const val DEEP = 0xFF062C20.toInt()
    private const val BLACK = 0xFF101411.toInt()
    private const val IVORY = 0xFFF8F5ED.toInt()
    private const val PRESTIGE = 0xFFD4A437.toInt()

    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun vertical(c: Canvas, w: Int, h: Int, vararg colors: Int) {
        val p = Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), colors, null, Shader.TileMode.CLAMP) }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
    }

    private fun star(c: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        val path = Path()
        for (i in 0 until 10) {
            val rr = if (i % 2 == 0) r else r * 0.42f
            val a = -PI / 2 + i * PI / 5
            val x = cx + rr * cos(a).toFloat()
            val y = cy + rr * sin(a).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        c.drawPath(path, paint(color))
    }

    private fun diamond(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, p: Paint) {
        val path = Path().apply {
            moveTo(cx, cy - ry); lineTo(cx + rx, cy); lineTo(cx, cy + ry); lineTo(cx - rx, cy); close()
        }
        c.drawPath(path, p)
    }

    // ------------------------------------------------------------------ Abstrait

    fun flagWaves(c: Canvas, w: Int, h: Int) {
        vertical(c, w, h, 0xFF0A3B2A.toInt(), DEEP, 0xFF041A13.toInt())
        val fw = w.toFloat()
        val fh = h.toFloat()
        fun band(top: Float, thickness: Float, color: Int, amp: Float, phase: Float) {
            val path = Path()
            path.moveTo(0f, top)
            var x = 0f
            while (x <= fw) {
                path.lineTo(x, top + amp * sin((x / fw) * 2 * PI + phase).toFloat())
                x += fw / 48
            }
            x = fw
            while (x >= 0f) {
                path.lineTo(x, top + thickness + amp * sin((x / fw) * 2 * PI + phase + 0.6).toFloat())
                x -= fw / 48
            }
            path.close()
            c.drawPath(path, paint(color))
        }
        band(fh * 0.30f, fh * 0.16f, RED, fh * 0.04f, 0f)
        band(fh * 0.46f, fh * 0.16f, GREEN, fh * 0.04f, 0.6f)
        band(fh * 0.455f, fh * 0.012f, GOLD, fh * 0.04f, 0.3f)
        star(c, fw * 0.5f, fh * 0.46f, min(fw, fh) * 0.09f, GOLD)
    }

    fun goldLines(c: Canvas, w: Int, h: Int) {
        vertical(c, w, h, DEEP, 0xFF041A13.toInt(), BLACK)
        val p = paint(PRESTIGE).apply { style = Paint.Style.STROKE; strokeWidth = max(1.5f, w / 360f); alpha = 150 }
        val step = w / 9f
        var x = -h.toFloat()
        while (x < w + h) {
            c.drawLine(x, h.toFloat(), x + h * 0.6f, 0f, p)
            x += step
        }
        val glow = Paint().apply {
            shader = RadialGradient(w * 0.75f, h * 0.2f, w * 0.7f, intArrayOf(0x55FFC400, 0x00FFC400), null, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glow)
    }

    fun sunburst(c: Canvas, w: Int, h: Int) {
        vertical(c, w, h, DEEP, BLACK)
        val cx = w / 2f
        val cy = h * 0.42f
        val r = max(w, h) * 1.2f
        val rays = 24
        for (i in 0 until rays) {
            val a0 = i * 2 * PI / rays
            val a1 = a0 + PI / rays
            val path = Path().apply {
                moveTo(cx, cy)
                lineTo(cx + r * cos(a0).toFloat(), cy + r * sin(a0).toFloat())
                lineTo(cx + r * cos(a1).toFloat(), cy + r * sin(a1).toFloat())
                close()
            }
            c.drawPath(path, paint(if (i % 2 == 0) RED else GREEN).apply { alpha = 170 })
        }
        c.drawCircle(cx, cy, min(w, h) * 0.17f, paint(DEEP))
        star(c, cx, cy, min(w, h) * 0.13f, GOLD)
    }

    fun ivory(c: Canvas, w: Int, h: Int) {
        vertical(c, w, h, IVORY, 0xFFEFE8D6.toInt())
        val p = paint(GREEN).apply { style = Paint.Style.STROKE; strokeWidth = w / 120f; alpha = 60 }
        for (k in 0 until 7) {
            val path = Path()
            val top = h * (0.55f + k * 0.06f)
            path.moveTo(0f, top)
            path.cubicTo(w * 0.3f, top - h * 0.08f, w * 0.6f, top + h * 0.06f, w.toFloat(), top - h * 0.03f)
            p.color = if (k % 3 == 0) GOLD else if (k % 3 == 1) GREEN else RED
            p.alpha = 70
            c.drawPath(path, p)
        }
        star(c, w * 0.82f, h * 0.16f, min(w, h) * 0.05f, 0x99FFC400.toInt())
    }

    // ------------------------------------------------------------------ Culture (tissage)

    fun diamonds(c: Canvas, w: Int, h: Int) {
        c.drawColor(BLACK)
        val cell = w / 5f
        val colors = intArrayOf(RED, GOLD, GREEN, IVORY)
        var row = 0
        var y = 0f
        while (y < h + cell) {
            val offset = if (row % 2 == 0) 0f else cell / 2
            var x = -cell + offset
            var i = row
            while (x < w + cell) {
                for (ring in 0 until 4) {
                    val rr = cell / 2 * (1f - ring * 0.22f)
                    diamond(c, x + cell / 2, y + cell / 2, rr, rr, paint(colors[(ring + i) % colors.size]))
                }
                x += cell
                i++
            }
            // Fils de trame or entre les rangées.
            c.drawRect(0f, y + cell - cell * 0.03f, w.toFloat(), y + cell + cell * 0.03f, paint(GOLD).apply { alpha = 200 })
            y += cell
            row++
        }
        vignette(c, w, h)
    }

    fun stripes(c: Canvas, w: Int, h: Int) {
        val rnd = Random(7)
        val palette = intArrayOf(RED, BLACK, GOLD, GREEN, IVORY, RED, BLACK)
        c.drawColor(BLACK)
        var x = 0
        while (x < w) {
            val sw = (w * (0.015f + rnd.nextFloat() * 0.07f)).toInt().coerceAtLeast(1)
            c.drawRect(x.toFloat(), 0f, (x + sw).toFloat(), h.toFloat(), Paint().apply { color = palette[rnd.nextInt(palette.size)] })
            x += sw
        }
        // Fines lignes horizontales de tissage.
        val weft = paint(BLACK).apply { alpha = 40 }
        var y = 0f
        while (y < h) {
            c.drawRect(0f, y, w.toFloat(), y + h / 400f, weft)
            y += h / 120f
        }
        vignette(c, w, h)
    }

    fun chevrons(c: Canvas, w: Int, h: Int) {
        c.drawColor(0xFF2A0B0E.toInt())
        val rowH = h / 14f
        val colors = intArrayOf(RED, GOLD, IVORY, GREEN, BLACK)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = rowH * 0.32f; strokeJoin = Paint.Join.MITER }
        for (r in 0..14) {
            val y = r * rowH
            val path = Path()
            val tooth = w / 8f
            path.moveTo(-tooth, y)
            var x = -tooth
            var up = true
            while (x <= w + tooth) {
                x += tooth / 2
                path.lineTo(x, if (up) y - rowH * 0.35f else y + rowH * 0.35f)
                up = !up
            }
            p.color = colors[r % colors.size]
            c.drawPath(path, p)
        }
        vignette(c, w, h)
    }

    fun checker(c: Canvas, w: Int, h: Int) {
        val cell = w / 10f
        val colors = intArrayOf(RED, BLACK, GOLD, BLACK, GREEN, BLACK, IVORY, BLACK)
        var y = 0f
        var r = 0
        while (y < h) {
            var x = 0f
            var k = r
            while (x < w) {
                c.drawRect(x, y, x + cell, y + cell, paint(colors[k % colors.size]))
                if (k % 2 == 0) diamond(c, x + cell / 2, y + cell / 2, cell * 0.22f, cell * 0.22f, paint(BLACK).apply { alpha = 120 })
                x += cell
                k++
            }
            y += cell
            r++
        }
        vignette(c, w, h)
    }

    // ------------------------------------------------------------------ Patrimoine (motifs muraux, greniers)

    fun facade(c: Canvas, w: Int, h: Int, night: Boolean) {
        val wall = if (night) 0xFF1E1410.toInt() else 0xFFB5582F.toInt()
        val light = if (night) IVORY else IVORY
        val dark = if (night) 0xFF5A2A1A.toInt() else BLACK
        c.drawColor(wall)
        val bandH = h / 9f
        for (b in 0 until 9) {
            val top = b * bandH
            when (b % 3) {
                0 -> { // Triangles alternés
                    val n = 8
                    val tw = w / n.toFloat()
                    for (i in 0 until n) {
                        val path = Path().apply {
                            moveTo(i * tw, top + bandH); lineTo(i * tw + tw / 2, top + bandH * 0.15f); lineTo((i + 1) * tw, top + bandH); close()
                        }
                        c.drawPath(path, paint(if (i % 2 == 0) dark else light))
                    }
                }
                1 -> { // Bande unie et filets
                    c.drawRect(0f, top + bandH * 0.35f, w.toFloat(), top + bandH * 0.65f, paint(dark))
                    c.drawRect(0f, top + bandH * 0.28f, w.toFloat(), top + bandH * 0.32f, paint(light))
                    c.drawRect(0f, top + bandH * 0.68f, w.toFloat(), top + bandH * 0.72f, paint(light))
                }
                else -> { // Losanges pointés
                    val n = 6
                    val dw = w / n.toFloat()
                    for (i in 0 until n) diamond(c, i * dw + dw / 2, top + bandH / 2, dw * 0.38f, bandH * 0.38f, paint(if (i % 2 == 0) light else dark))
                }
            }
        }
        // Grain d'enduit.
        val rnd = Random(3)
        val grain = paint(BLACK).apply { alpha = 18 }
        repeat((w * h / 900).coerceAtMost(6000)) {
            c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h, max(1f, w / 600f), grain)
        }
    }

    fun granaries(c: Canvas, w: Int, h: Int) {
        vertical(c, w, h, 0xFF2B1B3A.toInt(), 0xFFB8591A.toInt(), 0xFFFFB13B.toInt())
        c.drawCircle(w * 0.7f, h * 0.55f, min(w, h) * 0.12f, paint(0xFFFFD36A.toInt()))
        val ground = Path().apply {
            moveTo(0f, h * 0.7f); cubicTo(w * 0.3f, h * 0.66f, w * 0.7f, h * 0.74f, w.toFloat(), h * 0.69f)
            lineTo(w.toFloat(), h.toFloat()); lineTo(0f, h.toFloat()); close()
        }
        c.drawPath(ground, paint(0xFF1A120C.toInt()))
        // Greniers stylisés : corps arrondi et toit conique.
        val sil = paint(0xFF1A120C.toInt())
        listOf(0.18f to 1.0f, 0.34f to 0.8f, 0.52f to 1.1f).forEach { (fx, s) ->
            val cx = w * fx
            val baseY = h * 0.71f
            val bw = w * 0.11f * s
            val bh = h * 0.09f * s
            c.drawRoundRect(cx - bw / 2, baseY - bh, cx + bw / 2, baseY, bw * 0.4f, bw * 0.4f, sil)
            val roof = Path().apply {
                moveTo(cx - bw * 0.7f, baseY - bh + bh * 0.1f); lineTo(cx, baseY - bh * 2.1f); lineTo(cx + bw * 0.7f, baseY - bh + bh * 0.1f); close()
            }
            c.drawPath(roof, sil)
        }
        val stars = paint(IVORY).apply { alpha = 160 }
        val rnd = Random(11)
        repeat(40) { c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.35f, max(1f, w / 500f), stars) }
    }

    // ------------------------------------------------------------------ Nature

    enum class Sky { DAWN, DUSK, NIGHT }

    fun savanna(c: Canvas, w: Int, h: Int, sky: Sky) {
        when (sky) {
            Sky.DAWN -> vertical(c, w, h, 0xFF1D3B5C.toInt(), 0xFFE58A4A.toInt(), 0xFFFFD27A.toInt())
            Sky.DUSK -> vertical(c, w, h, 0xFF3B1E4A.toInt(), 0xFFC2452D.toInt(), 0xFFF3A33B.toInt())
            Sky.NIGHT -> vertical(c, w, h, 0xFF040B14.toInt(), 0xFF0B2A3A.toInt(), 0xFF173E3A.toInt())
        }
        if (sky == Sky.NIGHT) {
            val rnd = Random(5)
            val sp = paint(IVORY)
            repeat(140) {
                sp.alpha = 80 + rnd.nextInt(170)
                c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.6f, max(1f, w / 700f) * (1 + rnd.nextFloat()), sp)
            }
            c.drawCircle(w * 0.78f, h * 0.18f, min(w, h) * 0.06f, paint(0xFFF3EBD3.toInt()))
        } else {
            val sunY = if (sky == Sky.DAWN) h * 0.6f else h * 0.58f
            val glow = Paint().apply {
                shader = RadialGradient(w * 0.38f, sunY, min(w, h) * 0.5f, intArrayOf(0x88FFE9A8.toInt(), 0x00FFE9A8), null, Shader.TileMode.CLAMP)
            }
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glow)
            c.drawCircle(w * 0.38f, sunY, min(w, h) * 0.09f, paint(0xFFFFE08A.toInt()))
        }
        val groundColor = if (sky == Sky.NIGHT) 0xFF07140F.toInt() else 0xFF1A140D.toInt()
        val ground = Path().apply {
            moveTo(0f, h * 0.68f); cubicTo(w * 0.35f, h * 0.62f, w * 0.65f, h * 0.74f, w.toFloat(), h * 0.66f)
            lineTo(w.toFloat(), h.toFloat()); lineTo(0f, h.toFloat()); close()
        }
        c.drawPath(ground, paint(groundColor))
        baobab(c, w * 0.72f, h * 0.70f, min(w, h) * 0.62f, groundColor)
        acacia(c, w * 0.18f, h * 0.67f, min(w, h) * 0.32f, groundColor)
    }

    /** Silhouette de baobab : tronc large et couronne de branches courtes. */
    private fun baobab(c: Canvas, x: Float, base: Float, size: Float, color: Int) {
        val p = paint(color)
        val trunk = Path().apply {
            moveTo(x - size * 0.09f, base)
            cubicTo(x - size * 0.08f, base - size * 0.3f, x - size * 0.06f, base - size * 0.5f, x - size * 0.04f, base - size * 0.58f)
            lineTo(x + size * 0.04f, base - size * 0.58f)
            cubicTo(x + size * 0.06f, base - size * 0.5f, x + size * 0.08f, base - size * 0.3f, x + size * 0.09f, base)
            close()
        }
        c.drawPath(trunk, p)
        val branch = paint(color).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeWidth = size * 0.022f }
        for (k in -4..4) {
            val ex = x + k * size * 0.06f
            val ey = base - size * 0.78f + kotlin.math.abs(k) * size * 0.035f
            c.drawLine(x + k * size * 0.008f, base - size * 0.55f, ex, ey, branch)
            branch.strokeWidth = size * 0.012f
            c.drawLine(ex, ey, ex + (if (k < 0) -1 else 1) * size * 0.03f, ey - size * 0.05f, branch)
            c.drawLine(ex, ey, ex + (if (k < 0) 1 else -1) * size * 0.01f, ey - size * 0.06f, branch)
            branch.strokeWidth = size * 0.022f
        }
    }

    /** Silhouette d'acacia : tronc fin et houppier aplati. */
    private fun acacia(c: Canvas, x: Float, base: Float, size: Float, color: Int) {
        val p = paint(color)
        val stroke = paint(color).apply { style = Paint.Style.STROKE; strokeWidth = size * 0.03f; strokeCap = Paint.Cap.ROUND }
        c.drawLine(x, base, x + size * 0.05f, base - size * 0.5f, stroke)
        c.drawLine(x + size * 0.03f, base - size * 0.3f, x - size * 0.15f, base - size * 0.5f, stroke)
        c.drawOval(x - size * 0.45f, base - size * 0.68f, x + size * 0.5f, base - size * 0.48f, p)
    }

    fun dunes(c: Canvas, w: Int, h: Int) {
        vertical(c, w, h, 0xFF8EC5E8.toInt(), 0xFFF6E3B4.toInt())
        val layers = listOf(0xFFE9B872.toInt(), 0xFFD99A52.toInt(), 0xFFC07A3A.toInt(), 0xFF9A5A28.toInt())
        layers.forEachIndexed { i, col ->
            val top = h * (0.5f + i * 0.12f)
            val path = Path().apply {
                moveTo(0f, top)
                cubicTo(w * 0.25f, top - h * 0.08f, w * 0.55f, top + h * 0.05f, w.toFloat(), top - h * 0.04f)
                lineTo(w.toFloat(), h.toFloat()); lineTo(0f, h.toFloat()); close()
            }
            c.drawPath(path, paint(col))
        }
        c.drawCircle(w * 0.2f, h * 0.18f, min(w, h) * 0.07f, paint(0xFFFFF4D0.toInt()))
    }

    private fun vignette(c: Canvas, w: Int, h: Int) {
        val p = Paint().apply {
            shader = RadialGradient(w / 2f, h / 2f, max(w, h) * 0.75f, intArrayOf(0x00000000, 0x99000000.toInt()), floatArrayOf(0.55f, 1f), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
    }
}
