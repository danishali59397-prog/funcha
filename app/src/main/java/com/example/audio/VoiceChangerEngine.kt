package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.media.audiofx.Equalizer
import android.os.Build
import android.util.Base64
import com.example.model.VoicePreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.sin

/**
 * 100% offline Voice Note recorder (compact AAC .m4a capped at 60s)
 * and Voice Changer playback engine using MediaPlayer.setPlaybackParams()
 * + Equalizer + subtle elderly tremor envelope.
 * Cleans up temp cache files and releases Equalizer/MediaPlayer safely on stop/close/lock.
 */
object VoiceChangerEngine {
    const val MAX_DURATION_MS = 60_000L

    private var recorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingStartMs: Long = 0L

    private var player: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var playbackTempFile: File? = null
    private var tremorJob: Job? = null

    data class RecordedClip(val audioBase64: String, val durationMs: Long)

    fun startRecording(context: Context): Result<Unit> = runCatching {
        stopRecording(discard = true)
        val dir = File(context.cacheDir, "voice_notes").apply { mkdirs() }
        val out = File(dir, "rec_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setAudioEncodingBitRate(32_000) // super compact for fast AES-256 sync
        mr.setAudioSamplingRate(16_000)
        mr.setMaxDuration(MAX_DURATION_MS.toInt())
        mr.setOutputFile(out.absolutePath)
        mr.prepare()
        mr.start()

        recorder = mr
        recordingFile = out
        recordingStartMs = System.currentTimeMillis()
    }

    fun stopRecording(discard: Boolean = false): RecordedClip? {
        val mr = recorder
        val file = recordingFile
        val elapsed = (System.currentTimeMillis() - recordingStartMs).coerceIn(0L, MAX_DURATION_MS)
        recorder = null
        recordingFile = null
        recordingStartMs = 0L

        runCatching { mr?.stop() }
        runCatching { mr?.reset() }
        runCatching { mr?.release() }

        if (file == null || !file.exists()) return null
        if (discard || elapsed < 350L) {
            runCatching { file.delete() }
            return null
        }

        return runCatching {
            val bytes = file.readBytes()
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            RecordedClip(audioBase64 = b64, durationMs = elapsed)
        }.also {
            runCatching { file.delete() }
        }.getOrNull()
    }

    fun playBase64(
        context: Context,
        audioBase64: String,
        preset: VoicePreset,
        scope: CoroutineScope,
        speedMultiplier: Float = 1.0f,
        onProgress: (Float) -> Unit = {},
        onFinished: () -> Unit
    ) {
        stopPlayback()
        if (audioBase64.isBlank()) {
            onFinished()
            return
        }
        scope.launch(Dispatchers.IO) {
            val temp = runCatching {
                val bytes = Base64.decode(audioBase64, Base64.NO_WRAP)
                val dir = File(context.cacheDir, "voice_play").apply { mkdirs() }
                File(dir, "play_${System.currentTimeMillis()}.m4a").apply { writeBytes(bytes) }
            }.getOrNull()

            if (temp == null || !temp.exists()) {
                withContext(Dispatchers.Main) { onFinished() }
                return@launch
            }

            withContext(Dispatchers.Main) {
                try {
                    playbackTempFile = temp
                    val effectiveSpeed = (preset.speed * speedMultiplier).coerceIn(0.5f, 2.2f)
                    val mp = MediaPlayer().apply {
                        setDataSource(temp.absolutePath)
                        prepare()
                        val params = PlaybackParams()
                            .setPitch(preset.pitch.coerceIn(0.5f, 2.0f))
                            .setSpeed(effectiveSpeed)
                        runCatching { playbackParams = params }
                        setOnCompletionListener {
                            onProgress(1f)
                            stopPlayback()
                            onFinished()
                        }
                        setOnErrorListener { _, _, _ ->
                            stopPlayback()
                            onFinished()
                            true
                        }
                    }
                    player = mp
                    applyEqualizerPreset(mp.audioSessionId, preset)
                    mp.start()

                    tremorJob = scope.launch(Dispatchers.Main) {
                        var tick = 0
                        while (isActive && player != null) {
                            if (preset.tremor) {
                                val wobble = 0.80f + 0.20f * sin(tick * 0.72).toFloat()
                                runCatching { player?.setVolume(wobble, wobble) }
                            }
                            runCatching {
                                val p = player
                                if (p != null && p.duration > 0) {
                                    onProgress((p.currentPosition.toFloat() / p.duration.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                            tick++
                            delay(55L)
                        }
                    }
                } catch (_: Throwable) {
                    stopPlayback()
                    onFinished()
                }
            }
        }
    }

    private fun applyEqualizerPreset(audioSessionId: Int, preset: VoicePreset) {
        runCatching {
            equalizer?.release()
            val eq = Equalizer(0, audioSessionId).apply { enabled = true }
            val bands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minLvl = range[0].toInt()
            val maxLvl = range[1].toInt()
            val boost = (maxLvl * 0.65f).toInt()
            val cut = (minLvl * 0.50f).toInt()

            for (b in 0 until bands) {
                val centerFreqHz = eq.getCenterFreq(b.toShort()) / 1000
                val level = when (preset) {
                    VoicePreset.NORMAL -> 0
                    VoicePreset.GIRL -> if (centerFreqHz >= 1500) boost else cut / 2
                    VoicePreset.WOMAN -> if (centerFreqHz in 700..3000) boost / 2 else 0
                    VoicePreset.OLD_MAN -> when {
                        centerFreqHz in 180..750 -> boost / 2
                        centerFreqHz >= 3200 -> cut
                        else -> 0
                    }
                    VoicePreset.OLD_WOMAN -> if (centerFreqHz in 600..2200) boost / 2 else cut / 2
                    VoicePreset.CHIPMUNK -> if (centerFreqHz >= 1800) boost else cut / 2
                    VoicePreset.DEEP_BASS -> if (centerFreqHz <= 350) boost else cut / 3
                }.coerceIn(minLvl, maxLvl).toShort()
                eq.setBandLevel(b.toShort(), level)
            }
            equalizer = eq
        }
    }

    fun stopPlayback() {
        tremorJob?.cancel()
        tremorJob = null
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching {
            player?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        player = null
        runCatching { playbackTempFile?.delete() }
        playbackTempFile = null
    }

    fun releaseAll() {
        stopRecording(discard = true)
        stopPlayback()
    }
}
