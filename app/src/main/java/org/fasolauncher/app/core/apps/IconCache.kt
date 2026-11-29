package org.fasolauncher.app.core.apps

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.fasolauncher.app.core.model.AppKey

/**
 * Cache mémoire borné des icônes natives, échantillonnées à la taille d'affichage utile
 * (jamais à pleine résolution) pour limiter la RAM sur les appareils d'entrée de gamme.
 */
class IconCache(
    context: Context,
    private val apps: AppsRepository,
) {
    private val appContext = context.applicationContext
    private val density = appContext.resources.displayMetrics.densityDpi

    private val cache: LruCache<String, ImageBitmap> = run {
        val am = appContext.getSystemService(ActivityManager::class.java)
        // 1/16 de la mémoire de l'application, entre 4 et 24 Mo.
        val budget = (am.memoryClass * 1024 * 1024 / 16).coerceIn(4 shl 20, 24 shl 20)
        object : LruCache<String, ImageBitmap>(budget) {
            override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
        }
    }

    fun peek(key: AppKey, sizePx: Int): ImageBitmap? = cache.get(cacheKey(key, sizePx))

    suspend fun load(key: AppKey, sizePx: Int): ImageBitmap? {
        val ck = cacheKey(key, sizePx)
        cache.get(ck)?.let { return it }
        return withContext(Dispatchers.IO) {
            val info = apps.activityInfo(key) ?: return@withContext null
            val drawable = runCatching {
                if (apps.userFor(key.userSerial) != android.os.Process.myUserHandle()) {
                    info.getBadgedIcon(density)
                } else {
                    info.getIcon(density)
                }
            }.getOrNull() ?: return@withContext null
            drawable.toBitmap(sizePx).asImageBitmap().also { cache.put(ck, it) }
        }
    }

    fun clear() = cache.evictAll()

    private fun cacheKey(key: AppKey, sizePx: Int) = "${key.flatten()}@$sizePx"

    private fun Drawable.toBitmap(size: Int): Bitmap {
        if (this is BitmapDrawable && bitmap != null && bitmap.width == size && bitmap.height == size) return bitmap
        val bmp = createBitmap(size, size)
        val canvas = Canvas(bmp)
        setBounds(0, 0, size, size)
        draw(canvas)
        return bmp
    }
}
