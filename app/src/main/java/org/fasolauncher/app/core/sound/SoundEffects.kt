package org.fasolauncher.app.core.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.provider.Settings
import org.fasolauncher.app.R

/** Sons d'interface originaux (générés par tools/sounds/generate_sounds.py). */
enum class UiSound(val raw: Int) {
    TAP(R.raw.faso_tap),
    OPEN(R.raw.faso_open),
    CLOSE(R.raw.faso_close),
    DROP(R.raw.faso_drop),
    DELETE(R.raw.faso_delete),
    SUCCESS(R.raw.faso_success),
}

object SoundPolicy {
    /**
     * Un son ne joue que si l'utilisateur l'a laissé activé dans Faso Launcher, que les « sons des
     * touches » d'Android sont activés et que le téléphone n'est ni en silencieux ni en vibreur.
     */
    fun shouldPlay(appEnabled: Boolean, systemTouchSounds: Boolean, ringerMode: Int): Boolean =
        appEnabled && systemTouchSounds && ringerMode == AudioManager.RINGER_MODE_NORMAL
}

/**
 * Lecteur de sons courts (SoundPool, flux « sonification » du système : volume des notifications
 * système, pas de la musique). Chargé seulement quand un son doit jouer pour la première fois.
 */
class SoundEffects(context: Context) {
    private val appContext = context.applicationContext
    private val audio = appContext.getSystemService(AudioManager::class.java)

    @Volatile
    var enabled: Boolean = true

    private var pool: SoundPool? = null
    private val ids = mutableMapOf<UiSound, Int>()
    private val loaded = mutableSetOf<Int>()

    private fun systemTouchSounds(): Boolean =
        Settings.System.getInt(appContext.contentResolver, Settings.System.SOUND_EFFECTS_ENABLED, 1) == 1

    fun canPlay(): Boolean = SoundPolicy.shouldPlay(enabled, systemTouchSounds(), audio?.ringerMode ?: AudioManager.RINGER_MODE_SILENT)

    @Synchronized
    private fun ensurePool(): SoundPool {
        pool?.let { return it }
        val p = SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        p.setOnLoadCompleteListener { _, sampleId, status -> if (status == 0) synchronized(this) { loaded += sampleId } }
        UiSound.entries.forEach { ids[it] = p.load(appContext, it.raw, 1) }
        pool = p
        return p
    }

    /** Joue le son si la politique l'autorise ; sans effet sinon (et jamais bloquant). */
    fun play(sound: UiSound) {
        if (!canPlay()) return
        val p = ensurePool()
        val id = synchronized(this) { ids[sound]?.takeIf { it in loaded } } ?: return
        p.play(id, VOLUME, VOLUME, 1, 0, 1f)
    }

    /** Prépare les sons à l'avance si l'utilisateur les a activés (évite un premier son muet). */
    fun preload() {
        if (canPlay()) ensurePool()
    }

    private companion object {
        const val VOLUME = 0.6f
    }
}
