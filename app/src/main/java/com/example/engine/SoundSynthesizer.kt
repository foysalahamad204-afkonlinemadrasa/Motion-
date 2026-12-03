package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure PCM WebAudio-style sound synthesizer for all 11 built-in SFX and 3 generated music beds.
 * Requires no external audio files and produces deterministic 16-bit mono PCM for both live preview
 * and offline MP4 audio mixing.
 */
object SoundSynthesizer {

    const val SAMPLE_RATE = 44100

    fun synthesizeClipPcm(src: String, durationSec: Float, volume: Float = 0.8f): ShortArray {
        val totalSamples = (durationSec.coerceIn(0.15f, 30f) * SAMPLE_RATE).toInt()
        val pcm = ShortArray(totalSamples)
        val key = src.substringAfter(":").lowercase()
        val amp = (volume.coerceIn(0f, 1f) * 26000f)
        val rng = java.util.Random(key.hashCode().toLong())

        for (i in 0 until totalSamples) {
            val t = i.toFloat() / SAMPLE_RATE
            val normT = i.toFloat() / totalSamples.coerceAtLeast(1)

            val sample: Float = when (key) {
                "whoosh", "swipe" -> {
                    val env = sin(normT * PI).toFloat() * exp(-normT * 1.8f)
                    val freq = 140f + 520f * sin(normT * PI).toFloat()
                    val noise = (rng.nextFloat() * 2f - 1f) * 0.55f
                    val tone = sin(2.0 * PI * freq * t).toFloat() * 0.45f
                    (noise + tone) * env
                }
                "pop" -> {
                    val env = exp(-t * 28f)
                    val freq = 180f + 420f * exp(-t * 35f)
                    sin(2.0 * PI * freq * t).toFloat() * env
                }
                "click", "typewriter", "shutter" -> {
                    val env = exp(-t * 55f)
                    val noise = (rng.nextFloat() * 2f - 1f) * 0.7f
                    val clickTone = sin(2.0 * PI * 1400.0 * t).toFloat() * 0.3f
                    (noise + clickTone) * env
                }
                "ding" -> {
                    val env = exp(-t * 3.5f)
                    val f1 = sin(2.0 * PI * 880.0 * t).toFloat()
                    val f2 = sin(2.0 * PI * 1760.0 * t).toFloat() * 0.35f
                    (f1 + f2) * 0.7f * env
                }
                "success" -> {
                    val freq = if (t < 0.16f) 523.25f else if (t < 0.32f) 659.25f else 783.99f
                    val env = exp(-(t % 0.16f) * 4f) * (1f - normT * 0.4f)
                    sin(2.0 * PI * freq * t).toFloat() * env
                }
                "impact" -> {
                    val env = exp(-t * 7.5f)
                    val sub = sin(2.0 * PI * (55f + 90f * exp(-t * 18f)) * t).toFloat()
                    val punch = (rng.nextFloat() * 2f - 1f) * exp(-t * 22f) * 0.45f
                    (sub * 0.75f + punch) * env
                }
                "riser" -> {
                    val env = normT * normT
                    val freq = 110f + 780f * env
                    sin(2.0 * PI * freq * t).toFloat() * env
                }
                "error" -> {
                    val env = (1f - normT)
                    val saw = ((t * 165f) % 1f) * 2f - 1f
                    saw * env * 0.6f
                }
                "calm" -> {
                    val chord = (sin(2.0 * PI * 220.0 * t) + sin(2.0 * PI * 277.18 * t) + sin(2.0 * PI * 329.63 * t)).toFloat() / 3f
                    val fade = sin(normT * PI).toFloat()
                    chord * fade * 0.45f
                }
                "upbeat" -> {
                    val beat = (t * 4f).toInt() % 4
                    val notes = floatArrayOf(261.63f, 329.63f, 392.00f, 523.25f)
                    val env = exp(-((t * 4f) % 1f) * 4f)
                    sin(2.0 * PI * notes[beat] * t).toFloat() * env * 0.5f
                }
                "cinematic" -> {
                    val drone = (sin(2.0 * PI * 110.0 * t) + 0.5 * sin(2.0 * PI * 164.81 * t)).toFloat() * 0.5f
                    drone * (1f - normT * 0.2f)
                }
                else -> {
                    val env = exp(-t * 12f)
                    sin(2.0 * PI * 440.0 * t).toFloat() * env
                }
            }
            pcm[i] = (sample * amp).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return pcm
    }

    /**
     * Mixes all AudioClips in a Project into a single timeline PCM buffer for offline MP4 AAC muxing.
     */
    fun mixProjectAudio(project: Project, totalDurationSec: Float): ShortArray {
        val totalSamples = (totalDurationSec.coerceIn(0.5f, 180f) * SAMPLE_RATE).toInt()
        val mixed = IntArray(totalSamples)

        for (clip in project.audio) {
            val clipPcm = synthesizeClipPcm(clip.src, clip.duration, clip.volume)
            val startSample = (clip.start * SAMPLE_RATE).toInt().coerceAtLeast(0)
            for (i in clipPcm.indices) {
                val targetIdx = startSample + i
                if (targetIdx >= totalSamples) break
                mixed[targetIdx] += clipPcm[i].toInt()
            }
        }

        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            out[i] = mixed[i].coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    fun playPreviewSfx(scope: CoroutineScope, src: String, durationSec: Float = 0.8f, volume: Float = 0.75f) {
        scope.launch(Dispatchers.Default) {
            try {
                val pcm = synthesizeClipPcm(src, durationSec.coerceAtMost(2.5f), volume)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay((durationSec * 1000L).toLong() + 100L)
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }
}
