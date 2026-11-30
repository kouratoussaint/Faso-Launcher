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
import org.fasolauncher.app.core.designsystem.Contrast

/**
 * Fond d'écran d'un pack téléchargé : une « recette » de DONNÉES (un style connu de l'application et
 * quelques couleurs), dessinée localement à la taille de l'écran. Aucune image ni code téléchargé :
 * quelques centaines d'octets par pack, rendu net sur tous les écrans.
 */
data class WallpaperRecipe(
    val id: String,
    val name: String,
    val style: RecipeStyle,
    val colors: List<Int>,
) {
    /** Fond majoritairement sombre (moyenne des luminances des couleurs). */
    val isDark: Boolean get() = colors.map { Contrast.relativeLuminance(it) }.average() < 0.35
}

enum class RecipeStyle(val id: String, val minColors: Int) {
    GRADIENT("gradient", 2),
    WAVES("waves", 3),
    RAYS("rays", 3),
    RHOMBUS("rhombus", 2),
    STARS("stars", 3),
    ;

    companion object {
        fun byId(id: String): RecipeStyle? = entries.firstOrNull { it.id == id }
    }
}

object RecipeArt {
    /** Identifiant global : `<pack>__<fond>`, jamais en collision avec les fonds intégrés. */
    fun specId(packId: String, recipeId: String) = "${packId}__$recipeId"

    fun toSpec(packId: String, recipe: WallpaperRecipe) = WallpaperSpec(
        id = specId(packId, recipe.id),
        collection = WallpaperCollection.TELECHARGES,
        nameRes = 0,
        isDark = recipe.isDark,
        render = { c, w, h -> render(recipe, c, w, h) },
        name = recipe.name,
        packId = packId,
    )

    fun render(r: WallpaperRecipe, canvas: Canvas, w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val c = r.colors
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val fw = w.toFloat()
        val fh = h.toFloat()
        when (r.style) {
            RecipeStyle.GRADIENT -> vertical(canvas, paint, fw, fh, c)
            RecipeStyle.WAVES -> {
                vertical(canvas, paint, fw, fh, c.take(2))
                val layers = c.drop(2)
                layers.forEachIndexed { i, color ->
                    val base = 0.55f + 0.3f * (i + 1) / (layers.size + 1)
                    ridge(canvas, paint, fw, fh, base, 0.035f + 0.01f * i, 1.1f + 0.6f * i, 0.9f * i + 0.4f, color)
                }
            }
            RecipeStyle.RAYS -> {
                canvas.drawColor(c[0])
                val cx = fw / 2f
                val cy = fh * 0.62f
                val len = fh * 1.2f
                paint.color = c[1]
                val path = Path()
                val rays = 18
                for (i in 0 until rays step 2) {
                    val a1 = (2 * PI * i / rays).toFloat()
                    val a2 = (2 * PI * (i + 1) / rays).toFloat()
                    path.reset()
                    path.moveTo(cx, cy)
                    path.lineTo(cx + len * cos(a1), cy + len * sin(a1))
                    path.lineTo(cx + len * cos(a2), cy + len * sin(a2))
                    path.close()
                    canvas.drawPath(path, paint)
                }
                paint.shader = RadialGradient(cx, cy, fw * 0.22f, c[2], c.getOrElse(3) { c[2] }, Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, cy, fw * 0.22f, paint)
                paint.shader = null
            }
            RecipeStyle.RHOMBUS -> {
                canvas.drawColor(c[0])
                val s = fw / 5f
                val rows = (fh / (s / 2f)).toInt() + 2
                val path = Path()
                for (j in 0 until rows) for (i in -1..5) {
                    val cx = i * s + if (j % 2 == 0) 0f else s / 2f
                    val cy = j * s / 2f
                    paint.color = c[1 + Math.floorMod(i + j, c.size - 1)]
                    path.reset()
                    path.moveTo(cx, cy - s * 0.23f)
                    path.lineTo(cx + s * 0.46f, cy)
                    path.lineTo(cx, cy + s * 0.23f)
                    path.lineTo(cx - s * 0.46f, cy)
                    path.close()
                    canvas.drawPath(path, paint)
                }
            }
            RecipeStyle.STARS -> {
                vertical(canvas, paint, fw, fh, c.take(2))
                val random = Random(r.id.hashCode())
                paint.color = c[2]
                val unit = fw / 400f
                repeat(90) {
                    paint.alpha = 90 + random.nextInt(166)
                    canvas.drawCircle(random.nextFloat() * fw, random.nextFloat() * fh * 0.75f, (0.6f + random.nextFloat() * 1.6f) * unit, paint)
                }
                paint.alpha = 255
                if (c.size > 3) ridge(canvas, paint, fw, fh, 0.84f, 0.03f, 1.8f, 1.2f, c[3])
            }
        }
    }

    private fun vertical(canvas: Canvas, paint: Paint, w: Float, h: Float, colors: List<Int>) {
        val stops = FloatArray(colors.size) { i -> i / (colors.size - 1f) }
        paint.shader = LinearGradient(0f, 0f, 0f, h, colors.toIntArray(), stops, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    private fun ridge(canvas: Canvas, paint: Paint, w: Float, h: Float, base: Float, amp: Float, freq: Float, phase: Float, color: Int) {
        val path = Path()
        path.moveTo(0f, h)
        for (s in 0..48) {
            val x = w * s / 48
            path.lineTo(x, h * (base + amp * sin((x / w) * 2f * PI.toFloat() * freq + phase)))
        }
        path.lineTo(w, h)
        path.close()
        paint.color = color
        canvas.drawPath(path, paint)
    }
}
