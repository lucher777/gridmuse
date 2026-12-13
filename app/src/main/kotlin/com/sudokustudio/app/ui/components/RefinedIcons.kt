package com.sudokustudio.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sudokustudio.app.ui.theme.LocalSudokuPalette

@Composable
fun TopBarActionPill(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    highlightColor: Color = Color(0xFFF59E0B),
    pillSize: Dp = 38.dp,
    content: @Composable (tint: Color) -> Unit
) {
    val palette = LocalSudokuPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pillScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (highlighted) highlightColor.copy(alpha = 0.16f) else palette.surface,
        animationSpec = tween(180),
        label = "pillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) highlightColor.copy(alpha = 0.55f) else palette.boardBorder.copy(alpha = 0.52f),
        animationSpec = tween(180),
        label = "pillBorder"
    )
    val tintColor by animateColorAsState(
        targetValue = if (highlighted) highlightColor else palette.givenText,
        animationSpec = tween(180),
        label = "pillTint"
    )

    Surface(
        modifier = modifier
            .size(pillSize)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(13.dp))
            .border(1.dp, borderColor, RoundedCornerShape(13.dp))
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        shape = RoundedCornerShape(13.dp),
        color = bgColor,
        shadowElevation = if (highlighted) 0.dp else 1.5.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            content(tintColor)
        }
    }
}

@Composable
fun ChevronBackGlyph(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
    strokeWidth: Dp = 2.2.dp
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = strokeWidth.toPx()
        val p = Path().apply {
            moveTo(w * 0.62f, h * 0.20f)
            lineTo(w * 0.28f, h * 0.50f)
            lineTo(w * 0.62f, h * 0.80f)
        }
        drawPath(
            path = p,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun PausePlayGlyph(
    isPaused: Boolean,
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (isPaused) {
            // Smooth rounded-vertex Play triangle
            val p = Path().apply {
                moveTo(w * 0.28f, h * 0.19f)
                lineTo(w * 0.80f, h * 0.50f)
                lineTo(w * 0.28f, h * 0.81f)
                close()
            }
            val r = w * 0.11f
            drawPath(
                path = p,
                color = tint,
                style = Stroke(
                    width = w * 0.12f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.cornerPathEffect(r)
                )
            )
            drawPath(path = p, color = tint)
        } else {
            // Crisp rounded dual-pill Pause bars
            val barW = w * 0.20f
            val barH = h * 0.62f
            val y = (h - barH) / 2f
            val gap = w * 0.22f
            val leftX = (w - barW * 2f - gap) / 2f
            val rightX = leftX + barW + gap
            val cr = CornerRadius(barW / 2f, barW / 2f)
            drawRoundRect(
                color = tint,
                topLeft = Offset(leftX, y),
                size = Size(barW, barH),
                cornerRadius = cr
            )
            drawRoundRect(
                color = tint,
                topLeft = Offset(rightX, y),
                size = Size(barW, barH),
                cornerRadius = cr
            )
        }
    }
}

@Composable
fun SettingsSlidersGlyph(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = 1.9.dp.toPx()
        val r = 2.5.dp.toPx()

        val y1 = h * 0.34f
        val knob1X = w * 0.66f
        val y2 = h * 0.68f
        val knob2X = w * 0.34f

        // Top slider track + ring knob
        drawLine(tint, Offset(w * 0.14f, y1), Offset(knob1X - r - 1.dp.toPx(), y1), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(knob1X + r + 1.dp.toPx(), y1), Offset(w * 0.86f, y1), strokeWidth = sw, cap = StrokeCap.Round)
        drawCircle(tint, radius = r, center = Offset(knob1X, y1), style = Stroke(width = sw))

        // Bottom slider track + ring knob
        drawLine(tint, Offset(w * 0.14f, y2), Offset(knob2X - r - 1.dp.toPx(), y2), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(knob2X + r + 1.dp.toPx(), y2), Offset(w * 0.86f, y2), strokeWidth = sw, cap = StrokeCap.Round)
        drawCircle(tint, radius = r, center = Offset(knob2X, y2), style = Stroke(width = sw))
    }
}
