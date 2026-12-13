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
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh

enum class SoundStyle(val zhName: String, val enName: String) {
    CRYSTAL_GLASS("清脆水滴", "Crystal"),
    MARIMBA_WOOD("温润木琴", "Wood"),
    MECHANICAL_KEY("机械键盘", "Mechanical"),
    CHIME_ZEN("禅意风铃", "Zen Chime"),
    RETRO_8BIT("像素掌机", "8-Bit")
}

private class SoundBank(
    val tap: ShortArray,
    val place: ShortArray,
    val note: ShortArray,
    val error: ShortArray,
    val unitComplete: ShortArray,
    val victory: ShortArray
)

class SoundAndHaptics(private val context: Context) {

    var soundEnabled: Boolean = true
    var hapticsEnabled: Boolean = true
    var soundStyle: SoundStyle = SoundStyle.CRYSTAL_GLASS

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val banks: Map<SoundStyle, SoundBank> by lazy {
        SoundStyle.entries.associateWith { buildBank(it) }
    }

    private fun currentBank(): SoundBank = banks[soundStyle] ?: banks.values.first()

    fun onCellTap() {
        hapticTick(10, 35)
        if (soundEnabled) playBuffer(currentBank().tap)
    }

    fun onPlaceDigit() {
        hapticTick(18, 70)
        if (soundEnabled) playBuffer(currentBank().place)
    }

    fun onNoteToggle() {
        hapticTick(8, 30)
        if (soundEnabled) playBuffer(currentBank().note)
    }

    fun onError() {
        hapticError()
        if (soundEnabled) playBuffer(currentBank().error)
    }

    fun onUnitComplete() {
        hapticTick(28, 120)
        if (soundEnabled) playBuffer(currentBank().unitComplete)
    }

    fun onVictory() {
        hapticTick(45, 180)
        if (soundEnabled) playBuffer(currentBank().victory)
    }

    fun playPreview(style: SoundStyle) {
        hapticTick(14, 55)
        playBuffer((banks[style] ?: currentBank()).place)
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

        fun clampShort(sample: Double): Short =
            (sample * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()

        fun buildBank(style: SoundStyle): SoundBank = when (style) {
            SoundStyle.CRYSTAL_GLASS -> SoundBank(
                tap = synthCrystal(680.0, 30, decay = 22.0, volume = 0.22, bend = 0.06),
                place = synthCrystal(880.0, 62, decay = 14.0, volume = 0.28, bend = 0.08),
                note = synthCrystal(1220.0, 28, decay = 24.0, volume = 0.17, bend = 0.04),
                error = synthCrystal(205.0, 115, decay = 9.0, volume = 0.30, bend = -0.10),
                unitComplete = synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.50), noteMs = 62, decay = 10.5, harmonic = 0.25),
                victory = synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.50, 1318.51), noteMs = 88, decay = 8.5, harmonic = 0.25)
            )

            SoundStyle.MARIMBA_WOOD -> SoundBank(
                tap = synthWood(440.0, 42, decay = 32.0, volume = 0.28),
                place = synthWood(523.25, 72, decay = 22.0, volume = 0.34),
                note = synthWood(784.0, 36, decay = 36.0, volume = 0.22),
                error = synthWood(165.0, 125, decay = 14.0, volume = 0.36),
                unitComplete = synthArpeggio(listOf(523.25, 587.33, 659.25, 783.99), noteMs = 68, decay = 18.0, harmonic = 0.12),
                victory = synthArpeggio(listOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.50), noteMs = 78, decay = 15.0, harmonic = 0.12)
            )

            SoundStyle.MECHANICAL_KEY -> SoundBank(
                tap = synthSwitch(clickFreq = 1650.0, thockFreq = 210.0, durationMs = 26, volume = 0.28),
                place = synthSwitch(clickFreq = 1950.0, thockFreq = 250.0, durationMs = 36, volume = 0.34),
                note = synthSwitch(clickFreq = 2400.0, thockFreq = 310.0, durationMs = 22, volume = 0.24),
                error = synthDoubleThud(145.0, 110.0),
                unitComplete = synthArpeggio(listOf(440.0, 554.37, 659.25, 880.0), noteMs = 52, decay = 16.0, harmonic = 0.18),
                victory = synthArpeggio(listOf(440.0, 554.37, 659.25, 880.0, 1108.73), noteMs = 70, decay = 13.0, harmonic = 0.20)
            )

            SoundStyle.CHIME_ZEN -> SoundBank(
                tap = synthChime(740.0, 68, decay = 12.0, volume = 0.18),
                place = synthChime(587.33, 130, decay = 7.5, volume = 0.24),
                note = synthChime(987.77, 64, decay = 13.0, volume = 0.15),
                error = synthChime(196.0, 150, decay = 7.0, volume = 0.24),
                unitComplete = synthArpeggio(listOf(587.33, 659.25, 880.0, 1174.66), noteMs = 82, decay = 6.8, harmonic = 0.32),
                victory = synthArpeggio(listOf(587.33, 659.25, 783.99, 880.0, 1174.66), noteMs = 105, decay = 5.8, harmonic = 0.32)
            )

            SoundStyle.RETRO_8BIT -> SoundBank(
                tap = synthRetro(784.0, 784.0, 28, volume = 0.16),
                place = synthRetro(880.0, 1318.5, 58, volume = 0.19),
                note = synthRetro(1174.7, 1396.9, 30, volume = 0.14),
                error = synthRetro(330.0, 185.0, 130, volume = 0.22),
                unitComplete = synthRetroArpeggio(listOf(523.25, 659.25, 783.99, 1046.50), noteMs = 58),
                victory = synthRetroArpeggio(listOf(523.25, 659.25, 783.99, 1046.50, 783.99, 1046.50), noteMs = 76)
            )
        }

        fun synthCrystal(freqHz: Double, durationMs: Int, decay: Double, volume: Double, bend: Double): ShortArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            val dur = durationMs / 1000.0
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val env = min(1.0, t / 0.0015) * exp(-decay * t)
                val f = freqHz * (1.0 + bend * (t / dur))
                val wave = sin(2.0 * PI * f * t) + 0.24 * sin(4.0 * PI * f * t)
                clampShort(wave * env * volume)
            }
        }

        fun synthWood(freqHz: Double, durationMs: Int, decay: Double, volume: Double): ShortArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val atk = min(1.0, t / 0.0018)
                val env = atk * exp(-decay * t)
                val knock = exp(-140.0 * t) * sin(2.0 * PI * (freqHz * 3.98) * t) * 0.28
                val body = sin(2.0 * PI * freqHz * t) + 0.14 * sin(6.0 * PI * freqHz * t)
                clampShort((body * env + knock) * volume)
            }
        }

        fun synthSwitch(clickFreq: Double, thockFreq: Double, durationMs: Int, volume: Double): ShortArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            var lcg = 1337
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                lcg = (lcg * 1103515245 + 12345) and 0x7fffffff
                val noise = (lcg / 1073741823.5) - 1.0
                val transient = noise * exp(-280.0 * t) * 0.35
                val click = sin(2.0 * PI * clickFreq * t) * exp(-180.0 * t) * 0.45
                val thock = sin(2.0 * PI * thockFreq * t) * exp(-65.0 * t) * 0.55
                clampShort((transient + click + thock) * volume)
            }
        }

        fun synthDoubleThud(f1: Double, f2: Double): ShortArray {
            val first = synthSwitch(900.0, f1, 45, 0.28)
            val second = synthSwitch(750.0, f2, 55, 0.28)
            val gap = (SAMPLE_RATE * 28) / 1000
            return ShortArray(first.size + gap + second.size) { idx ->
                when {
                    idx < first.size -> first[idx]
                    idx >= first.size + gap -> second[idx - first.size - gap]
                    else -> 0
                }
            }
        }

        fun synthChime(freqHz: Double, durationMs: Int, decay: Double, volume: Double): ShortArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val atk = min(1.0, t / 0.0035)
                val env = atk * exp(-decay * t)
                val wave = sin(2.0 * PI * freqHz * t) +
                    0.32 * sin(2.0 * PI * (freqHz * 2.0) * t) +
                    0.14 * sin(2.0 * PI * (freqHz * 3.01) * t)
                clampShort(wave * env * volume)
            }
        }

        fun synthRetro(startHz: Double, endHz: Double, durationMs: Int, volume: Double): ShortArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            var phase = 0.0
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val frac = i.toDouble() / count.coerceAtLeast(1)
                val freq = if (frac < 0.42) startHz else endHz
                phase += 2.0 * PI * freq / SAMPLE_RATE
                val env = exp(-10.0 * t)
                val square = tanh(2.6 * sin(phase))
                clampShort(square * env * volume)
            }
        }

        fun synthArpeggio(freqs: List<Double>, noteMs: Int, decay: Double, harmonic: Double): ShortArray {
            val perNote = (SAMPLE_RATE * noteMs) / 1000
            val tail = (SAMPLE_RATE * 160) / 1000
            val total = freqs.size * perNote + tail
            val out = DoubleArray(total)
            freqs.forEachIndexed { idx, f ->
                val start = idx * perNote
                val len = perNote + tail
                for (j in 0 until len) {
                    if (start + j >= total) break
                    val t = j.toDouble() / SAMPLE_RATE
                    val atk = min(1.0, t / 0.002)
                    val env = atk * exp(-decay * t)
                    out[start + j] += (sin(2.0 * PI * f * t) + harmonic * sin(4.0 * PI * f * t)) * env * 0.20
                }
            }
            return ShortArray(total) { i -> clampShort(out[i]) }
        }

        fun synthRetroArpeggio(freqs: List<Double>, noteMs: Int): ShortArray {
            val perNote = (SAMPLE_RATE * noteMs) / 1000
            val tail = (SAMPLE_RATE * 90) / 1000
            val total = freqs.size * perNote + tail
            val out = DoubleArray(total)
            freqs.forEachIndexed { idx, f ->
                val start = idx * perNote
                val len = perNote + 400
                for (j in 0 until len) {
                    if (start + j >= total) break
                    val t = j.toDouble() / SAMPLE_RATE
                    val env = exp(-12.0 * t)
                    out[start + j] += tanh(2.4 * sin(2.0 * PI * f * t)) * env * 0.16
                }
            }
            return ShortArray(total) { i -> clampShort(out[i]) }
        }
    }
}
