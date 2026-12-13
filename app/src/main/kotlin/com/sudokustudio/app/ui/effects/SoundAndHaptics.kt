package com.sudokustudio.app.ui.effects

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundAndHaptics(private val context: Context) {

    var soundEnabled: Boolean = true
    var hapticsEnabled: Boolean = true

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val tapTone = synthTone(freqHz = 660.0, durationMs = 28, decay = 18.0, volume = 0.22)
    private val placeTone = synthTone(freqHz = 880.0, durationMs = 55, decay = 12.0, volume = 0.30)
    private val noteTone = synthTone(freqHz = 1175.0, durationMs = 26, decay = 20.0, volume = 0.18)
    private val errorTone = synthTone(freqHz = 210.0, durationMs = 110, decay = 8.0, volume = 0.32)
    private val unitCompleteTone = synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.50), noteMs = 65)
    private val victoryTone = synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.50, 1318.51), noteMs = 90)

    fun onCellTap() {
        hapticTick(10, 35)
        if (soundEnabled) playBuffer(tapTone)
    }

    fun onPlaceDigit() {
        hapticTick(18, 70)
        if (soundEnabled) playBuffer(placeTone)
    }

    fun onNoteToggle() {
        hapticTick(8, 30)
        if (soundEnabled) playBuffer(noteTone)
    }

    fun onError() {
        hapticError()
        if (soundEnabled) playBuffer(errorTone)
    }

    fun onUnitComplete() {
        hapticTick(28, 120)
        if (soundEnabled) playBuffer(unitCompleteTone)
    }

    fun onVictory() {
        hapticTick(45, 180)
        if (soundEnabled) playBuffer(victoryTone)
    }

    private fun vibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun hapticTick(durationMs: Long, amplitude: Int) {
        if (!hapticsEnabled) return
        val v = vibrator() ?: return
        if (!v.hasVibrator()) return
        runCatching {
            v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        }
    }

    private fun hapticError() {
        if (!hapticsEnabled) return
        val v = vibrator() ?: return
        if (!v.hasVibrator()) return
        runCatching {
            v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 28, 35, 28), intArrayOf(0, 140, 0, 110), -1))
        }
    }

    private fun playBuffer(pcm: ShortArray) {
        scope.launch {
            runCatching {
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
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((pcm.size * 1000L) / SAMPLE_RATE + 40L)
                track.release()
            }
        }
    }

    private companion object {
        const val SAMPLE_RATE = 22050

        fun synthTone(freqHz: Double, durationMs: Int, decay: Double, volume: Double): ShortArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-decay * t)
                val wave = sin(2.0 * PI * freqHz * t) + 0.25 * sin(4.0 * PI * freqHz * t)
                (wave * env * volume * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        fun synthArpeggio(freqs: List<Double>, noteMs: Int): ShortArray {
            val perNote = (SAMPLE_RATE * noteMs) / 1000
            val tail = (SAMPLE_RATE * 140) / 1000
            val total = freqs.size * perNote + tail
            val out = DoubleArray(total)
            freqs.forEachIndexed { idx, f ->
                val start = idx * perNote
                val len = perNote + tail
                for (j in 0 until len) {
                    if (start + j >= total) break
                    val t = j.toDouble() / SAMPLE_RATE
                    val env = exp(-9.5 * t)
                    out[start + j] += sin(2.0 * PI * f * t) * env * 0.22
                }
            }
            return ShortArray(total) { i ->
                (out[i] * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
    }
}
