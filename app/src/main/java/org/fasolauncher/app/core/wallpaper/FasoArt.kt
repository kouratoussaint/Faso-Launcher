package org.fasolauncher.app.core.wallpaper

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Collection « Faso » : illustrations originales dessinées par le code (création Faso Launcher),
 * inspirées des maquettes du kit. Paysages, drapeau, étoile et architecture de terre ; aucune
 * personne représentée, aucun sceau ni emblème officiel.
 */
object FasoArt {
    private const val RED = 0xFFD91022.toInt()
    private const val RED_DARK = 0xFF9E0A16.toInt()
    private const val GREEN = 0xFF008C39.toInt()
    private const val GREEN_DARK = 0xFF00602A.toInt()
    private const val GOLD = 0xFFFCD116.toInt()
    private const val DEEP = 0xFF062C20.toInt()

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }

    private fun linear(x0: Float, y0: Float, x1: Float, y1: Float, colors: IntArray, stops: FloatArray? = null) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(x0, y0, x1, y1, colors, stops, Shader.TileMode.CLAMP) }

    private fun radial(cx: Float, cy: Float, r: Float, colors: IntArray, stops: FloatArray? = null) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = RadialGradient(cx, cy, r, colors, stops, Shader.TileMode.CLAMP) }

    /** Étoile à cinq branches. */
    fun star(c: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val p = Path()
        for (i in 0 until 10) {
            val rr = if (i % 2 == 0) r else r * 0.4f
            val a = -PI / 2 + i * PI / 5
            val x = cx + (rr * cos(a)).toFloat()
            val y = cy + (rr * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        c.drawPath(p, paint)
    }

    /** Étoile dorée en relief : halo, dégradé, liseré. */
    private fun goldStar(c: Canvas, cx: Float, cy: Float, r: Float) {
        c.drawCircle(cx, cy, r * 2.2f, radial(cx, cy, r * 2.2f, intArrayOf(0x66FFE27A, 0x00FFE27A)))
        star(c, cx, cy + r * 0.06f, r, fill(0x66000000))
        star(c, cx, cy, r, linear(cx, cy - r, cx, cy + r, intArrayOf(0xFFFFF3B0.toInt(), GOLD, 0xFFE0A100.toInt())))
    }

    // --------------------------------------------------------------------------------- paysage

    /** Paysage au couchant (maquette 04) : ciel, soleil, falaises, mosquée de terre, baobab, ruban et pagne. */
    fun landscape(c: Canvas, w: Int, h: Int) {
        val fw = w.toFloat()
        val fh = h.toFloat()
        val horizon = fh * 0.56f
        // Ciel : vert profond en haut (lisibilité de l'horloge), couchant doré vers l'horizon.
        c.drawRect(
            0f, 0f, fw, horizon + 2,
            linear(
                0f, 0f, 0f, horizon,
                intArrayOf(DEEP, 0xFF0E3B2B.toInt(), 0xFF6B4A2A.toInt(), 0xFFD9822B.toInt(), 0xFFF6B748.toInt(), 0xFFFFE3A0.toInt()),
                floatArrayOf(0f, 0.22f, 0.45f, 0.72f, 0.9f, 1f),
            ),
        )
        // Soleil et halo.
        val sx = fw * 0.42f
        val sy = horizon - fh * 0.045f
        c.drawCircle(sx, sy, fw * 0.32f, radial(sx, sy, fw * 0.32f, intArrayOf(0x80FFE7A0.toInt(), 0x30FFC864, 0x00FFC864)))
        c.drawCircle(sx, sy, fw * 0.055f, radial(sx, sy, fw * 0.055f, intArrayOf(0xFFFFFBE6.toInt(), 0xFFFFE9A8.toInt(), 0xFFFFD36A.toInt())))
        // Silhouette lointaine (ville et arbres) dans la brume.
        val haze = Path().apply {
            moveTo(0f, horizon)
            var x = 0f
            val r = Random(11)
            while (x < fw) {
                val bw = fw * (0.02f + r.nextFloat() * 0.035f)
                lineTo(x, horizon - fh * (0.006f + r.nextFloat() * 0.016f))
                lineTo(x + bw, horizon - fh * (0.006f + r.nextFloat() * 0.016f))
                x += bw
            }
            lineTo(fw, horizon); close()
        }
        c.drawPath(haze, fill(0x55A0623A))
        cliffs(c, fw, fh, horizon)
        // Savane.
        c.drawRect(0f, horizon, fw, fh, linear(0f, horizon, 0f, fh * 0.72f, intArrayOf(0xFF8E8A3E.toInt(), 0xFF55702E.toInt(), 0xFF2F5326.toInt())))
        val r = Random(5)
        repeat(26) {
            val x = r.nextFloat() * fw
            val y = horizon + r.nextFloat() * fh * 0.09f
            val s = fw * (0.006f + r.nextFloat() * 0.012f) * (1 + (y - horizon) / (fh * 0.1f))
            c.drawOval(x - s * 1.4f, y - s, x + s * 1.4f, y + s * 0.4f, fill(if (it % 3 == 0) 0xFF2B4A22.toInt() else 0xFF3C5F2A.toInt()))
        }
        mosque(c, fw * 0.62f, horizon + fh * 0.075f, fw * 0.36f)
        baobab(c, fw * 0.17f, horizon + fh * 0.11f, fw * 0.5f)
        ribbon(c, fw, fh)
        // Zone basse unie : les icônes y restent lisibles.
        c.drawRect(0f, fh * 0.80f, fw, fh, linear(0f, fh * 0.78f, 0f, fh, intArrayOf(0x00062C20, DEEP, 0xFF041F17.toInt())))
    }

    private fun cliffs(c: Canvas, w: Float, h: Float, horizon: Float) {
        val p = Path().apply {
            moveTo(w * 0.58f, horizon)
            lineTo(w * 0.66f, horizon - h * 0.05f)
            lineTo(w * 0.70f, horizon - h * 0.085f)
            lineTo(w * 0.80f, horizon - h * 0.09f)
            lineTo(w * 0.84f, horizon - h * 0.11f)
            lineTo(w * 0.95f, horizon - h * 0.105f)
            lineTo(w * 1.0f, horizon - h * 0.08f)
            lineTo(w, horizon)
            close()
        }
        c.drawPath(p, linear(0f, horizon - h * 0.11f, 0f, horizon, intArrayOf(0xFFB0773F.toInt(), 0xFF8A5A33.toInt(), 0xFF5E4A2A.toInt())))
        // Arêtes éclairées par le couchant.
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66FFD08A; style = Paint.Style.STROKE; strokeWidth = w * 0.004f }
        c.drawLine(w * 0.70f, horizon - h * 0.085f, w * 0.80f, horizon - h * 0.09f, edge)
        c.drawLine(w * 0.84f, horizon - h * 0.11f, w * 0.95f, horizon - h * 0.105f, edge)
    }

    /** Mosquée de terre d'inspiration soudano-sahélienne : tours coniques, pinacles et bois saillants. */
    private fun mosque(c: Canvas, cx: Float, base: Float, width: Float) {
        val light = linear(cx - width / 2, 0f, cx + width / 2, 0f, intArrayOf(0xFFF0C27A.toInt(), 0xFFD9A35C.toInt(), 0xFFA8743A.toInt()))
        val beams = fill(0xFF5A3418.toInt())
        val unit = width / 40f
        // Corps.
        val bodyTop = base - unit * 9
        c.drawRect(cx - width / 2, bodyTop, cx + width / 2, base, light)
        // Pinacles le long du toit.
        var x = cx - width / 2 + unit
        while (x < cx + width / 2 - unit) {
            val p = Path().apply { moveTo(x - unit * 0.7f, bodyTop); lineTo(x, bodyTop - unit * 2.2f); lineTo(x + unit * 0.7f, bodyTop); close() }
            c.drawPath(p, light)
            x += unit * 2.6f
        }
        // Tours : centrale haute, deux latérales.
        fun tower(tx: Float, tw: Float, th: Float) {
            val top = bodyTop - th
            val p = Path().apply {
                moveTo(tx - tw / 2, bodyTop + unit)
                lineTo(tx - tw * 0.28f, top + unit * 2)
                quadTo(tx, top - unit * 1.5f, tx + tw * 0.28f, top + unit * 2)
                lineTo(tx + tw / 2, bodyTop + unit)
                close()
            }
            c.drawPath(p, light)
            c.drawCircle(tx, top - unit * 0.2f, unit * 0.7f, fill(0xFFFFE9B0.toInt()))
            // Bois saillants (torons), en quinconce.
            var y = top + unit * 3.5f
            var row = 0
            while (y < bodyTop) {
                val half = tw / 2 - (tw * 0.22f) * (1 - (y - top) / (bodyTop - top))
                var bx = tx - half + unit * (if (row % 2 == 0) 0.8f else 1.8f)
                while (bx < tx + half - unit * 0.5f) {
                    c.drawRect(bx - unit * 0.18f, y - unit * 0.18f, bx + unit * 0.18f, y + unit * 0.5f, beams)
                    bx += unit * 2.2f
                }
                y += unit * 2.6f
                row++
            }
        }
        tower(cx - unit * 4, unit * 10, unit * 20)
        tower(cx + unit * 12, unit * 7, unit * 11)
        tower(cx - unit * 16, unit * 6, unit * 8)
        // Bois saillants du corps et ombre portée.
        var bx = cx - width / 2 + unit * 1.5f
        while (bx < cx + width / 2) {
            c.drawRect(bx - unit * 0.18f, bodyTop + unit * 3, bx + unit * 0.18f, bodyTop + unit * 3.7f, beams)
            bx += unit * 3f
        }
        c.drawRect(cx - width / 2, base - unit * 1.2f, cx + width / 2, base, fill(0x33000000))
        c.drawRect(cx + width * 0.05f, bodyTop + unit * 4, cx + width * 0.13f, base, fill(0xFF6E4524.toInt()))
    }

    /** Baobab : tronc épais en dégradé, branches noueuses, feuillage en touffes. */
    private fun baobab(c: Canvas, x: Float, base: Float, size: Float) {
        val trunkTop = base - size * 0.36f
        // Tronc du baobab : très large, renflé, qui s'affine à peine vers la couronne.
        val trunk = Path().apply {
            moveTo(x - size * 0.15f, base)
            cubicTo(x - size * 0.17f, base - size * 0.16f, x - size * 0.13f, trunkTop + size * 0.08f, x - size * 0.08f, trunkTop)
            lineTo(x + size * 0.085f, trunkTop)
            cubicTo(x + size * 0.14f, trunkTop + size * 0.09f, x + size * 0.18f, base - size * 0.16f, x + size * 0.16f, base)
            close()
        }
        c.drawPath(trunk, linear(x - size * 0.16f, 0f, x + size * 0.16f, 0f, intArrayOf(0xFF6B4A33.toInt(), 0xFF9A7350.toInt(), 0xFF7A5A3E.toInt(), 0xFF4A3222.toInt())))
        // Rides verticales de l'écorce.
        val bark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x40000000; style = Paint.Style.STROKE; strokeWidth = size * 0.006f }
        for (k in -2..2) c.drawLine(x + k * size * 0.04f, base - size * 0.02f, x + k * size * 0.028f, trunkTop + size * 0.04f, bark)
        val branch = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5A3D2A.toInt(); style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val leaves = intArrayOf(0xFF2E5A22.toInt(), 0xFF3E7429.toInt(), 0xFF4F8A31.toInt())
        val r = Random(3)
        val tips = mutableListOf<Pair<Float, Float>>()
        for (i in 0 until 7) {
            val a = (-PI / 2 + (i - 3) * 0.38).toFloat()
            val len = size * (0.17f + r.nextFloat() * 0.09f)
            val ex = x + cos(a) * len * 1.25f
            val ey = trunkTop + sin(a) * len * 0.7f
            branch.strokeWidth = size * 0.03f
            val p = Path().apply { moveTo(x + cos(a) * size * 0.06f, trunkTop + size * 0.02f); quadTo(x + cos(a) * len * 0.55f, trunkTop - len * 0.1f, ex, ey) }
            c.drawPath(p, branch)
            tips += ex to ey
        }
        for ((tx, ty) in tips) {
            repeat(4) {
                val rr = size * (0.035f + r.nextFloat() * 0.035f)
                c.drawCircle(tx + (r.nextFloat() - 0.5f) * size * 0.12f, ty + (r.nextFloat() - 0.5f) * size * 0.06f, rr, fill(leaves[r.nextInt(leaves.size)]))
            }
        }
        // Lumière du couchant sur le feuillage.
        for ((tx, ty) in tips.take(4)) c.drawCircle(tx + size * 0.02f, ty - size * 0.03f, size * 0.035f, fill(0x4DFFD36A))
    }

    /** Ruban aux couleurs du drapeau, étoile dorée et pan de pagne tissé (Faso Dan Fani). */
    private fun ribbon(c: Canvas, w: Float, h: Float) {
        fun band(y0: Float, y1: Float, thickness: Float, top: Int, bottom: Int) {
            val p = Path().apply {
                moveTo(-w * 0.05f, y0)
                cubicTo(w * 0.3f, y0 - h * 0.06f, w * 0.6f, y1 + h * 0.05f, w * 1.05f, y1)
                lineTo(w * 1.05f, y1 + thickness)
                cubicTo(w * 0.6f, y1 + h * 0.05f + thickness, w * 0.3f, y0 - h * 0.06f + thickness, -w * 0.05f, y0 + thickness)
                close()
            }
            c.drawPath(p, linear(0f, y1, 0f, y0 + thickness, intArrayOf(top, bottom)))
        }
        val t = h * 0.035f
        band(h * 0.735f, h * 0.64f, t, RED, RED_DARK)
        band(h * 0.735f + t, h * 0.64f + t, t * 1.1f, GREEN, GREEN_DARK)
        // Liseré or.
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFCD116.toInt(); style = Paint.Style.STROKE; strokeWidth = h * 0.003f }
        val edge = Path().apply { moveTo(-w * 0.05f, h * 0.735f); cubicTo(w * 0.3f, h * 0.675f, w * 0.6f, h * 0.69f, w * 1.05f, h * 0.64f) }
        c.drawPath(edge, gold)
        goldStar(c, w * 0.46f, h * 0.705f, h * 0.026f)
        // Pan de pagne en bas à droite.
        val cloth = Path().apply {
            moveTo(w * 0.55f, h * 0.80f)
            cubicTo(w * 0.7f, h * 0.74f, w * 0.85f, h * 0.70f, w * 1.05f, h * 0.66f)
            lineTo(w * 1.05f, h * 0.82f)
            close()
        }
        c.save()
        c.clipPath(cloth)
        weave(c, w * 0.5f, h * 0.6f, w * 1.1f, h * 0.85f, w * 0.06f)
        c.restore()
        c.drawPath(cloth, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFCD116.toInt(); style = Paint.Style.STROKE; strokeWidth = h * 0.003f })
    }

    /** Motif tissé : losanges imbriqués rouge, or, vert et noir. */
    private fun weave(c: Canvas, left: Float, top: Float, right: Float, bottom: Float, s: Float) {
        c.drawRect(left, top, right, bottom, fill(0xFF5A0A10.toInt()))
        val colors = intArrayOf(RED, GOLD, GREEN, 0xFF1A1A1A.toInt())
        var j = 0
        var y = top
        while (y < bottom + s) {
            var x = left + if (j % 2 == 0) 0f else s / 2
            var i = 0
            while (x < right + s) {
                val p = Path().apply { moveTo(x, y - s * 0.45f); lineTo(x + s * 0.45f, y); lineTo(x, y + s * 0.45f); lineTo(x - s * 0.45f, y); close() }
                c.drawPath(p, fill(colors[(i + j) % colors.size]))
                val q = Path().apply { moveTo(x, y - s * 0.18f); lineTo(x + s * 0.18f, y); lineTo(x, y + s * 0.18f); lineTo(x - s * 0.18f, y); close() }
                c.drawPath(q, fill(0xFFF7F1E3.toInt()))
                x += s
                i++
            }
            y += s / 2
            j++
        }
    }

    // --------------------------------------------------------------------------------- drapeau

    /** Drapeau du Burkina Faso flottant au vent, éclairé par des rayons dorés. */
    fun flagInWind(c: Canvas, w: Int, h: Int) {
        val fw = w.toFloat()
        val fh = h.toFloat()
        c.drawRect(0f, 0f, fw, fh, linear(0f, 0f, 0f, fh, intArrayOf(0xFF041F17.toInt(), DEEP, 0xFF0B3D2E.toInt(), 0xFF041F17.toInt())))
        // Rayons.
        val cx = fw * 0.5f
        val cy = fh * 0.38f
        val ray = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 24) {
            val a1 = (2 * PI * i / 24).toFloat()
            val a2 = (2 * PI * (i + 0.5) / 24).toFloat()
            ray.color = if (i % 2 == 0) 0x1AFCD116 else 0x0DFCD116
            val p = Path().apply { moveTo(cx, cy); lineTo(cx + fh * cos(a1), cy + fh * sin(a1)); lineTo(cx + fh * cos(a2), cy + fh * sin(a2)); close() }
            c.drawPath(p, ray)
        }
        // Drapeau ondulé : deux bandes et étoile, ombré selon l'ondulation.
        val left = fw * 0.08f
        val right = fw * 0.92f
        val top = fh * 0.28f
        val flagH = (right - left) * 0.62f
        val steps = 40
        val amp = flagH * 0.07f
        fun yAt(t: Float) = amp * sin(t * 2.2f * PI.toFloat() + 0.6f) * t
        for (k in 0 until steps) {
            val t0 = k / steps.toFloat()
            val t1 = (k + 1) / steps.toFloat()
            val x0 = left + (right - left) * t0
            val x1 = left + (right - left) * t1 + 1
            val shade = 0.82f + 0.18f * cos(t0 * 2.2f * PI.toFloat() + 0.6f)
            fun tone(color: Int): Int {
                val r = ((color shr 16 and 0xFF) * shade).toInt().coerceIn(0, 255)
                val g = ((color shr 8 and 0xFF) * shade).toInt().coerceIn(0, 255)
                val b = ((color and 0xFF) * shade).toInt().coerceIn(0, 255)
                return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
            val redP = Path().apply { moveTo(x0, top + yAt(t0)); lineTo(x1, top + yAt(t1)); lineTo(x1, top + flagH / 2 + yAt(t1)); lineTo(x0, top + flagH / 2 + yAt(t0)); close() }
            c.drawPath(redP, fill(tone(RED)))
            val greenP = Path().apply { moveTo(x0, top + flagH / 2 + yAt(t0)); lineTo(x1, top + flagH / 2 + yAt(t1)); lineTo(x1, top + flagH + yAt(t1)); lineTo(x0, top + flagH + yAt(t0)); close() }
            c.drawPath(greenP, fill(tone(GREEN)))
        }
        // Mât.
        c.drawRect(left - fw * 0.02f, top - fh * 0.02f, left, fh * 0.92f, linear(left - fw * 0.02f, 0f, left, 0f, intArrayOf(0xFFE8D7A8.toInt(), 0xFF9C8A5A.toInt())))
        c.drawCircle(left - fw * 0.01f, top - fh * 0.025f, fw * 0.018f, fill(GOLD))
        val sxT = 0.5f
        star(c, left + (right - left) * sxT, top + flagH / 2 + yAt(sxT), flagH * 0.17f, fill(GOLD))
        // Sol et reflet.
        c.drawRect(0f, fh * 0.82f, fw, fh, linear(0f, fh * 0.8f, 0f, fh, intArrayOf(0x00041F17, 0xFF041F17.toInt())))
    }

    // --------------------------------------------------------------------------------- étoile

    /** Étoile dorée rayonnante sur vert profond, bandes rouge et verte en bas. */
    fun radiantStar(c: Canvas, w: Int, h: Int) {
        val fw = w.toFloat()
        val fh = h.toFloat()
        c.drawRect(0f, 0f, fw, fh, radial(fw / 2, fh * 0.4f, fh * 0.75f, intArrayOf(0xFF0E4A34.toInt(), DEEP, 0xFF031812.toInt())))
        val cx = fw / 2
        val cy = fh * 0.4f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 36) {
            val a = (2 * PI * i / 36).toFloat()
            val a2 = a + (PI / 72).toFloat()
            p.shader = LinearGradient(cx, cy, cx + fh * 0.7f * cos(a), cy + fh * 0.7f * sin(a), 0x66FCD116, 0x00FCD116, Shader.TileMode.CLAMP)
            val path = Path().apply { moveTo(cx, cy); lineTo(cx + fh * cos(a), cy + fh * sin(a)); lineTo(cx + fh * cos(a2), cy + fh * sin(a2)); close() }
            c.drawPath(path, p)
        }
        goldStar(c, cx, cy, fw * 0.2f)
        val band = fh * 0.05f
        c.drawRect(0f, fh * 0.86f, fw, fh * 0.86f + band, fill(RED))
        c.drawRect(0f, fh * 0.86f + band, fw, fh, fill(GREEN))
        c.drawRect(0f, fh * 0.86f - fh * 0.004f, fw, fh * 0.86f, fill(GOLD))
    }

    // --------------------------------------------------------------------------------- nuit

    /** Mosquée de terre sous un ciel étoilé et un croissant de lune. */
    fun mosqueNight(c: Canvas, w: Int, h: Int) {
        val fw = w.toFloat()
        val fh = h.toFloat()
        val horizon = fh * 0.7f
        c.drawRect(0f, 0f, fw, fh, linear(0f, 0f, 0f, horizon, intArrayOf(0xFF030B1E.toInt(), 0xFF0A2340.toInt(), 0xFF1E4E5A.toInt())))
        val r = Random(9)
        val starP = fill(0xFFF7F1E3.toInt())
        repeat(140) {
            starP.alpha = 90 + r.nextInt(165)
            c.drawCircle(r.nextFloat() * fw, r.nextFloat() * horizon * 0.85f, fw * (0.0015f + r.nextFloat() * 0.003f), starP)
        }
        // Croissant.
        val mx = fw * 0.76f
        val my = fh * 0.2f
        val mr = fw * 0.07f
        c.drawCircle(mx, my, mr * 2.4f, radial(mx, my, mr * 2.4f, intArrayOf(0x40FFF3C4, 0x00FFF3C4)))
        val crescent = Path().apply { addCircle(mx, my, mr, Path.Direction.CW) }
        crescent.op(Path().apply { addCircle(mx + mr * 0.45f, my - mr * 0.15f, mr * 0.9f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
        c.drawPath(crescent, fill(0xFFFFF3C4.toInt()))
        // Dunes lointaines.
        val dune = Path().apply {
            moveTo(0f, horizon); quadTo(fw * 0.25f, horizon - fh * 0.04f, fw * 0.5f, horizon - fh * 0.01f)
            quadTo(fw * 0.8f, horizon - fh * 0.05f, fw, horizon - fh * 0.015f); lineTo(fw, horizon); close()
        }
        c.drawPath(dune, fill(0xFF1A2A33.toInt()))
        mosque(c, fw * 0.5f, horizon, fw * 0.7f)
        // Voile nocturne progressif sur l'édifice (aucune bordure nette).
        c.drawRect(0f, fh * 0.3f, fw, horizon, linear(0f, fh * 0.3f, 0f, horizon, intArrayOf(0x30030B1E, 0x8C030B1E.toInt())))
        c.drawRect(0f, horizon - 1, fw, fh, linear(0f, horizon, 0f, fh, intArrayOf(0xFF3A3022.toInt(), 0xFF1E170E.toInt(), 0xFF0E0A06.toInt())))
        // Lueur de la lune sur le sable.
        c.drawOval(fw * 0.2f, horizon + fh * 0.01f, fw * 1.1f, horizon + fh * 0.09f, radial(fw * 0.65f, horizon + fh * 0.05f, fw * 0.45f, intArrayOf(0x26FFF3C4, 0x00FFF3C4)))
    }
}
