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

    private data class NoteSpec(
        val startMs: Int,
        val durationMs: Int,
        val startFreq: Double,
        val endFreq: Double = startFreq,
        val gain: Double = 0.40,
        val harmonicRatio: Double = 1.5,
        val harmonicMix: Double = 0.30,
        val shimmerMix: Double = 0.12,
        val decayRate: Double = 4.6
    )

    fun playShoot() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(
                    startMs = 0,
                    durationMs = 95,
                    startFreq = 290.0,
                    endFreq = 660.0,
                    gain = 0.42,
                    harmonicRatio = 2.0,
                    harmonicMix = 0.18,
                    shimmerMix = 0.0,
                    decayRate = 3.8
                )
            )
        )
    }

    fun playLand() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(
                    startMs = 0,
                    durationMs = 75,
                    startFreq = 220.0,
                    endFreq = 110.0,
                    gain = 0.38,
                    harmonicRatio = 1.5,
                    harmonicMix = 0.15,
                    shimmerMix = 0.0,
                    decayRate = 5.2
                )
            )
        )
    }

    fun playBlocked() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 75, 175.0, 125.0, gain = 0.40, harmonicRatio = 1.41, harmonicMix = 0.25, shimmerMix = 0.0),
                NoteSpec(80, 95, 145.0, 96.0, gain = 0.38, harmonicRatio = 1.41, harmonicMix = 0.25, shimmerMix = 0.0)
            )
        )
    }

    fun playMerge(combo: Int) {
        if (!enabled) return
        val idx = (combo - 1).coerceIn(0, scaleHz.lastIndex)
        val freq = scaleHz[idx]
        playSequence(
            listOf(
                NoteSpec(
                    startMs = 0,
                    durationMs = 190,
                    startFreq = freq,
                    endFreq = freq,
                    gain = 0.50,
                    harmonicRatio = 1.5,
                    harmonicMix = 0.35,
                    shimmerMix = 0.16,
                    decayRate = 4.8
                )
            )
        )
    }

    /**
     * Distinct encouraging praise jingles mapped to combo tier ("Nice!", "Great!", "Awesome!",
     * "So Good!", "Unbelievable!") with rotating melodic variants to keep gameplay rewarding.
     */
    fun playPraise(combo: Int) {
        if (!enabled) return
        val variant = praiseCounter.getAndIncrement() % 2
        val notes = when {
            combo <= 2 -> {
                if (variant == 0) {
                    listOf(
                        NoteSpec(0, 120, 659.25, gain = 0.38, decayRate = 4.5),
                        NoteSpec(75, 210, 987.77, gain = 0.46, decayRate = 4.0)
                    )
                } else {
                    listOf(
                        NoteSpec(0, 120, 783.99, gain = 0.38, decayRate = 4.5),
                        NoteSpec(75, 210, 1174.66, gain = 0.46, decayRate = 4.0)
                    )
                }
            }
            combo == 3 -> {
                if (variant == 0) {
                    listOf(
                        NoteSpec(0, 110, 523.25, gain = 0.38),
                        NoteSpec(70, 115, 659.25, gain = 0.42),
                        NoteSpec(140, 130, 783.99, gain = 0.45),
                        NoteSpec(210, 260, 1046.50, gain = 0.50, decayRate = 3.8)
                    )
                } else {
                    listOf(
                        NoteSpec(0, 110, 587.33, gain = 0.38),
                        NoteSpec(70, 115, 739.99, gain = 0.42),
                        NoteSpec(140, 130, 880.00, gain = 0.45),
                        NoteSpec(210, 260, 1174.66, gain = 0.50, decayRate = 3.8)
                    )
                }
            }
            combo == 4 -> {
                listOf(
                    NoteSpec(0, 110, 587.33, gain = 0.38),
                    NoteSpec(65, 110, 739.99, gain = 0.42),
                    NoteSpec(130, 120, 880.00, gain = 0.45),
                    NoteSpec(195, 140, 1174.66, gain = 0.48),
                    NoteSpec(265, 280, 1479.98, gain = 0.52, decayRate = 3.6)
                )
            }
            combo == 5 -> {
                listOf(
                    NoteSpec(0, 110, 659.25, gain = 0.40),
                    NoteSpec(60, 110, 830.61, gain = 0.42),
                    NoteSpec(120, 120, 987.77, gain = 0.45),
                    NoteSpec(180, 140, 1318.51, gain = 0.48),
                    NoteSpec(245, 300, 1661.22, gain = 0.52, decayRate = 3.4)
                )
            }
            else -> {
                // "Unbelievable!" grand euphoric chord cascade
                listOf(
                    NoteSpec(0, 120, 523.25, gain = 0.40),
                    NoteSpec(55, 120, 659.25, gain = 0.42),
                    NoteSpec(110, 120, 783.99, gain = 0.44),
                    NoteSpec(165, 140, 987.77, gain = 0.46),
                    NoteSpec(220, 180, 1046.50, gain = 0.50),
                    NoteSpec(275, 340, 1318.51, gain = 0.52, decayRate = 3.2),
                    NoteSpec(275, 340, 1567.98, gain = 0.34, decayRate = 3.4)
                )
            }
        }
        playSequence(notes)
    }

    fun playCoin() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 95, 1318.51, gain = 0.38, harmonicRatio = 1.5, decayRate = 5.0),
                NoteSpec(70, 165, 1760.00, gain = 0.44, harmonicRatio = 1.5, decayRate = 4.2)
            )
        )
    }

    fun playNewHighScore() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 120, 523.25, gain = 0.42),
                NoteSpec(85, 120, 659.25, gain = 0.44),
                NoteSpec(170, 130, 783.99, gain = 0.46),
                NoteSpec(255, 150, 1046.50, gain = 0.48),
                NoteSpec(345, 340, 1318.51, gain = 0.52, decayRate = 3.3),
                NoteSpec(345, 340, 1046.50, gain = 0.30, decayRate = 3.5)
            )
        )
    }

    fun playStageUnlock() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 120, 523.25, gain = 0.42),
                NoteSpec(95, 120, 659.25, gain = 0.44),
                NoteSpec(190, 140, 783.99, gain = 0.46),
                NoteSpec(290, 280, 1046.50, gain = 0.50, decayRate = 3.6)
            )
        )
    }

    fun playHintHammerReady() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 70, 440.0, 660.0, gain = 0.38, harmonicRatio = 2.0, decayRate = 5.2),
                NoteSpec(55, 105, 880.0, 880.0, gain = 0.34, harmonicRatio = 1.5, decayRate = 5.0)
            )
        )
    }

    fun playHammer() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 175, 290.0, 62.0, gain = 0.54, harmonicRatio = 1.4, harmonicMix = 0.30, shimmerMix = 0.0, decayRate = 3.9),
                NoteSpec(25, 120, 1320.0, 780.0, gain = 0.30, harmonicRatio = 1.5, harmonicMix = 0.25, shimmerMix = 0.20, decayRate = 5.8)
            )
        )
    }

    fun playHintSwapReady() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 75, 523.25, 659.25, gain = 0.38, decayRate = 5.0),
                NoteSpec(65, 110, 783.99, 987.77, gain = 0.40, decayRate = 4.6)
            )
        )
    }

    fun playSwapSelect() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 80, 620.0, 920.0, gain = 0.38, harmonicRatio = 1.5, decayRate = 5.2)
            )
        )
    }

    fun playSwap() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 95, 440.0, 740.0, gain = 0.38, harmonicRatio = 1.5, decayRate = 4.8),
                NoteSpec(70, 125, 880.0, 587.33, gain = 0.42, harmonicRatio = 1.5, decayRate = 4.5)
            )
        )
    }

    fun playUndo() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 80, 987.77, gain = 0.36, decayRate = 5.0),
                NoteSpec(55, 85, 783.99, gain = 0.38, decayRate = 4.8),
                NoteSpec(115, 145, 587.33, 880.00, gain = 0.42, decayRate = 4.2)
            )
        )
    }

    fun playAdPrompt() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 80, 880.0, gain = 0.36, decayRate = 5.0),
                NoteSpec(65, 130, 1174.66, 1318.51, gain = 0.40, decayRate = 4.5)
            )
        )
    }

    fun playAdReward() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 105, 783.99, gain = 0.40),
                NoteSpec(80, 105, 987.77, gain = 0.42),
                NoteSpec(160, 115, 1174.66, gain = 0.45),
                NoteSpec(245, 260, 1567.98, gain = 0.50, decayRate = 3.5)
            )
        )
    }

    fun playCancel() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 65, 520.0, 340.0, gain = 0.30, harmonicRatio = 1.5, shimmerMix = 0.0, decayRate = 5.5)
            )
        )
    }

    fun playClick() {
        if (!enabled) return
        playSequence(
            listOf(
                NoteSpec(0, 50, 740.0, 520.0, gain = 0.34, harmonicRatio = 1.5, shimmerMix = 0.0, decayRate = 6.0)
            )
        )
    }

    fun playGameOver() {
        if (!enabled) return
        playSequence(
            listOf(
                // 4-step descending cadence + warm low sub-octave
                NoteSpec(0, 190, 392.00, 369.99, gain = 0.42, harmonicRatio = 1.5, harmonicMix = 0.25, shimmerMix = 0.0, decayRate = 3.8),
                NoteSpec(0, 190, 196.00, 185.00, gain = 0.24, harmonicRatio = 1.0, harmonicMix = 0.0, shimmerMix = 0.0, decayRate = 4.0),
                NoteSpec(155, 190, 349.23, 329.63, gain = 0.42, harmonicRatio = 1.5, harmonicMix = 0.25, shimmerMix = 0.0, decayRate = 3.8),
                NoteSpec(155, 190, 174.61, 164.81, gain = 0.24, harmonicRatio = 1.0, harmonicMix = 0.0, shimmerMix = 0.0, decayRate = 4.0),
                NoteSpec(310, 200, 311.13, 293.66, gain = 0.44, harmonicRatio = 1.5, harmonicMix = 0.25, shimmerMix = 0.0, decayRate = 3.6),
                NoteSpec(310, 200, 155.56, 146.83, gain = 0.26, harmonicRatio = 1.0, harmonicMix = 0.0, shimmerMix = 0.0, decayRate = 3.8),
                NoteSpec(470, 440, 261.63, 220.00, gain = 0.48, harmonicRatio = 1.5, harmonicMix = 0.28, shimmerMix = 0.0, decayRate = 3.0),
                NoteSpec(470, 440, 130.81, 110.00, gain = 0.30, harmonicRatio = 1.0, harmonicMix = 0.0, shimmerMix = 0.0, decayRate = 3.2)
            )
        )
    }

    private fun playSequence(notes: List<NoteSpec>) {
        scope.launch {
            val samples = renderSequence(notes)
            playBufferSync(samples)
        }
    }

    private fun renderSequence(notes: List<NoteSpec>): ShortArray {
        val totalMs = notes.maxOfOrNull { it.startMs + it.durationMs } ?: 80
        val rawSampleCount = ((sampleRate.toLong() * totalMs) / 1000L).toInt().coerceAtLeast(1)
        val minSamples = (minBufferBytes + 1) / 2
        val totalSamples = maxOf(rawSampleCount, minSamples)
        val mix = DoubleArray(totalSamples)

        for (note in notes) {
            val startIdx = ((sampleRate.toLong() * note.startMs) / 1000L).toInt()
            val count = ((sampleRate.toLong() * note.durationMs) / 1000L).toInt().coerceAtLeast(1)
            var phase = 0.0
            var harmPhase = 0.0
            var shimmerPhase = 0.0
            for (i in 0 until count) {
                val outIdx = startIdx + i
                if (outIdx >= rawSampleCount) break
                val t = i.toDouble() / count
                val freq = note.startFreq + (note.endFreq - note.startFreq) * t
                phase += 2.0 * PI * freq / sampleRate
                harmPhase += 2.0 * PI * (freq * note.harmonicRatio) / sampleRate
                shimmerPhase += 2.0 * PI * (freq * 2.0) / sampleRate

                val env = exp(-note.decayRate * t) * (1.0 - exp(-65.0 * t)) * (1.0 - t * 0.12)
                val wave = sin(phase) +
                    note.harmonicMix * sin(harmPhase) +
                    note.shimmerMix * sin(shimmerPhase)
                mix[outIdx] += wave * env * note.gain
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
