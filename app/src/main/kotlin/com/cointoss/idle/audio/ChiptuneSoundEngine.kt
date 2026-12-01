package com.cointoss.idle.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import com.cointoss.idle.model.SoundEvent
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.EnumMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates tiny 8-bit chiptune PCM WAV clips into app cacheDir and plays them via SoundPool
 * with per-event rate limiting for crisp polyphonic SFX with minimal CPU/memory overhead.
 */
class ChiptuneSoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val soundIds = EnumMap<SoundEvent, Int>(SoundEvent::class.java)
    private val lastPlayedMs = EnumMap<SoundEvent, Long>(SoundEvent::class.java)
    private val executor = Executors.newSingleThreadExecutor()

    private var soundPool: SoundPool? = null
    @Volatile
    private var released = false

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        executor.execute {
            if (released) return@execute
            try {
                val sfxDir = File(appContext.cacheDir, "retro_sfx_v1").apply { mkdirs() }
                for (event in SoundEvent.entries) {
                    val file = File(sfxDir, "${event.name.lowercase()}.wav")
                    if (!file.exists() || file.length() < 64L) {
                        val pcm = synthesizeEventPcm(event)
                        writeWavFile(file, pcm)
                    }
                    if (!released) {
                        val id = soundPool?.load(file.absolutePath, 1) ?: 0
                        if (id != 0) {
                            soundIds[event] = id
                        }
                    }
                }
            } catch (_: Throwable) {
                // Audio synthesis is non-critical; never crash gameplay if storage/audio fails.
            }
        }
    }

    fun play(event: SoundEvent, enabled: Boolean) {
        if (!enabled || released) return
        val id = soundIds[event] ?: return
        val now = SystemClock.elapsedRealtime()
        val last = lastPlayedMs[event] ?: 0L
        if (now - last < 45L) return
        lastPlayedMs[event] = now
        val volume = when (event) {
            SoundEvent.COIN_TOSS -> 0.40f
            SoundEvent.COIN_COLLECT -> 0.55f
            SoundEvent.COIN_CRIT -> 0.72f
            SoundEvent.TRAMPOLINE_BOING -> 0.45f
            SoundEvent.UPGRADE_BUY -> 0.65f
            SoundEvent.ACHIEVEMENT -> 0.80f
            SoundEvent.REBIRTH -> 0.85f
        }
        soundPool?.play(id, volume, volume, 1, 0, 1.0f)
    }

    fun release() {
        released = true
        executor.shutdownNow()
        soundPool?.release()
        soundPool = null
        soundIds.clear()
    }

    private fun synthesizeEventPcm(event: SoundEvent): ShortArray {
        return when (event) {
            SoundEvent.COIN_TOSS -> generateSweep(
                startHz = 360.0,
                endHz = 760.0,
                durationMs = 75,
                wave = Wave.SQUARE,
                volume = 0.28,
            )
            SoundEvent.COIN_COLLECT -> generateNotes(
                notes = listOf(987.77 to 42, 1318.51 to 85),
                wave = Wave.SQUARE,
                volume = 0.32,
            )
            SoundEvent.COIN_CRIT -> generateNotes(
                notes = listOf(1046.50 to 40, 1318.51 to 40, 1567.98 to 45, 2093.00 to 90),
                wave = Wave.SQUARE,
                volume = 0.36,
            )
            SoundEvent.TRAMPOLINE_BOING -> generateSweep(
                startHz = 220.0,
                endHz = 640.0,
                durationMs = 110,
                wave = Wave.TRIANGLE,
                volume = 0.40,
            )
            SoundEvent.UPGRADE_BUY -> generateNotes(
                notes = listOf(523.25 to 45, 783.99 to 75),
                wave = Wave.SQUARE,
                volume = 0.34,
            )
            SoundEvent.ACHIEVEMENT -> generateNotes(
                notes = listOf(523.25 to 60, 659.25 to 60, 783.99 to 60, 1046.50 to 140),
                wave = Wave.SQUARE,
                volume = 0.36,
            )
            SoundEvent.REBIRTH -> generateSweep(
                startHz = 260.0,
                endHz = 1480.0,
                durationMs = 260,
                wave = Wave.SQUARE,
                volume = 0.35,
            )
        }
    }

    private enum class Wave { SQUARE, TRIANGLE }

    private fun generateSweep(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        wave: Wave,
        volume: Double,
    ): ShortArray {
        val sampleCount = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(sampleCount)
        var phase = 0.0
        for (i in 0 until sampleCount) {
            val t = i.toDouble() / sampleCount.toDouble()
            val freq = startHz + (endHz - startHz) * t
            phase += freq / SAMPLE_RATE
            val frac = phase - phase.toLong()
            val raw = when (wave) {
                Wave.SQUARE -> if (frac < 0.5) 1.0 else -1.0
                Wave.TRIANGLE -> 4.0 * kotlin.math.abs(frac - 0.5) - 1.0
            }
            val env = (1.0 - t) * (if (i < 64) i / 64.0 else 1.0)
            out[i] = (raw * env * volume * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateNotes(
        notes: List<Pair<Double, Int>>,
        wave: Wave,
        volume: Double,
    ): ShortArray {
        val totalSamples = notes.sumOf { (SAMPLE_RATE * it.second) / 1000 }
        val out = ShortArray(totalSamples)
        var cursor = 0
        var phase = 0.0
        for ((freq, durMs) in notes) {
            val count = (SAMPLE_RATE * durMs) / 1000
            for (i in 0 until count) {
                val t = i.toDouble() / count.toDouble()
                phase += freq / SAMPLE_RATE
                val frac = phase - phase.toLong()
                val raw = when (wave) {
                    Wave.SQUARE -> if (frac < 0.5) 1.0 else -1.0
                    Wave.TRIANGLE -> sin(2.0 * PI * frac)
                }
                val env = (1.0 - t * 0.65) * (if (i < 48) i / 48.0 else 1.0)
                out[cursor++] = (raw * env * volume * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    private fun writeWavFile(file: File, pcm: ShortArray) {
        val byteLen = pcm.size * 2
        val header = ByteBuffer.allocate(44 + byteLen).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + byteLen)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // PCM chunk size
        header.putShort(1) // PCM format
        header.putShort(1) // Mono
        header.putInt(SAMPLE_RATE)
        header.putInt(SAMPLE_RATE * 2)
        header.putShort(2)
        header.putShort(16)
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(byteLen)
        for (sample in pcm) {
            header.putShort(sample)
        }
        FileOutputStream(file).use { fos ->
            fos.write(header.array())
        }
    }

    companion object {
        private const val SAMPLE_RATE = 22050
    }
}
