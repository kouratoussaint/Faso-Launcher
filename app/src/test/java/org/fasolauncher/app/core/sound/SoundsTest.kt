package org.fasolauncher.app.core.sound

import android.media.AudioManager
import java.io.File
import java.io.RandomAccessFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundsTest {

    @Test
    fun `un son ne joue que si l'appli, les sons des touches et le mode sonnerie l'autorisent`() {
        assertTrue(SoundPolicy.shouldPlay(true, true, AudioManager.RINGER_MODE_NORMAL))
        assertFalse(SoundPolicy.shouldPlay(false, true, AudioManager.RINGER_MODE_NORMAL))
        assertFalse(SoundPolicy.shouldPlay(true, false, AudioManager.RINGER_MODE_NORMAL))
        assertFalse(SoundPolicy.shouldPlay(true, true, AudioManager.RINGER_MODE_VIBRATE))
        assertFalse(SoundPolicy.shouldPlay(true, true, AudioManager.RINGER_MODE_SILENT))
    }

    /** Fichiers générés par tools/sounds/generate_sounds.py : courts, doux, sans saturation. */
    @Test
    fun `sons embarques courts, doux et bien formes`() {
        val dir = listOf(File("src/main/res/raw"), File("app/src/main/res/raw")).first { it.isDirectory }
        val names = UiSound.entries.map { it.name.lowercase() }
        names.forEach { name ->
            val f = File(dir, "faso_$name.wav")
            assertTrue("$f manquant", f.isFile)
            RandomAccessFile(f, "r").use { r ->
                val header = ByteArray(44).also { r.readFully(it) }
                assertEquals("RIFF", String(header, 0, 4))
                assertEquals("WAVE", String(header, 8, 4))
                fun le16(o: Int) = (header[o].toInt() and 0xFF) or ((header[o + 1].toInt() and 0xFF) shl 8)
                fun le32(o: Int) = le16(o) or (le16(o + 2) shl 16)
                assertEquals(1, le16(20)) // PCM
                assertEquals(1, le16(22)) // mono
                val rate = le32(24)
                assertEquals(16, le16(34))
                val dataBytes = le32(40)
                val ms = dataBytes / 2 * 1000 / rate
                assertTrue("$name dure $ms ms", ms in 50..600)
                val data = ByteArray(dataBytes).also { r.readFully(it) }
                var peak = 0
                for (i in 0 until data.size step 2) {
                    val v = ((data[i].toInt() and 0xFF) or (data[i + 1].toInt() shl 8)).toShort().toInt()
                    peak = maxOf(peak, kotlin.math.abs(v))
                }
                // Crête ≤ -6 dBFS (≈ 16 400) : jamais de son agressif ni saturé.
                assertTrue("$name crête $peak", peak in 1000..16_500)
            }
        }
    }
}
