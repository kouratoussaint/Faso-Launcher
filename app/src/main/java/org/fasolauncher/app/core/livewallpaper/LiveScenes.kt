package org.fasolauncher.app.core.livewallpaper

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.annotation.StringRes
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import org.fasolauncher.app.R

/** Scènes animées originales, dessinées par le code (aucune image, aucune ressource tierce). */
enum class LiveScene(val id: String, @StringRes val nameRes: Int, @StringRes val descriptionRes: Int) {
    NUIT("nuit_etoilee", R.string.live_scene_nuit, R.string.live_scene_nuit_desc),
    DUNES("dunes_crepuscule", R.string.live_scene_dunes, R.string.live_scene_dunes_desc),
    TISSAGE("tissage", R.string.live_scene_tissage, R.string.live_scene_tissage_desc),
    ;

    companion object {
        fun byId(id: String?): LiveScene = entries.firstOrNull { it.id == id } ?: NUIT
    }
}

/** Quand animer et à quel rythme : l'économie d'énergie passe avant le mouvement. */
object LivePolicy {
    /** 20 images par seconde : mouvement lent et fluide, coût très faible. */
    const val FRAME_MS = 50L

    /**
     * Vrai seulement si le fond est visible, que l'économiseur de batterie est inactif et que
     * l'utilisateur n'a pas demandé de réduire les animations. Sinon une image fixe est dessinée.
     */
    fun animate(visible: Boolean, powerSave: Boolean, reduceMotion: Boolean): Boolean =
        visible && !powerSave && !reduceMotion
}

/**
 * Dessin des scènes sur un [Canvas] Android (service de fond animé et aperçus Compose).
 * Aucune allocation par image : peintures, chemin et dégradés sont réutilisés.
 */
class LiveRenderer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private var gradient: LinearGradient? = null
    private var gradientKey = ""

    /** Étoiles : x, y, taille, phase, vitesse (valeurs normalisées, tirage fixe). */
    private val stars = FloatArray(STARS * 5).also { a ->
        val r = Random(7)
        for (i in 0 until STARS) {
            a[i * 5] = r.nextFloat()
            a[i * 5 + 1] = r.nextFloat() * 0.72f
            a[i * 5 + 2] = 0.6f + r.nextFloat() * 1.6f
            a[i * 5 + 3] = r.nextFloat() * (2 * PI).toFloat()
            a[i * 5 + 4] = 0.4f + r.nextFloat() * 1.2f
        }
    }

    /**
     * @param timeMs temps de l'animation (0 pour l'image fixe)
     * @param offset défilement horizontal des pages de l'accueil, de 0 à 1 (parallaxe)
     */
    fun draw(scene: LiveScene, canvas: Canvas, width: Int, height: Int, timeMs: Long, offset: Float) {
        if (width <= 0 || height <= 0) return
        val t = (timeMs % 3_600_000L) / 1000f
        when (scene) {
            LiveScene.NUIT -> night(canvas, width.toFloat(), height.toFloat(), t, offset)
            LiveScene.DUNES -> dunes(canvas, width.toFloat(), height.toFloat(), t, offset)
            LiveScene.TISSAGE -> weave(canvas, width.toFloat(), height.toFloat(), t, offset)
        }
    }

    private fun sky(canvas: Canvas, key: String, w: Float, h: Float, colors: IntArray, stops: FloatArray) {
        val k = "$key:$w:$h"
        if (k != gradientKey) {
            gradient = LinearGradient(0f, 0f, 0f, h, colors, stops, Shader.TileMode.CLAMP)
            gradientKey = k
        }
        paint.style = Paint.Style.FILL
        paint.shader = gradient
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    private fun night(canvas: Canvas, w: Float, h: Float, t: Float, offset: Float) {
        sky(canvas, "nuit", w, h, intArrayOf(0xFF030B1E.toInt(), 0xFF07203A.toInt(), 0xFF0B3D2E.toInt()), floatArrayOf(0f, 0.55f, 1f))
        val unit = w / 400f
        for (i in 0 until STARS) {
            val x = ((stars[i * 5] * 1.2f - offset * 0.2f) % 1f + 1f) % 1f * w
            val y = stars[i * 5 + 1] * h
            val twinkle = 0.5f + 0.5f * sin(t * stars[i * 5 + 4] + stars[i * 5 + 3])
            paint.color = if (i % 9 == 0) 0xFFFCD116.toInt() else 0xFFF7F1E3.toInt()
            paint.alpha = (70 + 185 * twinkle).toInt()
            canvas.drawCircle(x, y, stars[i * 5 + 2] * unit, paint)
        }
        paint.alpha = 255
        ridge(canvas, w, h, base = 0.80f, amp = 0.025f, freq = 1.4f, phase = 0.6f + offset * 0.6f, color = 0xFF06241A.toInt())
        ridge(canvas, w, h, base = 0.86f, amp = 0.03f, freq = 2.1f, phase = 1.9f + offset * 1.2f, color = 0xFF020C08.toInt())
    }

    private fun dunes(canvas: Canvas, w: Float, h: Float, t: Float, offset: Float) {
        sky(
            canvas, "dunes", w, h,
            intArrayOf(0xFF3A1216.toInt(), 0xFFA0381A.toInt(), 0xFFF2A33A.toInt(), 0xFFF2A33A.toInt()),
            floatArrayOf(0f, 0.38f, 0.62f, 1f),
        )
        val sunX = w * (0.66f - offset * 0.08f)
        val sunY = h * (0.44f + 0.01f * sin(t / 6f))
        val r = w * 0.12f
        paint.color = 0x33FFE7A0
        canvas.drawCircle(sunX, sunY, r * 1.7f, paint)
        paint.color = 0xFFFFD36A.toInt()
        canvas.drawCircle(sunX, sunY, r, paint)
        ridge(canvas, w, h, base = 0.62f, amp = 0.04f, freq = 1.2f, phase = t * 0.02f + offset * 0.3f, color = 0xFF8A3A12.toInt())
        ridge(canvas, w, h, base = 0.72f, amp = 0.05f, freq = 1.7f, phase = 1.3f + t * 0.04f + offset * 0.7f, color = 0xFF5E220C.toInt())
        ridge(canvas, w, h, base = 0.84f, amp = 0.06f, freq = 2.3f, phase = 2.6f + t * 0.07f + offset * 1.2f, color = 0xFF2E0F07.toInt())
    }

    /** Relief sinusoïdal rempli jusqu'en bas de l'écran. */
    private fun ridge(canvas: Canvas, w: Float, h: Float, base: Float, amp: Float, freq: Float, phase: Float, color: Int) {
        path.reset()
        path.moveTo(0f, h)
        for (s in 0..RIDGE_STEPS) {
            val x = w * s / RIDGE_STEPS
            val y = h * (base + amp * sin((x / w) * 2f * PI.toFloat() * freq + phase))
            path.lineTo(x, y)
        }
        path.lineTo(w, h)
        path.close()
        paint.color = color
        canvas.drawPath(path, paint)
    }

    private fun weave(canvas: Canvas, w: Float, h: Float, t: Float, offset: Float) {
        canvas.drawColor(0xFF062C20.toInt())
        val s = w / 5f
        val shift = (t * s * 0.06f + offset * s) % s
        val cols = 7
        val rows = (h / (s / 2f)).toInt() + 3
        for (j in -1 until rows) {
            val cy = j * s / 2f + shift * 0.5f
            val rowShift = if (j % 2 == 0) 0f else s / 2f
            for (i in -1 until cols) {
                val cx = i * s + rowShift + shift - s / 2f
                val kind = Math.floorMod(i + j * 2, 3)
                paint.color = when (kind) {
                    0 -> 0xFFD4A437.toInt()
                    1 -> 0xFFA80C19.toInt()
                    else -> 0xFF0E6B3A.toInt()
                }
                rhombus(canvas, cx, cy, s * 0.46f, s * 0.23f)
                val pulse = 0.5f + 0.5f * sin(t * 0.7f + i * 0.7f + j * 1.3f)
                paint.color = 0xFFF7F1E3.toInt()
                paint.alpha = (40 + 90 * pulse).toInt()
                rhombus(canvas, cx, cy, s * 0.16f, s * 0.08f)
                paint.alpha = 255
            }
        }
    }

    private fun rhombus(canvas: Canvas, cx: Float, cy: Float, hw: Float, hh: Float) {
        path.reset()
        path.moveTo(cx, cy - hh)
        path.lineTo(cx + hw, cy)
        path.lineTo(cx, cy + hh)
        path.lineTo(cx - hw, cy)
        path.close()
        canvas.drawPath(path, paint)
    }

    private companion object {
        const val STARS = 70
        const val RIDGE_STEPS = 48
    }
}
