package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.PowerUpType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesized Web-Audio-style PCM SFX engine using Android AudioTrack.
 * Zero external MP3s or copyrighted assets.
 */
class SoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var pitchScale: Float = 1.0f

    fun playButton() {
        if (!enabled) return
        playToneSequence(listOf(ToneStep(520f, 660f, 0.045f, 0.16f)))
    }

    fun playSwap() {
        if (!enabled) return
        playToneSequence(
            listOf(
                ToneStep(320f * pitchScale, 760f * pitchScale, 0.065f, 0.20f, wave = Wave.TRIANGLE),
                ToneStep(520f * pitchScale, 920f * pitchScale, 0.055f, 0.14f, wave = Wave.SINE)
            )
        )
    }

    fun playCoin() {
        if (!enabled) return
        playToneSequence(
            listOf(
                ToneStep(880f * pitchScale, 960f * pitchScale, 0.045f, 0.16f, wave = Wave.SINE),
                ToneStep(1320f * pitchScale, 1390f * pitchScale, 0.075f, 0.16f, wave = Wave.SINE)
            )
        )
    }

    fun playNearMiss(combo: Int) {
        if (!enabled) return
        val boost = (combo.coerceIn(1, 5) - 1) * 90f
        playToneSequence(
            listOf(
                ToneStep((620f + boost) * pitchScale, (840f + boost) * pitchScale, 0.06f, 0.19f, Wave.TRIANGLE),
                ToneStep((940f + boost) * pitchScale, (1180f + boost) * pitchScale, 0.08f, 0.18f, Wave.SINE)
            )
        )
    }

    fun playPowerUp(type: PowerUpType) {
        if (!enabled) return
        val steps = when (type) {
            PowerUpType.SHIELD -> listOf(
                ToneStep(440f, 660f, 0.07f, 0.20f, Wave.SINE),
                ToneStep(660f, 880f, 0.11f, 0.22f, Wave.TRIANGLE)
            )
            PowerUpType.SLOW_MO -> listOf(
                ToneStep(780f, 360f, 0.16f, 0.22f, Wave.SINE),
                ToneStep(360f, 240f, 0.12f, 0.16f, Wave.TRIANGLE)
            )
            PowerUpType.MAGNET -> listOf(
                ToneStep(520f, 780f, 0.06f, 0.18f, Wave.TRIANGLE),
                ToneStep(780f, 1040f, 0.09f, 0.20f, Wave.SINE)
            )
        }
        playToneSequence(steps)
    }

    fun playShieldBreak() {
        if (!enabled) return
        playToneSequence(
            listOf(
                ToneStep(560f, 180f, 0.14f, 0.25f, Wave.NOISE_MIX),
                ToneStep(260f, 120f, 0.12f, 0.20f, Wave.TRIANGLE)
            )
        )
    }

    fun playGatePass() {
        if (!enabled) return
        playToneSequence(
            listOf(ToneStep(740f * pitchScale, 1110f * pitchScale, 0.065f, 0.14f, Wave.SINE))
        )
    }

    fun playShatter() {
        if (!enabled) return
        playToneSequence(
            listOf(
                ToneStep(280f, 65f, 0.22f, 0.30f, Wave.NOISE_MIX),
                ToneStep(140f, 45f, 0.18f, 0.24f, Wave.SQUARE)
            )
        )
    }

    fun playLevelClear() {
        if (!enabled) return
        playToneSequence(
            listOf(
                ToneStep(523.25f, 523.25f, 0.09f, 0.20f, Wave.TRIANGLE),
                ToneStep(659.25f, 659.25f, 0.09f, 0.20f, Wave.TRIANGLE),
                ToneStep(783.99f, 783.99f, 0.10f, 0.22f, Wave.TRIANGLE),
                ToneStep(1046.5f, 1080f, 0.24f, 0.25f, Wave.SINE)
            )
        )
    }

    private enum class Wave { SINE, TRIANGLE, SQUARE, NOISE_MIX }

    private data class ToneStep(
        val startFreq: Float,
        val endFreq: Float,
        val durationSec: Float,
        val gain: Float,
        val wave: Wave = Wave.SINE
    )

    private fun playToneSequence(steps: List<ToneStep>) {
        scope.launch {
            try {
                val totalSamples = steps.sumOf { (it.durationSec * sampleRate).toInt() }.coerceAtLeast(1)
                val pcm = ShortArray(totalSamples)
                var cursor = 0
                var phase = 0.0

                for (step in steps) {
                    val count = (step.durationSec * sampleRate).toInt().coerceAtLeast(1)
                    for (i in 0 until count) {
                        val t = i.toFloat() / count
                        val freq = step.startFreq + (step.endFreq - step.startFreq) * t
                        phase += (2.0 * PI * freq) / sampleRate
                        val raw = when (step.wave) {
                            Wave.SINE -> sin(phase).toFloat()
                            Wave.TRIANGLE -> {
                                val norm = ((phase / (2.0 * PI)) % 1.0 + 1.0) % 1.0
                                if (norm < 0.5) (4.0 * norm - 1.0).toFloat() else (3.0 - 4.0 * norm).toFloat()
                            }
                            Wave.SQUARE -> if (sin(phase) >= 0.0) 0.7f else -0.7f
                            Wave.NOISE_MIX -> {
                                val n = Random.nextFloat() * 2f - 1f
                                (sin(phase).toFloat() * 0.45f + n * 0.55f)
                            }
                        }
                        val attack = (i / (sampleRate * 0.005f)).coerceIn(0f, 1f)
                        val decay = exp((-3.8f * t).toDouble()).toFloat()
                        val sample = (raw * step.gain * attack * decay * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                        if (cursor < totalSamples) {
                            pcm[cursor++] = sample
                        }
                    }
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val waitMs = ((totalSamples * 1000L) / sampleRate) + 45L
                kotlinx.coroutines.delay(waitMs)
                track.release()
            } catch (_: Throwable) {
                // Swallow audio errors gracefully on devices without audio sink
            }
        }
    }
}
