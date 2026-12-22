package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.SoundEffectType
import com.example.model.VibeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline procedural PCM soundboard synthesizer using Android AudioTrack.
 * Properly stops and releases every AudioTrack after playback to avoid leaks.
 */
object SoundboardSynth {
    private const val SAMPLE_RATE = 22050

    suspend fun playSound(effect: SoundEffectType) = withContext(Dispatchers.Default) {
        val samples = when (effect) {
            SoundEffectType.BADUM_TSS -> synthBadumTss()
            SoundEffectType.CRICKETS -> synthCrickets()
            SoundEffectType.SAD_TROMBONE -> synthSadTrombone()
            SoundEffectType.BASS_DROP -> synthBassDrop()
            SoundEffectType.BOING -> synthBoing()
            SoundEffectType.VICTORY -> synthVictory()
            SoundEffectType.SPARKLE -> synthSparkle()
            SoundEffectType.LASER -> synthLaser()
        }
        playPcm(samples)
    }

    suspend fun playVibeChime(vibe: VibeType) = withContext(Dispatchers.Default) {
        val samples = when (vibe) {
            VibeType.HEARTS -> synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.5), 0.08, 0.28)
            VibeType.CONFETTI -> synthArpeggio(listOf(587.33, 739.99, 880.0, 1174.66), 0.07, 0.25)
            VibeType.FIRE -> synthBassDrop(durationSec = 0.55)
            VibeType.RAIN -> synthSparkle(durationSec = 0.65)
            VibeType.LAUGH -> synthBoing(durationSec = 0.5)
            VibeType.CROWN -> synthVictory(durationSec = 0.85)
            VibeType.FIREWORKS -> synthArpeggio(listOf(440.0, 659.25, 880.0, 1318.51, 1046.5), 0.06, 0.3)
            VibeType.CHAI_STEAM -> synthArpeggio(listOf(392.0, 493.88, 587.33, 659.25), 0.09, 0.32)
            VibeType.MONEY_RAIN -> synthArpeggio(listOf(783.99, 1046.5, 1318.51, 1567.98), 0.06, 0.24)
        }
        playPcm(samples)
    }

    private fun playPcm(samples: ShortArray) {
        var track: AudioTrack? = null
        try {
            val byteLen = samples.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(byteLen)
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L / SAMPLE_RATE) + 40L
            Thread.sleep(sleepMs.coerceAtMost(2200L))
        } catch (_: Throwable) {
            // Gracefully ignore audio focus or emulator audio glitches
        } finally {
            runCatching { track?.stop() }
            runCatching { track?.release() }
        }
    }

    private fun toPcm(buf: DoubleArray): ShortArray {
        val out = ShortArray(buf.size)
        for (i in buf.indices) {
            val clamped = buf[i].coerceIn(-0.98, 0.98)
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthBadumTss(): ShortArray {
        val len = (SAMPLE_RATE * 0.95).toInt()
        val buf = DoubleArray(len)
        val rng = Random(42)
        // "Ba" tom at 0.00s
        for (i in 0 until (SAMPLE_RATE * 0.18).toInt()) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 145.0 * exp(-t * 8.0) + 75.0
            buf[i] += sin(2.0 * PI * freq * t) * exp(-t * 14.0) * 0.75
        }
        // "Dum" low tom at 0.18s
        val dumStart = (SAMPLE_RATE * 0.18).toInt()
        for (i in dumStart until (SAMPLE_RATE * 0.42).toInt()) {
            val t = (i - dumStart).toDouble() / SAMPLE_RATE
            val freq = 115.0 * exp(-t * 7.0) + 52.0
            buf[i] += sin(2.0 * PI * freq * t) * exp(-t * 11.0) * 0.85
        }
        // "Tss" cymbal hiss at 0.40s
        val tssStart = (SAMPLE_RATE * 0.40).toInt()
        var prev = 0.0
        for (i in tssStart until len) {
            val t = (i - tssStart).toDouble() / SAMPLE_RATE
            val white = rng.nextDouble(-1.0, 1.0)
            val hp = white - prev * 0.85
            prev = white
            buf[i] += hp * exp(-t * 5.2) * 0.42
        }
        return toPcm(buf)
    }

    private fun synthCrickets(): ShortArray {
        val len = (SAMPLE_RATE * 1.4).toInt()
        val buf = DoubleArray(len)
        val bursts = listOf(0.05, 0.35, 0.78, 1.08)
        for (start in bursts) {
            val s = (start * SAMPLE_RATE).toInt()
            val d = (0.18 * SAMPLE_RATE).toInt()
            for (i in 0 until d) {
                val idx = s + i
                if (idx >= len) break
                val t = i.toDouble() / SAMPLE_RATE
                val am = (sin(2.0 * PI * 32.0 * t) * 0.5 + 0.5).pow(2.0)
                val env = sin(PI * i / d)
                buf[idx] += sin(2.0 * PI * 4250.0 * t) * am * env * 0.25
            }
        }
        return toPcm(buf)
    }

    private fun synthSadTrombone(): ShortArray {
        val notes = listOf(293.66 to 0.30, 277.18 to 0.30, 261.63 to 0.30, 246.94 to 0.58)
        val totalLen = (SAMPLE_RATE * 1.50).toInt()
        val buf = DoubleArray(totalLen)
        var cursor = 0
        for ((idx, pair) in notes.withIndex()) {
            val (freq, dur) = pair
            val nLen = (SAMPLE_RATE * dur).toInt()
            var phase = 0.0
            for (i in 0 until nLen) {
                if (cursor + i >= totalLen) break
                val t = i.toDouble() / SAMPLE_RATE
                val f = if (idx == 3) freq * (1.0 - 0.06 * (t / dur)) + sin(2.0 * PI * 5.5 * t) * 4.0 else freq
                phase += 2.0 * PI * f / SAMPLE_RATE
                val brass = sin(phase) * 0.6 + sin(2 * phase) * 0.25 + sin(3 * phase) * 0.12
                val env = (i.toDouble() / (SAMPLE_RATE * 0.03)).coerceAtMost(1.0) *
                    if (idx == 3) exp(-t * 1.4) else (1.0 - (t / dur).pow(3.0))
                buf[cursor + i] += brass * env * 0.62
            }
            cursor += nLen
        }
        return toPcm(buf)
    }

    private fun synthBassDrop(durationSec: Double = 1.05): ShortArray {
        val len = (SAMPLE_RATE * durationSec).toInt()
        val buf = DoubleArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 180.0 * exp(-t * 3.1) + 34.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = (i.toDouble() / (SAMPLE_RATE * 0.015)).coerceAtMost(1.0) * exp(-t * 2.1)
            buf[i] = (sin(phase) * 0.8 + sin(phase * 0.5) * 0.25) * env * 0.9
        }
        return toPcm(buf)
    }

    private fun synthBoing(durationSec: Double = 0.68): ShortArray {
        val len = (SAMPLE_RATE * durationSec).toInt()
        val buf = DoubleArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val baseFreq = 190.0 + 360.0 * (1.0 - exp(-t * 4.0))
            val wobble = sin(2.0 * PI * 14.0 * t) * 75.0 * exp(-t * 2.5)
            phase += 2.0 * PI * (baseFreq + wobble) / SAMPLE_RATE
            val env = exp(-t * 3.2)
            buf[i] = sin(phase) * env * 0.7
        }
        return toPcm(buf)
    }

    private fun synthVictory(durationSec: Double = 1.15): ShortArray {
        val notes = listOf(523.25 to 0.13, 659.25 to 0.13, 783.99 to 0.13, 1046.5 to 0.45)
        val len = (SAMPLE_RATE * durationSec).toInt()
        val buf = DoubleArray(len)
        var cursor = 0
        for ((freq, dur) in notes) {
            val nLen = (SAMPLE_RATE * dur).toInt()
            for (i in 0 until nLen) {
                if (cursor + i >= len) break
                val t = i.toDouble() / SAMPLE_RATE
                val tone = sin(2.0 * PI * freq * t) * 0.6 + sin(2.0 * PI * freq * 2.0 * t) * 0.22
                val env = (i.toDouble() / (SAMPLE_RATE * 0.015)).coerceAtMost(1.0) * exp(-t * 3.5)
                buf[cursor + i] += tone * env * 0.65
            }
            cursor += (nLen * 0.85).toInt()
        }
        return toPcm(buf)
    }

    private fun synthSparkle(durationSec: Double = 0.9): ShortArray {
        val chimes = listOf(1046.5, 1318.5, 1568.0, 2093.0, 1760.0, 2637.0)
        return synthArpeggio(chimes, 0.075, durationSec * 0.45)
    }

    private fun synthLaser(): ShortArray {
        val len = (SAMPLE_RATE * 0.48).toInt()
        val buf = DoubleArray(len)
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 1650.0 * exp(-t * 7.5) + 120.0
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val sq = if (sin(phase) >= 0) 0.5 else -0.5
            buf[i] = (sin(phase) * 0.65 + sq * 0.25) * exp(-t * 5.2) * 0.65
        }
        return toPcm(buf)
    }

    private fun synthArpeggio(freqs: List<Double>, stepSec: Double, decaySec: Double): ShortArray {
        val totalSec = freqs.size * stepSec + decaySec
        val len = (SAMPLE_RATE * totalSec).toInt()
        val buf = DoubleArray(len)
        freqs.forEachIndexed { idx, freq ->
            val start = (idx * stepSec * SAMPLE_RATE).toInt()
            val dur = (decaySec * SAMPLE_RATE).toInt()
            for (i in 0 until dur) {
                val p = start + i
                if (p >= len) break
                val t = i.toDouble() / SAMPLE_RATE
                val env = (i.toDouble() / (SAMPLE_RATE * 0.01)).coerceAtMost(1.0) * exp(-t * 5.5)
                buf[p] += (sin(2.0 * PI * freq * t) + sin(2.0 * PI * freq * 2.0 * t) * 0.2) * env * 0.35
            }
        }
        return toPcm(buf)
    }
}
