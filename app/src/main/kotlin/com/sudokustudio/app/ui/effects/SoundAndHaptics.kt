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
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

enum class SoundStyle(val zhName: String, val enName: String) {
    JUMP_BOUNCE("跳一跳", "Jump Bounce"),
    BUBBLE_POP("消消乐", "Bubble Pop"),
    SWITCH_LATCH("Switch卡扣", "Switch Snap"),
    GO_MONUMENT("围棋竹韵", "Go & Zen"),
    PIANO_RHODES("钢琴弦音", "Rhodes Keys"),
    ARCADE_COIN("街机金币", "Arcade Coin")
}

private class SoundBank(
    val tap: ShortArray,
    val placeSteps: List<ShortArray>,
    val note: ShortArray,
    val error: ShortArray,
    val unitComplete: ShortArray,
    val victory: ShortArray,
    val preview: ShortArray
)

class SoundAndHaptics(private val context: Context) {

    var soundEnabled: Boolean = true
    var hapticsEnabled: Boolean = true
    var soundStyle: SoundStyle = SoundStyle.JUMP_BOUNCE

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeTracks = AtomicInteger(0)

    @Volatile
    private var comboStep: Int = 0

    @Volatile
    private var lastPlaceTimeMs: Long = 0L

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
        if (!soundEnabled) return
        val bank = currentBank()
        val now = System.currentTimeMillis()
        val idx = if (now - lastPlaceTimeMs > 7000L) {
            0
        } else {
            (comboStep + 1) % bank.placeSteps.size
        }
        comboStep = idx
        lastPlaceTimeMs = now
        playBuffer(bank.placeSteps[idx])
    }

    fun onNoteToggle() {
        hapticTick(8, 30)
        if (soundEnabled) playBuffer(currentBank().note)
    }

    fun onError() {
        comboStep = 0
        lastPlaceTimeMs = 0L
        hapticError()
        if (soundEnabled) playBuffer(currentBank().error)
    }

    fun onUnitComplete() {
        hapticTick(28, 120)
        if (soundEnabled) playBuffer(currentBank().unitComplete)
    }

    fun onVictory() {
        comboStep = 0
        hapticTick(45, 180)
        if (soundEnabled) playBuffer(currentBank().victory)
    }

    fun playPreview(style: SoundStyle) {
        hapticTick(14, 55)
        val bank = banks[style] ?: currentBank()
        playBuffer(bank.preview)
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
        if (pcm.isEmpty()) return
        if (activeTracks.get() >= 6) return
        scope.launch {
            activeTracks.incrementAndGet()
            var track: AudioTrack? = null
            try {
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((pcm.size * 1000L) / SAMPLE_RATE + 45L)
            } catch (_: Throwable) {
                // Ignore transient AudioTrack errors on rapid device state changes
            } finally {
                runCatching { track?.release() }
                activeTracks.decrementAndGet()
            }
        }
    }

    private companion object {
        const val SAMPLE_RATE = 44100

        // Warm 8-note C-major pentatonic scale (C5 -> E6) for combo progressions
        val PENTATONIC_C5 = listOf(523.25, 587.33, 659.25, 783.99, 880.00, 1046.50, 1174.66, 1318.51)

        // D-major pentatonic scale (D5 -> F#6) for Go & Zen
        val PENTATONIC_D5 = listOf(587.33, 659.25, 739.99, 880.00, 987.77, 1174.66, 1318.51, 1479.98)

        fun clampShort(sample: Double): Short =
            (sample.coerceIn(-0.98, 0.98) * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()

        /** Apply smooth raised-cosine attack and release tail fade-out so buffers never click. */
        fun finalizePcm(raw: DoubleArray, attackMs: Double = 3.0, releaseTailMs: Double = 10.0): ShortArray {
            val total = raw.size
            val atkSamples = ((SAMPLE_RATE * attackMs) / 1000.0).toInt().coerceAtLeast(1)
            val relSamples = ((SAMPLE_RATE * releaseTailMs) / 1000.0).toInt().coerceAtLeast(1)
            return ShortArray(total) { i ->
                var gain = 1.0
                if (i < atkSamples) {
                    gain *= 0.5 * (1.0 - cos(PI * i / atkSamples))
                }
                val fromEnd = total - 1 - i
                if (fromEnd < relSamples) {
                    gain *= 0.5 * (1.0 - cos(PI * fromEnd / relSamples))
                }
                clampShort(tanh(raw[i] * gain * 1.1) * 0.92)
            }
        }

        fun concatWithGap(first: ShortArray, gapMs: Int, second: ShortArray): ShortArray {
            val gap = (SAMPLE_RATE * gapMs) / 1000
            return ShortArray(first.size + gap + second.size) { idx ->
                when {
                    idx < first.size -> first[idx]
                    idx >= first.size + gap -> second[idx - first.size - gap]
                    else -> 0
                }
            }
        }

        fun mixArpeggio(
            freqs: List<Double>,
            stepMs: Int,
            synthNote: (Double) -> DoubleArray,
            gain: Double = 0.72
        ): ShortArray {
            if (freqs.isEmpty()) return ShortArray(0)
            val stepSamples = (SAMPLE_RATE * stepMs) / 1000
            val sampleNotes = freqs.map(synthNote)
            val maxNoteLen = sampleNotes.maxOf { it.size }
            val total = (freqs.size - 1) * stepSamples + maxNoteLen
            val out = DoubleArray(total)
            sampleNotes.forEachIndexed { idx, buf ->
                val start = idx * stepSamples
                for (j in buf.indices) {
                    if (start + j < total) out[start + j] += buf[j] * gain
                }
            }
            return finalizePcm(out, attackMs = 2.5, releaseTailMs = 14.0)
        }

        fun buildBank(style: SoundStyle): SoundBank = when (style) {
            SoundStyle.JUMP_BOUNCE -> {
                val placeSteps = PENTATONIC_C5.map { f ->
                    finalizePcm(rawJumpBounce(f, durationMs = 128, volume = 0.42), attackMs = 2.0, releaseTailMs = 14.0)
                }
                SoundBank(
                    tap = finalizePcm(rawChirp(320.0, 470.0, durationMs = 34, harmonic2 = 0.16, decay = 28.0, volume = 0.25)),
                    placeSteps = placeSteps,
                    note = finalizePcm(rawJumpBounce(1046.50, durationMs = 52, volume = 0.22), attackMs = 1.5, releaseTailMs = 10.0),
                    error = finalizePcm(rawChirp(310.0, 140.0, durationMs = 155, harmonic2 = 0.18, decay = 9.5, volume = 0.34), attackMs = 4.0, releaseTailMs = 18.0),
                    unitComplete = mixArpeggio(listOf(783.99, 987.77, 1174.66, 1567.98), stepMs = 54, synthNote = { f ->
                        rawJumpBounce(f, durationMs = 145, volume = 0.34)
                    }),
                    victory = mixArpeggio(listOf(523.25, 659.25, 783.99, 1046.50, 1318.51, 1567.98), stepMs = 68, synthNote = { f ->
                        rawJumpBounce(f, durationMs = 210, volume = 0.34)
                    }),
                    preview = mixArpeggio(listOf(659.25, 783.99), stepMs = 78, synthNote = { f ->
                        rawJumpBounce(f, durationMs = 125, volume = 0.40)
                    }, gain = 0.90)
                )
            }

            SoundStyle.BUBBLE_POP -> {
                val placeSteps = PENTATONIC_C5.map { f ->
                    finalizePcm(rawBubblePop(f * 0.56, f * 1.42, durationMs = 68, volume = 0.38), attackMs = 2.0, releaseTailMs = 10.0)
                }
                SoundBank(
                    tap = finalizePcm(rawBubblePop(380.0, 620.0, durationMs = 34, volume = 0.24)),
                    placeSteps = placeSteps,
                    note = finalizePcm(rawBubblePop(740.0, 1180.0, durationMs = 32, volume = 0.20)),
                    error = finalizePcm(rawBubblePop(360.0, 155.0, durationMs = 120, volume = 0.32), attackMs = 4.0, releaseTailMs = 15.0),
                    unitComplete = mixArpeggio(listOf(587.33, 739.99, 880.00, 1174.66), stepMs = 52, synthNote = { f ->
                        rawBubblePop(f * 0.58, f * 1.38, durationMs = 95, volume = 0.32)
                    }),
                    victory = mixArpeggio(listOf(523.25, 659.25, 783.99, 1046.50, 1318.51), stepMs = 64, synthNote = { f ->
                        rawBubblePop(f * 0.60, f * 1.36, durationMs = 115, volume = 0.33)
                    }),
                    preview = mixArpeggio(listOf(659.25, 880.00), stepMs = 72, synthNote = { f ->
                        rawBubblePop(f * 0.55, f * 1.44, durationMs = 74, volume = 0.38)
                    }, gain = 0.90)
                )
            }

            SoundStyle.SWITCH_LATCH -> {
                val tapPcm = finalizePcm(rawSwitchLatch(lowHz = 210.0, highHz = 1450.0, secondMs = 0, durationMs = 26, volume = 0.32), attackMs = 1.0, releaseTailMs = 6.0)
                val placePcm = finalizePcm(rawSwitchLatch(lowHz = 195.0, highHz = 1860.0, secondMs = 20, durationMs = 58, volume = 0.42), attackMs = 1.0, releaseTailMs = 8.0)
                val notePcm = finalizePcm(rawSwitchLatch(lowHz = 280.0, highHz = 2050.0, secondMs = 0, durationMs = 20, volume = 0.24), attackMs = 1.0, releaseTailMs = 5.0)
                val thud1 = finalizePcm(rawSwitchLatch(lowHz = 165.0, highHz = 620.0, secondMs = 0, durationMs = 40, volume = 0.32), attackMs = 1.5, releaseTailMs = 8.0)
                val thud2 = finalizePcm(rawSwitchLatch(lowHz = 120.0, highHz = 460.0, secondMs = 0, durationMs = 48, volume = 0.32), attackMs = 1.5, releaseTailMs = 10.0)
                SoundBank(
                    tap = tapPcm,
                    placeSteps = listOf(placePcm),
                    note = notePcm,
                    error = concatWithGap(thud1, gapMs = 24, second = thud2),
                    unitComplete = mixArpeggio(listOf(880.00, 1108.73, 1318.51, 1760.00), stepMs = 48, synthNote = { f ->
                        rawRhodes(f, durationMs = 135, volume = 0.30)
                    }),
                    victory = mixArpeggio(listOf(880.00, 1108.73, 1318.51, 1760.00, 2217.46), stepMs = 62, synthNote = { f ->
                        rawRhodes(f, durationMs = 190, volume = 0.30)
                    }),
                    preview = concatWithGap(placePcm, gapMs = 40, second = finalizePcm(rawRhodes(1760.0, durationMs = 95, volume = 0.28), attackMs = 2.0, releaseTailMs = 12.0))
                )
            }

            SoundStyle.GO_MONUMENT -> {
                val placeSteps = PENTATONIC_D5.map { f ->
                    finalizePcm(rawGoStone(f, durationMs = 140, volume = 0.40), attackMs = 1.5, releaseTailMs = 16.0)
                }
                SoundBank(
                    tap = finalizePcm(rawGoStone(392.0, durationMs = 42, volume = 0.24), attackMs = 1.5, releaseTailMs = 8.0),
                    placeSteps = placeSteps,
                    note = finalizePcm(rawGoStone(1174.66, durationMs = 46, volume = 0.20), attackMs = 1.5, releaseTailMs = 8.0),
                    error = finalizePcm(rawGoStone(155.56, durationMs = 150, volume = 0.34), attackMs = 3.0, releaseTailMs = 18.0),
                    unitComplete = mixArpeggio(listOf(587.33, 880.00, 1318.51, 1479.98), stepMs = 70, synthNote = { f ->
                        rawRhodes(f, durationMs = 230, volume = 0.26)
                    }),
                    victory = mixArpeggio(listOf(587.33, 739.99, 880.00, 1174.66, 1318.51, 1760.00), stepMs = 82, synthNote = { f ->
                        rawRhodes(f, durationMs = 280, volume = 0.28)
                    }),
                    preview = mixArpeggio(listOf(587.33, 880.00), stepMs = 85, synthNote = { f ->
                        rawGoStone(f, durationMs = 155, volume = 0.36)
                    }, gain = 0.90)
                )
            }

            SoundStyle.PIANO_RHODES -> {
                val placeSteps = PENTATONIC_C5.map { f ->
                    finalizePcm(rawRhodes(f, durationMs = 165, volume = 0.36), attackMs = 2.5, releaseTailMs = 18.0)
                }
                SoundBank(
                    tap = finalizePcm(rawRhodes(523.25, durationMs = 52, volume = 0.22), attackMs = 2.0, releaseTailMs = 10.0),
                    placeSteps = placeSteps,
                    note = finalizePcm(rawRhodes(1046.50, durationMs = 56, volume = 0.19), attackMs = 2.0, releaseTailMs = 10.0),
                    error = finalizePcm(rawMinorDamper(220.0, 233.08, durationMs = 145, volume = 0.28), attackMs = 4.0, releaseTailMs = 18.0),
                    unitComplete = mixArpeggio(listOf(523.25, 659.25, 783.99, 987.77), stepMs = 64, synthNote = { f ->
                        rawRhodes(f, durationMs = 230, volume = 0.28)
                    }),
                    victory = mixArpeggio(listOf(523.25, 659.25, 783.99, 987.77, 1174.66, 1567.98), stepMs = 74, synthNote = { f ->
                        rawRhodes(f, durationMs = 270, volume = 0.28)
                    }),
                    preview = mixArpeggio(listOf(523.25, 659.25, 783.99), stepMs = 62, synthNote = { f ->
                        rawRhodes(f, durationMs = 175, volume = 0.32)
                    }, gain = 0.85)
                )
            }

            SoundStyle.ARCADE_COIN -> {
                val coinRoots = listOf(987.77, 1046.50, 1108.73, 1174.66)
                val placeSteps = coinRoots.map { root ->
                    finalizePcm(rawArcadeCoin(root, root * 1.3348, volume = 0.28), attackMs = 2.5, releaseTailMs = 14.0)
                }
                SoundBank(
                    tap = finalizePcm(rawArcadeTone(659.25, durationMs = 28, volume = 0.20), attackMs = 2.0, releaseTailMs = 6.0),
                    placeSteps = placeSteps,
                    note = finalizePcm(rawChirp(784.0, 1046.5, durationMs = 30, harmonic2 = 0.22, decay = 22.0, volume = 0.19)),
                    error = mixArpeggio(listOf(329.63, 246.94, 185.00), stepMs = 45, synthNote = { f ->
                        rawArcadeTone(f, durationMs = 58, volume = 0.22)
                    }, gain = 0.90),
                    unitComplete = mixArpeggio(listOf(659.25, 783.99, 1046.50, 1318.51), stepMs = 54, synthNote = { f ->
                        rawArcadeTone(f, durationMs = 95, volume = 0.24)
                    }),
                    victory = mixArpeggio(listOf(659.25, 783.99, 1318.51, 1046.50, 1174.66, 1567.98), stepMs = 64, synthNote = { f ->
                        rawArcadeTone(f, durationMs = 125, volume = 0.24)
                    }),
                    preview = finalizePcm(rawArcadeCoin(987.77, 1318.51, volume = 0.28), attackMs = 2.5, releaseTailMs = 14.0)
                )
            }
        }

        fun rawChirp(
            startHz: Double,
            endHz: Double,
            durationMs: Int,
            harmonic2: Double,
            decay: Double,
            volume: Double
        ): DoubleArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            var phase = 0.0
            return DoubleArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val frac = i.toDouble() / count.coerceAtLeast(1)
                val f = startHz + (endHz - startHz) * frac
                phase += 2.0 * PI * f / SAMPLE_RATE
                val env = exp(-decay * t)
                (sin(phase) + harmonic2 * sin(2.0 * phase)) * env * volume
            }
        }

        /** Jump-Jump style rubber-spring + warm wooden marimba plock. */
        fun rawJumpBounce(freqHz: Double, durationMs: Int, volume: Double): DoubleArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            var phase = 0.0
            var thudPhase = 0.0
            return DoubleArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                // Upward spring pitch settle over first 20ms
                val pitchSpring = 1.0 - 0.08 * exp(-160.0 * t)
                phase += 2.0 * PI * (freqHz * pitchSpring) / SAMPLE_RATE
                thudPhase += 2.0 * PI * (155.0 * (1.0 + 0.45 * exp(-120.0 * t))) / SAMPLE_RATE

                val marimbaEnv = exp(-15.5 * t)
                val thudEnv = exp(-48.0 * t)
                val marimba = (sin(phase) + 0.26 * sin(2.0 * phase) + 0.09 * sin(3.0 * phase)) * marimbaEnv
                val boxThud = sin(thudPhase) * thudEnv * 0.42
                (marimba * 0.85 + boxThud) * volume
            }
        }

        /** Smooth exponential bubble chirp like Two Dots / Match-3 pop. */
        fun rawBubblePop(startHz: Double, endHz: Double, durationMs: Int, volume: Double): DoubleArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            var phase = 0.0
            val ratio = (endHz / startHz.coerceAtLeast(1.0)).coerceAtLeast(0.1)
            return DoubleArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val frac = (i.toDouble() / count.coerceAtLeast(1))
                val instFreq = startHz * ratio.pow(frac)
                phase += 2.0 * PI * instFreq / SAMPLE_RATE
                val env = sin(PI * frac).pow(0.65) * exp(-6.0 * t)
                (sin(phase) + 0.14 * sin(2.0 * phase)) * env * volume
            }
        }

        /** Clean dual-stage polymer latch click without static hiss. */
        fun rawSwitchLatch(lowHz: Double, highHz: Double, secondMs: Int, durationMs: Int, volume: Double): DoubleArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            val stage2Sample = (SAMPLE_RATE * secondMs) / 1000
            var p1 = 0.0
            var p2 = 0.0
            return DoubleArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                p1 += 2.0 * PI * (lowHz * (1.0 + 0.65 * exp(-180.0 * t))) / SAMPLE_RATE
                val s1 = sin(p1) * exp(-78.0 * t) * 0.65

                var s2 = 0.0
                if (i >= stage2Sample) {
                    val t2 = (i - stage2Sample).toDouble() / SAMPLE_RATE
                    p2 += 2.0 * PI * (highHz * (1.0 + 0.12 * exp(-150.0 * t2))) / SAMPLE_RATE
                    s2 = (sin(p2) * 0.58 + sin(1.6 * p2) * 0.26) * exp(-110.0 * t2)
                }
                (s1 + s2) * volume
            }
        }

        /** Warm Go wooden board + stone tap + subtle zen shimmer. */
        fun rawGoStone(freqHz: Double, durationMs: Int, volume: Double): DoubleArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            var stoneP = 0.0
            var woodP = 0.0
            var bellP = 0.0
            return DoubleArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                woodP += 2.0 * PI * (145.0 * (1.0 + 0.35 * exp(-110.0 * t))) / SAMPLE_RATE
                stoneP += 2.0 * PI * 1820.0 / SAMPLE_RATE
                bellP += 2.0 * PI * freqHz / SAMPLE_RATE

                val wood = sin(woodP) * exp(-42.0 * t) * 0.52
                val click = sin(stoneP) * exp(-210.0 * t) * 0.32
                val shimmer = (sin(bellP) + 0.22 * sin(2.0 * bellP)) * exp(-13.0 * t) * 0.52
                (wood + click + shimmer) * volume
            }
        }

        /** Warm Rhodes bell-piano tine + singing harmonics. */
        fun rawRhodes(freqHz: Double, durationMs: Int, volume: Double): DoubleArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            return DoubleArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val fund = sin(2.0 * PI * freqHz * t) * exp(-9.5 * t)
                val h2 = 0.34 * sin(2.0 * PI * (freqHz * 2.0) * t) * exp(-15.0 * t)
                val h3 = 0.12 * sin(2.0 * PI * (freqHz * 3.0) * t) * exp(-24.0 * t)
                val tine = 0.16 * sin(2.0 * PI * (freqHz * 5.0) * t) * exp(-85.0 * t)
                (fund + h2 + h3 + tine) * volume
            }
        }

        /** Warm soft minor-2nd damper on mistake. */
        fun rawMinorDamper(f1: Double, f2: Double, durationMs: Int, volume: Double): DoubleArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            return DoubleArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-14.0 * t)
                (sin(2.0 * PI * f1 * t) * 0.55 + sin(2.0 * PI * f2 * t) * 0.45) * env * volume
            }
        }

        /** Softened NES triangle + 2nd/3rd warm pulse for sweet non-harsh retro coin. */
        fun rawArcadeTone(freqHz: Double, durationMs: Int, volume: Double): DoubleArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            return DoubleArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-11.0 * t)
                val wave = sin(2.0 * PI * freqHz * t) +
                    0.35 * sin(2.0 * PI * (freqHz * 2.0) * t) +
                    0.15 * sin(2.0 * PI * (freqHz * 3.0) * t)
                (wave * 0.65) * env * volume
            }
        }

        /** Iconic B5 -> E6 clean coin shimmer. */
        fun rawArcadeCoin(f1: Double, f2: Double, volume: Double): DoubleArray {
            val firstSamples = (SAMPLE_RATE * 46) / 1000
            val total = (SAMPLE_RATE * 155) / 1000
            var phase = 0.0
            return DoubleArray(total) { i ->
                val f = if (i < firstSamples) f1 else f2
                phase += 2.0 * PI * f / SAMPLE_RATE
                val env = if (i < firstSamples) 1.0 else exp(-15.0 * ((i - firstSamples).toDouble() / SAMPLE_RATE))
                val wave = sin(phase) + 0.32 * sin(2.0 * phase) + 0.14 * sin(3.0 * phase)
                wave * 0.68 * env * volume
            }
        }
    }
}
