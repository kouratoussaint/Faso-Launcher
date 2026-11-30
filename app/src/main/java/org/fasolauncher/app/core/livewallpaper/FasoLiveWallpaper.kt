package org.fasolauncher.app.core.livewallpaper

import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.fasolauncher.app.container
import org.fasolauncher.app.core.designsystem.shouldReduceMotion

/**
 * Fond d'écran animé de Faso Launcher. Économe : 20 images/s au plus, uniquement quand il est
 * visible ; image fixe avec l'économiseur de batterie ou « Réduire les animations ».
 */
class FasoLiveWallpaper : WallpaperService() {

    override fun onCreateEngine(): Engine = SceneEngine()

    private inner class SceneEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val scope = MainScope()
        private val renderer = LiveRenderer()
        private val frame = Runnable { drawFrame() }
        private var visible = false
        private var offset = 0.5f
        private var scene = LiveScene.NUIT
        private var reduceSetting = false

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(false)
            val c = applicationContext.container
            scope.launch { c.liveWallpaper.scene.collect { scene = it; drawFrame() } }
            scope.launch { c.settings.settings.collect { reduceSetting = it.reduceMotion; drawFrame() } }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) drawFrame() else handler.removeCallbacks(frame)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(frame)
            super.onSurfaceDestroyed(holder)
        }

        override fun onOffsetsChanged(xOffset: Float, yOffset: Float, xStep: Float, yStep: Float, xPixels: Int, yPixels: Int) {
            offset = xOffset.coerceIn(0f, 1f)
            if (!animating()) drawFrame()
        }

        override fun onDestroy() {
            handler.removeCallbacks(frame)
            scope.cancel()
            super.onDestroy()
        }

        private fun animating(): Boolean {
            val power = getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
            return LivePolicy.animate(visible, power, shouldReduceMotion(reduceSetting))
        }

        private fun drawFrame() {
            handler.removeCallbacks(frame)
            val holder = surfaceHolder ?: return
            val animate = animating()
            val time = if (animate) SystemClock.uptimeMillis() else 0L
            var canvas: Canvas? = null
            try {
                // Rendu matériel quand il est disponible (plus économe sur les petits téléphones).
                canvas = runCatching { holder.lockHardwareCanvas() }.getOrNull() ?: holder.lockCanvas()
                if (canvas != null) renderer.draw(scene, canvas, canvas.width, canvas.height, time, offset)
            } finally {
                if (canvas != null) runCatching { holder.unlockCanvasAndPost(canvas) }
            }
            if (animate) handler.postDelayed(frame, LivePolicy.FRAME_MS)
        }
    }
}
