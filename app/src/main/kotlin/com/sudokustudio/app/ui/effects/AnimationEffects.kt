package com.sudokustudio.app.ui.effects

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.sudokustudio.core.sudoku.GridSpec
import com.sudokustudio.core.sudoku.HintStep
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var angle: Float,
    var vAngle: Float,
    val width: Float,
    val height: Float,
    val color: Color,
    var phase: Float
)

@Composable
fun VictoryConfettiOverlay(
    triggerKey: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return

    val particles = remember(triggerKey) {
        val colors = listOf(
            accentColor,
            Color(0xFFF59E0B),
            Color(0xFF10B981),
            Color(0xFFEC4899),
            Color(0xFF38BDF8),
            Color(0xFFA855F7)
        )
        val rnd = Random(triggerKey * 9973)
        List(75) {
            val angleSpread = rnd.nextFloat() * PI.toFloat() * 0.7f + PI.toFloat() * 0.15f
            val speed = rnd.nextFloat() * 900f + 500f
            ConfettiParticle(
                x = rnd.nextFloat(), // normalized 0..1 initially
                y = 0.25f + rnd.nextFloat() * 0.15f,
                vx = cos(angleSpread) * speed * (if (rnd.nextBoolean()) 1f else -1f) * 0.65f,
                vy = -sin(angleSpread) * speed - 220f,
                angle = rnd.nextFloat() * 360f,
                vAngle = (rnd.nextFloat() - 0.5f) * 420f,
                width = rnd.nextFloat() * 14f + 10f,
                height = rnd.nextFloat() * 8f + 6f,
                color = colors[it % colors.size],
                phase = rnd.nextFloat() * 6.28f
            )
        }
    }

    var elapsedMs by remember(triggerKey) { mutableLongStateOf(0L) }
    var initialized by remember(triggerKey) { mutableLongStateOf(0L) }

    LaunchedEffect(triggerKey) {
        val start = withFrameNanos { it }
        var last = start
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
            last = now
            elapsedMs = (now - start) / 1_000_000L
            if (elapsedMs > 3200L) break

            if (initialized == 1L) {
                for (p in particles) {
                    p.vy += 1250f * dt
                    p.vx *= (1f - 0.8f * dt)
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.angle += p.vAngle * dt
                    p.phase += 6f * dt
                }
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (elapsedMs > 3200L) return@Canvas
        if (initialized == 0L) {
            for (p in particles) {
                p.x = size.width * (0.2f + p.x * 0.6f)
                p.y = size.height * p.y
            }
            initialized = 1L
        }
        val alpha = (1f - (elapsedMs / 3200f)).coerceIn(0f, 1f)
        for (p in particles) {
            val wobble = sin(p.phase).coerceIn(-1f, 1f)
            withTransform({
                translate(p.x, p.y)
                rotate(p.angle)
                scale(scaleX = 1f, scaleY = (0.35f + 0.65f * kotlin.math.abs(wobble)))
            }) {
                drawRoundRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(-p.width / 2f, -p.height / 2f),
                    size = Size(p.width, p.height),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }
    }
}

@Composable
fun HintLaserOverlay(
    hint: HintStep?,
    spec: GridSpec,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (hint == null) return

    val progress = remember(hint) { Animatable(0f) }
    LaunchedEffect(hint) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }

    val pulseTransition = rememberInfiniteTransition(label = "hintPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val cellW = size.width / spec.size
        val cellH = size.height / spec.size

        fun centerOf(idx: Int): Offset {
            val r = spec.rowOf(idx)
            val c = spec.colOf(idx)
            return Offset((c + 0.5f) * cellW, (r + 0.5f) * cellH)
        }

        // 1. Focus unit bounding glow
        if (hint.focusUnitCells.isNotEmpty()) {
            val minR = hint.focusUnitCells.minOf { spec.rowOf(it) }
            val maxR = hint.focusUnitCells.maxOf { spec.rowOf(it) }
            val minC = hint.focusUnitCells.minOf { spec.colOf(it) }
            val maxC = hint.focusUnitCells.maxOf { spec.colOf(it) }
            drawRoundRect(
                color = accentColor.copy(alpha = 0.14f),
                topLeft = Offset(minC * cellW, minR * cellH),
                size = Size((maxC - minC + 1) * cellW, (maxR - minR + 1) * cellH),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = accentColor.copy(alpha = 0.75f),
                topLeft = Offset(minC * cellW + 2f, minR * cellH + 2f),
                size = Size((maxC - minC + 1) * cellW - 4f, (maxR - minR + 1) * cellH - 4f),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 4.5f)
            )
        }

        // 2. Laser rays from reasonCells to eliminatedFrom (or targetCell)
        val rayTargets = if (hint.eliminatedFrom.isNotEmpty()) hint.eliminatedFrom else listOf(hint.targetCell)
        val p = progress.value
        val rayColor = Color(0xFFF59E0B)
        for (src in hint.reasonCells.take(4)) {
            val sPt = centerOf(src)
            drawCircle(
                color = rayColor.copy(alpha = 0.85f),
                radius = cellW * 0.18f,
                center = sPt,
                style = Stroke(width = 4f)
            )
            for (dst in rayTargets.take(4)) {
                val dPt = centerOf(dst)
                val curEnd = Offset(
                    sPt.x + (dPt.x - sPt.x) * p,
                    sPt.y + (dPt.y - sPt.y) * p
                )
                drawLine(
                    color = rayColor.copy(alpha = 0.65f),
                    start = sPt,
                    end = curEnd,
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )
            }
        }

        // 3. Target cell pulsing beacon
        val tR = spec.rowOf(hint.targetCell)
        val tC = spec.colOf(hint.targetCell)
        drawRoundRect(
            color = Color(0xFF10B981).copy(alpha = 0.25f * pulse),
            topLeft = Offset(tC * cellW + 3f, tR * cellH + 3f),
            size = Size(cellW - 6f, cellH - 6f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = Color(0xFF10B981).copy(alpha = pulse),
            topLeft = Offset(tC * cellW + 3f, tR * cellH + 3f),
            size = Size(cellW - 6f, cellH - 6f),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 5.5f)
        )
    }
}
