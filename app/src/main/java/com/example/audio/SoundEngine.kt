package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Rich physical-inspired game audio synthesizer: combines warm detuned chorus chords,
 * marimba/crystal mallet transients, woody percussive thumps, and airy noise whooshes
 * so gameplay feedback sounds tactile and engaging instead of plain electronic beeps.
 */
class SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 44100
    private val praiseCounter = AtomicInteger(0)

    private val minBufferBytes: Int by lazy {
        runCatching {
            AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)
        }.getOrDefault(4096)
    }

    private val scaleHz = doubleArrayOf(
        523.25,  // C5
        587.33,  // D5
        659.25,  // E5
        783.99,  // G5
        880.00,  // A5
        1046.50, // C6
        1174.66, // D6
        1318.51  // E6
    )

    @Volatile
    var enabled: Boolean = true

    private enum class Timbre {
        MARIMBA_BELL, // Warm glassy wood-bell with soft detuned chorus + mallet strike
        CRYSTAL_CHIME, // Bright shimmering harp/bell with octave sparkle
        WOOD_THUMP,   // Tactile physical cube landing / peg clack
        AIR_WHOOSH,   // Soft filtered noise + pitch glide (for shoot / swap)
        WARM_BRASS    // Rich harmonic low-mid chord (for fanfare & dramatic cadence)
    }

    private data class VoiceSpec(
        val startMs: Int,
        val durationMs: Int,
        val startFreq: Double,
        val endFreq: Double = startFreq,
        val gain: Double = 0.42,
        val timbre: Timbre = Timbre.MARIMBA_BELL,
        val decayRate: Double = 4.6,
        val noiseGain: Double = 0.0
    )

    fun playShoot() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 115, 220.0, 480.0, gain = 0.28, timbre = Timbre.AIR_WHOOSH, decayRate = 4.2, noiseGain = 0.22),
                VoiceSpec(0, 75, 260.0, 390.0, gain = 0.30, timbre = Timbre.WOOD_THUMP, decayRate = 5.5)
            )
        )
    }

    fun playLand() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 85, 210.0, 105.0, gain = 0.44, timbre = Timbre.WOOD_THUMP, decayRate = 6.2, noiseGain = 0.14),
                VoiceSpec(0, 50, 420.0, 220.0, gain = 0.16, timbre = Timbre.MARIMBA_BELL, decayRate = 8.0)
            )
        )
    }

    fun playBlocked() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 80, 155.0, 105.0, gain = 0.42, timbre = Timbre.WOOD_THUMP, decayRate = 5.5, noiseGain = 0.12),
                VoiceSpec(75, 105, 130.0, 88.0, gain = 0.40, timbre = Timbre.WOOD_THUMP, decayRate = 5.0, noiseGain = 0.10)
            )
        )
    }

    fun playMerge(combo: Int) {
        if (!enabled) return
        val idx = (combo - 1).coerceIn(0, scaleHz.lastIndex)
        val freq = scaleHz[idx]
        playVoices(
            listOf(
                // Juicy bubble pop rise + warm marimba chord bloom
                VoiceSpec(0, 70, freq * 0.55, freq, gain = 0.34, timbre = Timbre.WOOD_THUMP, decayRate = 6.0),
                VoiceSpec(12, 220, freq, freq, gain = 0.46, timbre = Timbre.MARIMBA_BELL, decayRate = 4.4),
                VoiceSpec(18, 200, freq * 1.5, freq * 1.5, gain = 0.18, timbre = Timbre.CRYSTAL_CHIME, decayRate = 5.0)
            )
        )
    }

    fun playPraise(combo: Int) {
        if (!enabled) return
        val variant = praiseCounter.getAndIncrement() % 2
        val voices = when {
            combo <= 2 -> {
                if (variant == 0) {
                    listOf(
                        VoiceSpec(0, 140, 659.25, gain = 0.34, timbre = Timbre.MARIMBA_BELL),
                        VoiceSpec(70, 240, 987.77, gain = 0.42, timbre = Timbre.CRYSTAL_CHIME, decayRate = 3.8),
                        VoiceSpec(70, 240, 659.25, gain = 0.20, timbre = Timbre.WARM_BRASS, decayRate = 4.2)
                    )
                } else {
                    listOf(
                        VoiceSpec(0, 140, 783.99, gain = 0.34, timbre = Timbre.MARIMBA_BELL),
                        VoiceSpec(70, 240, 1174.66, gain = 0.42, timbre = Timbre.CRYSTAL_CHIME, decayRate = 3.8),
                        VoiceSpec(70, 240, 783.99, gain = 0.20, timbre = Timbre.WARM_BRASS, decayRate = 4.2)
                    )
                }
            }
            combo == 3 -> {
                listOf(
                    VoiceSpec(0, 130, 523.25, gain = 0.34, timbre = Timbre.MARIMBA_BELL),
                    VoiceSpec(65, 135, 659.25, gain = 0.38, timbre = Timbre.MARIMBA_BELL),
                    VoiceSpec(130, 150, 783.99, gain = 0.40, timbre = Timbre.CRYSTAL_CHIME),
                    VoiceSpec(195, 290, 1046.50, gain = 0.46, timbre = Timbre.CRYSTAL_CHIME, decayRate = 3.4),
                    VoiceSpec(195, 290, 523.25, gain = 0.24, timbre = Timbre.WARM_BRASS, decayRate = 3.6)
                )
            }
            combo == 4 -> {
                listOf(
                    VoiceSpec(0, 130, 587.33, gain = 0.34, timbre = Timbre.MARIMBA_BELL),
                    VoiceSpec(60, 130, 739.99, gain = 0.38, timbre = Timbre.MARIMBA_BELL),
                    VoiceSpec(120, 140, 880.00, gain = 0.42, timbre = Timbre.CRYSTAL_CHIME),
                    VoiceSpec(180, 170, 1174.66, gain = 0.44, timbre = Timbre.CRYSTAL_CHIME),
                    VoiceSpec(245, 320, 1479.98, gain = 0.46, timbre = Timbre.CRYSTAL_CHIME, decayRate = 3.2),
                    VoiceSpec(245, 320, 587.33, gain = 0.26, timbre = Timbre.WARM_BRASS, decayRate = 3.4)
                )
            }
            combo == 5 -> {
                listOf(
                    VoiceSpec(0, 130, 659.25, gain = 0.36, timbre = Timbre.MARIMBA_BELL),
                    VoiceSpec(55, 130, 830.61, gain = 0.38, timbre = Timbre.MARIMBA_BELL),
                    VoiceSpec(110, 140, 987.77, gain = 0.40, timbre = Timbre.CRYSTAL_CHIME),
                    VoiceSpec(165, 160, 1318.51, gain = 0.44, timbre = Timbre.CRYSTAL_CHIME),
                    VoiceSpec(225, 340, 1661.22, gain = 0.46, timbre = Timbre.CRYSTAL_CHIME, decayRate = 3.0),
                    VoiceSpec(225, 340, 659.25, gain = 0.28, timbre = Timbre.WARM_BRASS, decayRate = 3.2)
                )
            }
            else -> {
                listOf(
                    VoiceSpec(0, 140, 523.25, gain = 0.36, timbre = Timbre.MARIMBA_BELL),
                    VoiceSpec(50, 140, 659.25, gain = 0.38, timbre = Timbre.MARIMBA_BELL),
                    VoiceSpec(100, 140, 783.99, gain = 0.40, timbre = Timbre.CRYSTAL_CHIME),
                    VoiceSpec(150, 160, 987.77, gain = 0.42, timbre = Timbre.CRYSTAL_CHIME),
                    VoiceSpec(205, 220, 1046.50, gain = 0.44, timbre = Timbre.CRYSTAL_CHIME),
                    VoiceSpec(260, 380, 1318.51, gain = 0.46, timbre = Timbre.CRYSTAL_CHIME, decayRate = 2.9),
                    VoiceSpec(260, 380, 523.25, gain = 0.30, timbre = Timbre.WARM_BRASS, decayRate = 3.1)
                )
            }
        }
        playVoices(voices)
    }

    fun playCoin() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 110, 1318.51, gain = 0.34, timbre = Timbre.CRYSTAL_CHIME, decayRate = 5.2),
                VoiceSpec(65, 195, 1760.00, gain = 0.42, timbre = Timbre.CRYSTAL_CHIME, decayRate = 4.0),
                VoiceSpec(65, 160, 880.00, gain = 0.18, timbre = Timbre.MARIMBA_BELL, decayRate = 4.6)
            )
        )
    }

    fun playNewHighScore() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 140, 523.25, gain = 0.36, timbre = Timbre.MARIMBA_BELL),
                VoiceSpec(80, 140, 659.25, gain = 0.38, timbre = Timbre.MARIMBA_BELL),
                VoiceSpec(160, 150, 783.99, gain = 0.40, timbre = Timbre.CRYSTAL_CHIME),
                VoiceSpec(240, 180, 1046.50, gain = 0.44, timbre = Timbre.CRYSTAL_CHIME),
                VoiceSpec(325, 380, 1318.51, gain = 0.46, timbre = Timbre.CRYSTAL_CHIME, decayRate = 3.0),
                VoiceSpec(325, 380, 523.25, gain = 0.28, timbre = Timbre.WARM_BRASS, decayRate = 3.2)
            )
        )
    }

    fun playStageUnlock() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 140, 523.25, gain = 0.38, timbre = Timbre.MARIMBA_BELL),
                VoiceSpec(90, 140, 659.25, gain = 0.40, timbre = Timbre.MARIMBA_BELL),
                VoiceSpec(180, 160, 783.99, gain = 0.42, timbre = Timbre.CRYSTAL_CHIME),
                VoiceSpec(275, 320, 1046.50, gain = 0.46, timbre = Timbre.CRYSTAL_CHIME, decayRate = 3.2),
                VoiceSpec(275, 320, 523.25, gain = 0.26, timbre = Timbre.WARM_BRASS, decayRate = 3.4)
            )
        )
    }

    fun playWheelTick() {
        if (!enabled) return
        playVoices(
            listOf(
                // Tactile wooden/acrylic peg clack (no electronic beep)
                VoiceSpec(0, 38, 340.0, 175.0, gain = 0.34, timbre = Timbre.WOOD_THUMP, decayRate = 9.0, noiseGain = 0.18)
            )
        )
    }

    fun playDailyRewardWin() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 130, 523.25, gain = 0.34, timbre = Timbre.WARM_BRASS, decayRate = 4.0),
                VoiceSpec(65, 130, 659.25, gain = 0.36, timbre = Timbre.MARIMBA_BELL),
                VoiceSpec(130, 130, 783.99, gain = 0.38, timbre = Timbre.CRYSTAL_CHIME),
                VoiceSpec(195, 150, 987.77, gain = 0.40, timbre = Timbre.CRYSTAL_CHIME),
                VoiceSpec(260, 190, 1046.50, gain = 0.44, timbre = Timbre.CRYSTAL_CHIME),
                VoiceSpec(330, 420, 1318.51, gain = 0.46, timbre = Timbre.CRYSTAL_CHIME, decayRate = 2.8),
                VoiceSpec(330, 420, 783.99, gain = 0.30, timbre = Timbre.CRYSTAL_CHIME, decayRate = 3.0),
                VoiceSpec(330, 420, 523.25, gain = 0.28, timbre = Timbre.WARM_BRASS, decayRate = 3.0)
            )
        )
    }

    fun playHintHammerReady() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 75, 360.0, 480.0, gain = 0.34, timbre = Timbre.WOOD_THUMP, decayRate = 6.0, noiseGain = 0.12),
                VoiceSpec(50, 120, 783.99, gain = 0.32, timbre = Timbre.MARIMBA_BELL, decayRate = 5.0)
            )
        )
    }

    fun playHammer() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 190, 250.0, 55.0, gain = 0.56, timbre = Timbre.WOOD_THUMP, decayRate = 4.2, noiseGain = 0.30),
                VoiceSpec(15, 145, 980.0, 540.0, gain = 0.26, timbre = Timbre.CRYSTAL_CHIME, decayRate = 5.5)
            )
        )
    }

    fun playHintSwapReady() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 85, 523.25, gain = 0.32, timbre = Timbre.MARIMBA_BELL, decayRate = 5.2),
                VoiceSpec(60, 125, 783.99, gain = 0.36, timbre = Timbre.CRYSTAL_CHIME, decayRate = 4.6)
            )
        )
    }

    fun playSwapSelect() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 85, 480.0, 660.0, gain = 0.34, timbre = Timbre.MARIMBA_BELL, decayRate = 5.6)
            )
        )
    }

    fun playSwap() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 120, 320.0, 620.0, gain = 0.28, timbre = Timbre.AIR_WHOOSH, decayRate = 4.5, noiseGain = 0.20),
                VoiceSpec(45, 150, 659.25, 880.0, gain = 0.36, timbre = Timbre.MARIMBA_BELL, decayRate = 4.4)
            )
        )
    }

    fun playUndo() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 90, 880.00, gain = 0.30, timbre = Timbre.MARIMBA_BELL, decayRate = 5.2),
                VoiceSpec(55, 90, 659.25, gain = 0.32, timbre = Timbre.MARIMBA_BELL, decayRate = 5.0),
                VoiceSpec(110, 155, 523.25, 783.99, gain = 0.36, timbre = Timbre.CRYSTAL_CHIME, decayRate = 4.4)
            )
        )
    }

    fun playAdPrompt() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 85, 659.25, gain = 0.30, timbre = Timbre.MARIMBA_BELL, decayRate = 5.2),
                VoiceSpec(55, 145, 987.77, gain = 0.36, timbre = Timbre.CRYSTAL_CHIME, decayRate = 4.5)
            )
        )
    }

    fun playAdReward() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 120, 659.25, gain = 0.34, timbre = Timbre.MARIMBA_BELL),
                VoiceSpec(75, 120, 880.00, gain = 0.38, timbre = Timbre.MARIMBA_BELL),
                VoiceSpec(150, 140, 1046.50, gain = 0.42, timbre = Timbre.CRYSTAL_CHIME),
                VoiceSpec(230, 280, 1318.51, gain = 0.46, timbre = Timbre.CRYSTAL_CHIME, decayRate = 3.4)
            )
        )
    }

    fun playCancel() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 75, 420.0, 260.0, gain = 0.28, timbre = Timbre.WOOD_THUMP, decayRate = 6.2)
            )
        )
    }

    fun playClick() {
        if (!enabled) return
        playVoices(
            listOf(
                // Warm physical wood/resin tap instead of electronic click beep
                VoiceSpec(0, 52, 480.0, 240.0, gain = 0.32, timbre = Timbre.WOOD_THUMP, decayRate = 7.8, noiseGain = 0.12)
            )
        )
    }

    fun playGameOver() {
        if (!enabled) return
        playVoices(
            listOf(
                VoiceSpec(0, 210, 392.00, 369.99, gain = 0.38, timbre = Timbre.WARM_BRASS, decayRate = 3.6),
                VoiceSpec(160, 210, 349.23, 329.63, gain = 0.38, timbre = Timbre.WARM_BRASS, decayRate = 3.6),
                VoiceSpec(320, 220, 311.13, 293.66, gain = 0.40, timbre = Timbre.WARM_BRASS, decayRate = 3.4),
                VoiceSpec(485, 480, 261.63, 220.00, gain = 0.44, timbre = Timbre.WARM_BRASS, decayRate = 2.8),
                VoiceSpec(485, 480, 130.81, 110.00, gain = 0.28, timbre = Timbre.WOOD_THUMP, decayRate = 3.0)
            )
        )
    }

    private fun playVoices(voices: List<VoiceSpec>) {
        scope.launch {
            val samples = renderVoices(voices)
            playBufferSync(samples)
        }
    }

    private fun renderVoices(voices: List<VoiceSpec>): ShortArray {
        val totalMs = voices.maxOfOrNull { it.startMs + it.durationMs } ?: 80
        val rawSampleCount = ((sampleRate.toLong() * totalMs) / 1000L).toInt().coerceAtLeast(1)
        val minSamples = (minBufferBytes + 1) / 2
        val totalSamples = maxOf(rawSampleCount, minSamples)
        val mix = DoubleArray(totalSamples)
        val rng = Random(voices.size * 31 + totalMs)

        for (v in voices) {
            val startIdx = ((sampleRate.toLong() * v.startMs) / 1000L).toInt()
            val count = ((sampleRate.toLong() * v.durationMs) / 1000L).toInt().coerceAtLeast(1)
            var phase1 = 0.0
            var phase2 = 0.0
            var phase3 = 0.0
            var phaseOct = 0.0
            var lpNoise = 0.0

            for (i in 0 until count) {
                val outIdx = startIdx + i
                if (outIdx >= rawSampleCount) break
                val t = i.toDouble() / count
                val freq = v.startFreq + (v.endFreq - v.startFreq) * t

                phase1 += 2.0 * PI * freq / sampleRate
                phase2 += 2.0 * PI * (freq * 1.004) / sampleRate
                phase3 += 2.0 * PI * (freq * 1.5) / sampleRate
                phaseOct += 2.0 * PI * (freq * 2.0) / sampleRate

                val attack = 1.0 - exp(-90.0 * t)
                val env = exp(-v.decayRate * t) * attack * (1.0 - t * 0.10)

                val body = when (v.timbre) {
                    Timbre.MARIMBA_BELL -> {
                        val mallet = exp(-45.0 * t) * 0.22 * sin(phaseOct * 1.5)
                        0.68 * sin(phase1) + 0.22 * sin(phase2) + 0.18 * sin(phase3) + mallet
                    }
                    Timbre.CRYSTAL_CHIME -> {
                        0.55 * sin(phase1) + 0.25 * sin(phase2) + 0.26 * sin(phaseOct) + 0.12 * sin(phase3)
                    }
                    Timbre.WOOD_THUMP -> {
                        val knock = exp(-55.0 * t) * 0.35 * sin(phaseOct)
                        0.85 * sin(phase1) + knock
                    }
                    Timbre.AIR_WHOOSH -> {
                        0.50 * sin(phase1) + 0.20 * sin(phase3)
                    }
                    Timbre.WARM_BRASS -> {
                        0.56 * sin(phase1) + 0.24 * sin(phase2) + 0.28 * sin(phase3) + 0.16 * sin(phaseOct)
                    }
                }

                val white = rng.nextDouble() * 2.0 - 1.0
                lpNoise = lpNoise * 0.72 + white * 0.28
                val noisePart = if (v.noiseGain > 0.0) lpNoise * v.noiseGain * exp(-8.0 * t) else 0.0

                mix[outIdx] += (body * v.gain + noisePart) * env
            }
        }

        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val limited = tanh(mix[i])
            out[i] = (limited * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    private fun playBufferSync(samples: ShortArray) {
        runCatching {
            val bufferBytes = samples.size * 2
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
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            val waitMs = (samples.size * 1000L / sampleRate) + 25L
            Thread.sleep(waitMs)
            runCatching { track.stop() }
            track.release()
        }
    }
}
