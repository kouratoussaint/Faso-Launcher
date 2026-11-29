package org.fasolauncher.app.core.wallpaper

import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Miniatures des fonds (rendues hors du fil principal, cache mémoire borné à 12 Mo). */
class ThumbnailCache(private val wallpapers: WallpaperService) {
    private val cache = object : LruCache<String, ImageBitmap>(12 shl 20) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    fun peek(ref: WallpaperRef, w: Int, h: Int): ImageBitmap? = cache.get(key(ref, w, h))

    suspend fun get(ref: WallpaperRef, w: Int, h: Int): ImageBitmap? {
        if (w <= 0 || h <= 0) return null
        val k = key(ref, w, h)
        cache.get(k)?.let { return it }
        return withContext(Dispatchers.Default) {
            val bmp = when (ref) {
                is WallpaperRef.Builtin -> WallpaperCatalog.byId(ref.id)?.let { wallpapers.render(it, w, h) }
                is WallpaperRef.Imported -> wallpapers.loadImported(ref.fileName, w, h)
            } ?: return@withContext null
            bmp.asImageBitmap().also { cache.put(k, it) }
        }
    }

    fun evict(ref: WallpaperRef) {
        cache.snapshot().keys.filter { it.startsWith(ref.encode() + "@") }.forEach { cache.remove(it) }
    }

    private fun key(ref: WallpaperRef, w: Int, h: Int) = "${ref.encode()}@${w}x$h"
}
