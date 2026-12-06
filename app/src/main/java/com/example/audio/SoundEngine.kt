package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050
    private val scaleHz = doubleArrayOf(
        523.25, // C5
        587.33, // D5
        659.25, // E5
        783.99, // G5
        880.00, // A5
        1046.50, // C6
        1174.66, // D6
        1318.51  // E6
    )

    @Volatile
    var enabled: Boolean = true

    fun playShoot() {
        if (!enabled) return
        playTone(startFreq = 320.0, endFreq = 560.0, durationMs = 70, gain = 0.22)
    }

    fun playLand() {
        if (!enabled) return
        playTone(startFreq = 190.0, endFreq = 120.0, durationMs = 55, gain = 0.20)
    }

    fun playMerge(combo: Int) {
        if (!enabled) return
        val idx = (combo - 1).coerceIn(0, scaleHz.lastIndex)
        val freq = scaleHz[idx]
        playChime(freq = freq, harmonicFreq = freq * 1.5, durationMs = 150, gain = 0.30)
    }

    fun playCoin() {
        if (!enabled) return
        playChime(freq = 1318.5, harmonicFreq = 1975.5, durationMs = 120, gain = 0.22)
    }

    fun playStageUnlock() {
        if (!enabled) return
        scope.launch {
            playBufferSync(generateChime(523.25, 783.99, 110, 0.24))
            playBufferSync(generateChime(659.25, 987.77, 110, 0.26))
            playBufferSync(generateChime(783.99, 1174.66, 130, 0.28))
            playBufferSync(generateChime(1046.50, 1567.98, 220, 0.30))
        }
    }

    fun playHammer() {
        if (!enabled) return
        playTone(startFreq = 260.0, endFreq = 85.0, durationMs = 130, gain = 0.32)
    }

    fun playClick() {
        if (!enabled) return
        playTone(startFreq = 620.0, endFreq = 460.0, durationMs = 35, gain = 0.16)
    }

    fun playGameOver() {
        if (!enabled) return
        scope.launch {
            playBufferSync(generateTone(392.0, 349.23, 140, 0.24))
            playBufferSync(generateTone(329.63, 246.94, 240, 0.24))
        }
    }

    private fun playTone(startFreq: Double, endFreq: Double, durationMs: Int, gain: Double) {
        scope.launch {
            playBufferSync(generateTone(startFreq, endFreq, durationMs, gain))
        }
    }

    private fun playChime(freq: Double, harmonicFreq: Double, durationMs: Int, gain: Double) {
        scope.launch {
            playBufferSync(generateChime(freq, harmonicFreq, durationMs, gain))
        }
    }

    private fun generateTone(
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        gain: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-4.5 * t) * (1.0 - exp(-45.0 * t))
            val value = sin(phase) * env * gain
            samples[i] = (value * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }

    private fun generateChime(
        freq: Double,
        harmonicFreq: Double,
        durationMs: Int,
        gain: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val timeSec = i.toDouble() / sampleRate
            val env = exp(-5.0 * t) * (1.0 - exp(-60.0 * t))
            val fundamental = sin(2.0 * PI * freq * timeSec)
            val overtone = 0.35 * sin(2.0 * PI * harmonicFreq * timeSec)
            val value = (fundamental + overtone) * env * gain
            samples[i] = (value * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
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
            track.stop()
            track.release()
        }
    }
}
