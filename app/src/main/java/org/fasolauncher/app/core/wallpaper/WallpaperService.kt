package org.fasolauncher.app.core.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.graphics.createBitmap
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Écran(s) visé(s) par l'application d'un fond. */
enum class WallpaperTarget { HOME, LOCK, BOTH }

/** Référence d'un fond appliqué par Faso Launcher : intégré (`spec:`) ou importé (`file:`). */
sealed interface WallpaperRef {
    data class Builtin(val id: String) : WallpaperRef
    data class Imported(val fileName: String) : WallpaperRef

    fun encode(): String = when (this) {
        is Builtin -> "spec:$id"
        is Imported -> "file:$fileName"
    }

    companion object {
        fun decode(value: String?): WallpaperRef? = when {
            value == null -> null
            value.startsWith("spec:") -> Builtin(value.removePrefix("spec:"))
            value.startsWith("file:") -> value.removePrefix("file:").takeIf { WallpaperMath.isSafeFileName(it) }?.let(::Imported)
            else -> null
        }
    }
}

/** Erreurs d'import/application présentées à l'utilisateur. */
enum class WallpaperError { NOT_ALLOWED, NOT_IMAGE, TOO_LARGE, DECODE_FAILED, APPLY_FAILED }

class WallpaperException(val error: WallpaperError) : Exception(error.name)

/** Rectangle de recadrage en pixels (indépendant d'Android, testable). */
data class CropRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    fun width() = right - left
    fun height() = bottom - top
    fun toRect() = Rect(left, top, right, bottom)
}

/** Calculs purs (testés unitairement) pour le décodage borné et le recadrage. */
object WallpaperMath {
    /** Taille maximale acceptée pour un fichier importé. */
    const val MAX_IMPORT_BYTES = 25L * 1024 * 1024

    /** Facteur d'échantillonnage (puissance de 2) tel que l'image décodée reste ≥ à la taille cible. */
    fun sampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        if (srcW <= 0 || srcH <= 0 || reqW <= 0 || reqH <= 0) return 1
        var sample = 1
        while (srcW / (sample * 2) >= reqW && srcH / (sample * 2) >= reqH) sample *= 2
        return sample
    }

    /** Rectangle source à recadrer (centré) pour remplir exactement la cible sans déformation. */
    fun centerCrop(srcW: Int, srcH: Int, dstW: Int, dstH: Int): CropRect {
        val scale = max(dstW.toFloat() / srcW, dstH.toFloat() / srcH)
        val cw = (dstW / scale).roundToInt().coerceIn(1, srcW)
        val ch = (dstH / scale).roundToInt().coerceIn(1, srcH)
        val left = (srcW - cw) / 2
        val top = (srcH - ch) / 2
        return CropRect(left, top, left + cw, top + ch)
    }

    /** Nom de fichier interne sûr (pas de séparateur ni de remontée de dossier). */
    fun isSafeFileName(name: String): Boolean = name.matches(Regex("[A-Za-z0-9_.-]{1,64}")) && !name.contains("..")
}

private val Context.wallpaperStore by preferencesDataStore(name = "wallpaper_state")

/**
 * Application des fonds via WallpaperManager (permission normale SET_WALLPAPER). Le fond système
 * n'est jamais lu (aucune permission supplémentaire) : seule la dernière référence appliquée par
 * Faso Launcher est mémorisée, pour les aperçus et le retour au thème précédent.
 */
class WallpaperService(context: Context) {
    private val appContext = context.applicationContext
    private val wm: WallpaperManager = WallpaperManager.getInstance(appContext)
    private val store = appContext.wallpaperStore
    private val lastKey = stringPreferencesKey("last_applied")
    private val dir = File(appContext.filesDir, "wallpapers").apply { mkdirs() }

    val lastApplied: Flow<WallpaperRef?> = store.data.map { WallpaperRef.decode(it[lastKey]) }

    fun canSetWallpaper(): Boolean = runCatching { wm.isWallpaperSupported && wm.isSetWallpaperAllowed }.getOrDefault(false)

    /** Taille cible : taille souhaitée par le système, sinon taille réelle de l'écran. */
    fun targetSize(): Pair<Int, Int> {
        val (sw, sh) = screenSize()
        val dw = wm.desiredMinimumWidth
        val dh = wm.desiredMinimumHeight
        return if (dw > 0 && dh > 0 && dw >= sw && dh >= sh && dw <= sw * 2 && dh <= sh * 2) dw to dh else sw to sh
    }

    fun screenSize(): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = appContext.getSystemService(android.view.WindowManager::class.java).maximumWindowMetrics.bounds
            return b.width() to b.height()
        }
        val dm = appContext.resources.displayMetrics
        return dm.widthPixels to dm.heightPixels
    }

    /** Rendu d'un fond intégré à la taille demandée. */
    fun render(spec: WallpaperSpec, w: Int, h: Int): Bitmap {
        val bmp = createBitmap(w, h)
        // Base opaque : aucun pixel transparent aux jointures anticrénelées.
        bmp.eraseColor(android.graphics.Color.BLACK)
        spec.render(Canvas(bmp), w, h)
        return bmp
    }

    suspend fun applyBuiltin(spec: WallpaperSpec, target: WallpaperTarget) = withContext(Dispatchers.Default) {
        val (w, h) = screenSize()
        val bmp = render(spec, w, h)
        try {
            setBitmap(bmp, target)
        } finally {
            bmp.recycle()
        }
        remember(WallpaperRef.Builtin(spec.id))
    }

    suspend fun applyImported(fileName: String, target: WallpaperTarget) = withContext(Dispatchers.IO) {
        val bmp = loadImported(fileName) ?: throw WallpaperException(WallpaperError.DECODE_FAILED)
        try {
            setBitmap(bmp, target)
        } finally {
            bmp.recycle()
        }
        remember(WallpaperRef.Imported(fileName))
    }

    private fun setBitmap(bmp: Bitmap, target: WallpaperTarget) {
        if (!canSetWallpaper()) throw WallpaperException(WallpaperError.NOT_ALLOWED)
        val flags = when (target) {
            WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
            WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
            WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
        }
        try {
            wm.setBitmap(bmp, null, true, flags)
        } catch (e: Exception) {
            Log.w(TAG, "Application du fond impossible", e)
            throw WallpaperException(WallpaperError.APPLY_FAILED)
        }
    }

    private suspend fun remember(ref: WallpaperRef) {
        store.edit { it[lastKey] = ref.encode() }
    }

    /**
     * Importe une image choisie par l'utilisateur (sélecteur système) : vérification du type et de la
     * taille, décodage borné, recadrage centré à la taille de l'écran, copie locale JPEG.
     * Retourne le nom du fichier interne.
     */
    suspend fun import(uri: Uri): String = withContext(Dispatchers.IO) {
        val resolver = appContext.contentResolver
        val type = resolver.getType(uri)
        if (type != null && !type.startsWith("image/")) throw WallpaperException(WallpaperError.NOT_IMAGE)
        val length = runCatching { resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } }.getOrNull() ?: -1L
        if (length > WallpaperMath.MAX_IMPORT_BYTES) throw WallpaperException(WallpaperError.TOO_LARGE)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw WallpaperException(WallpaperError.DECODE_FAILED)
        val (tw, th) = screenSize()
        val opts = BitmapFactory.Options().apply { inSampleSize = WallpaperMath.sampleSize(bounds.outWidth, bounds.outHeight, tw, th) }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw WallpaperException(WallpaperError.DECODE_FAILED)
        val cropped = createBitmap(tw, th)
        Canvas(cropped).drawBitmap(
            decoded,
            WallpaperMath.centerCrop(decoded.width, decoded.height, tw, th).toRect(),
            Rect(0, 0, tw, th),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        decoded.recycle()
        val name = "import_${System.currentTimeMillis()}.jpg"
        File(dir, name).outputStream().use { cropped.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        cropped.recycle()
        cleanup(keep = MAX_IMPORTS)
        name
    }

    /** Images importées, des plus récentes aux plus anciennes. */
    fun importedFiles(): List<String> =
        dir.listFiles { f -> f.isFile && f.name.startsWith("import_") }.orEmpty().sortedByDescending { it.lastModified() }.map { it.name }

    fun loadImported(fileName: String, maxW: Int = 0, maxH: Int = 0): Bitmap? {
        if (!WallpaperMath.isSafeFileName(fileName)) return null
        val f = File(dir, fileName)
        if (!f.exists()) return null
        val opts = BitmapFactory.Options()
        if (maxW > 0 && maxH > 0) {
            val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, b)
            opts.inSampleSize = WallpaperMath.sampleSize(b.outWidth, b.outHeight, maxW, maxH)
        }
        return BitmapFactory.decodeFile(f.path, opts)
    }

    fun deleteImported(fileName: String): Boolean = WallpaperMath.isSafeFileName(fileName) && File(dir, fileName).delete()

    /** Supprime les copies les plus anciennes au-delà de [keep]. */
    fun cleanup(keep: Int) {
        importedFiles().drop(keep).forEach { File(dir, it).delete() }
    }

    companion object {
        private const val TAG = "WallpaperService"
        const val MAX_IMPORTS = 6
    }
}
