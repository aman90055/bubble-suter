package com.example.game

import android.media.AudioFormat
import android.media.AudioManager as AndroidAudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.sin

object AudioManager {
    private val scope = CoroutineScope(Dispatchers.Default)

    @Volatile
    var isMuted = false

    @Volatile
    var isSfxEnabled = true

    @Volatile
    var isBgmEnabled = false
        set(value) {
            field = value
            if (value) {
                startBgm()
            } else {
                stopBgm()
            }
        }

    private var bgmJob: kotlinx.coroutines.Job? = null

    fun startBgm() {
        if (!isBgmEnabled || isMuted) return
        stopBgm()
        bgmJob = scope.launch(Dispatchers.Default) {
            // Nostalgic cozy lofi chord progression
            val chords = listOf(
                listOf(261.63f, 329.63f, 392.00f, 523.25f), // C4, E4, G4, C5 (C Major)
                listOf(349.23f, 440.00f, 523.25f, 698.46f), // F4, A4, C5, F5 (F Major)
                listOf(392.00f, 493.88f, 587.33f, 783.99f), // G4, B4, D5, G5 (G Major)
                listOf(293.66f, 349.23f, 440.00f, 587.33f)  // D4, F4, A4, D5 (D Minor)
            )
            while (isBgmEnabled && !isMuted) {
                for (chord in chords) {
                    for (note in chord) {
                        if (!isBgmEnabled || isMuted) break
                        playTone(frequency = note, durationMs = 280, volume = 0.05f)
                        kotlinx.coroutines.delay(200)
                    }
                    if (!isBgmEnabled || isMuted) break
                    kotlinx.coroutines.delay(400)
                }
            }
        }
    }

    fun stopBgm() {
        bgmJob?.cancel()
        bgmJob = null
    }

    fun playBounce() {
        if (isMuted || !isSfxEnabled) return
        // Trigger subtle responsive haptic click
        HapticManager.vibrate(14)
        scope.launch {
            playTone(frequency = 520f, durationMs = 45, volume = 0.4f)
        }
    }

    fun playPop() {
        if (isMuted || !isSfxEnabled) return
        // Trigger responsive popping haptic thump
        HapticManager.vibrate(32)
        scope.launch {
            // Linear pitch sweep from low to high creating a beautiful physical popping water-droplet sound
            playSweep(startFreq = 320f, endFreq = 1100f, durationMs = 55, volume = 0.75f)
        }
    }

    fun playGameOver() {
        if (isMuted || !isSfxEnabled) return
        HapticManager.vibrate(180)
        scope.launch {
            // Nostalgic retro game-over descending tones
            playTone(frequency = 240f, durationMs = 180, volume = 0.7f)
            playTone(frequency = 200f, durationMs = 180, volume = 0.7f)
            playTone(frequency = 150f, durationMs = 350, volume = 0.85f)
        }
    }

    fun playGameComplete() {
        if (isMuted || !isSfxEnabled) return
        HapticManager.vibrate(100)
        scope.launch {
            // Ascending major arpeggio for stage complete chimes
            playTone(frequency = 523.25f, durationMs = 100, volume = 0.5f) // C5
            playTone(frequency = 659.25f, durationMs = 100, volume = 0.5f) // E5
            playTone(frequency = 783.99f, durationMs = 100, volume = 0.5f) // G5
            playTone(frequency = 1046.50f, durationMs = 250, volume = 0.75f) // C6
        }
    }

    private fun playTone(frequency: Float, durationMs: Int, volume: Float) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
            val sample = DoubleArray(numSamples)
            val generatedSnd = ByteArray(2 * numSamples)

            for (i in 0 until numSamples) {
                sample[i] = sin(2 * Math.PI * i / (sampleRate / frequency))
            }

            var idx = 0
            for (dVal in sample) {
                val valSample = (dVal * 32767 * volume).toInt().toShort()
                generatedSnd[idx++] = (valSample.toInt() and 0x00ff).toByte()
                generatedSnd[idx++] = ((valSample.toInt() and 0xff00) ushr 8).toByte()
            }

            val audioTrack = AudioTrack(
                AndroidAudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                generatedSnd.size,
                AudioTrack.MODE_STATIC
            )
            audioTrack.write(generatedSnd, 0, generatedSnd.size)
            audioTrack.play()
            Thread.sleep(durationMs.toLong() + 15)
            audioTrack.stop()
            audioTrack.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun playSweep(startFreq: Float, endFreq: Float, durationMs: Int, volume: Float) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
            val sample = DoubleArray(numSamples)
            val generatedSnd = ByteArray(2 * numSamples)

            for (i in 0 until numSamples) {
                val progress = i.toFloat() / numSamples
                val currentFreq = startFreq + (endFreq - startFreq) * progress
                sample[i] = sin(2 * Math.PI * i / (sampleRate / currentFreq))
            }

            var idx = 0
            for (dVal in sample) {
                val valSample = (dVal * 32767 * volume).toInt().toShort()
                generatedSnd[idx++] = (valSample.toInt() and 0x00ff).toByte()
                generatedSnd[idx++] = ((valSample.toInt() and 0xff00) ushr 8).toByte()
            }

            val audioTrack = AudioTrack(
                AndroidAudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                generatedSnd.size,
                AudioTrack.MODE_STATIC
            )
            audioTrack.write(generatedSnd, 0, generatedSnd.size)
            audioTrack.play()
            Thread.sleep(durationMs.toLong() + 15)
            audioTrack.stop()
            audioTrack.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
