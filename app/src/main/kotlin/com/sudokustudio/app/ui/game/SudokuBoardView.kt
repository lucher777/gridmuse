package com.sudokustudio.app.ui.game

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudokustudio.app.ui.components.PausePlayGlyph
import com.sudokustudio.app.ui.effects.HintLaserOverlay
import com.sudokustudio.app.ui.theme.LocalStrings
import com.sudokustudio.app.ui.theme.LocalSudokuPalette
import com.sudokustudio.core.sudoku.GridSpec
import com.sudokustudio.core.sudoku.SudokuBoardOps
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SudokuBoardView(
    state: GameUiState,
    onCellClick: (Int) -> Unit,
    onDrawStrokeEnd: (DrawStroke) -> Unit,
    onResumeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSudokuPalette.current
    val spec = state.spec
    val sel = state.selectedCell
    val activeDigit = when {
        state.settings.fastInputMode && state.lockedDigit != null -> state.lockedDigit
        sel != null && state.values[sel] != 0 -> state.values[sel]
        else -> state.lockedDigit
    }
    val selectedPeers = remember(sel, spec) {
        if (sel != null) spec.peers[sel].toHashSet() else emptySet()
    }

    val boardBlurModifier = if (state.isPaused && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(16.dp)
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val boardSide = if (maxHeight.value.isFinite()) minOf(maxWidth, maxHeight) else maxWidth
        val boardScale = (boardSide.value / 360f).coerceIn(0.85f, 1.55f)

        Box(
            modifier = Modifier
                .size(boardSide)
                .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = palette.accent.copy(alpha = 0.16f))
                .clip(RoundedCornerShape(20.dp))
                .background(palette.boardCard)
                .border(1.8.dp, palette.boxBorder.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
        ) {
        Box(modifier = Modifier.fillMaxSize().then(boardBlurModifier)) {
            // Grid Cells
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until spec.size) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        for (c in 0 until spec.size) {
                            val idx = r * spec.size + c
                            val given = state.givens[idx]
                            val value = state.values[idx]
                            val noteMask = state.notes[idx]
                            val isWrong = given == 0 && SudokuBoardOps.isCellWrong(state.values, state.solution, idx)
                            val isSelected = sel == idx
                            val isPeer = state.settings.highlightPeers && idx in selectedPeers
                            val isSameDigit = state.settings.highlightSameDigits &&
                                activeDigit != null && activeDigit != 0 && value == activeDigit
                            val isSameNote = state.settings.highlightSameNotes &&
                                value == 0 && activeDigit != null && activeDigit != 0 &&
                                (noteMask and (1 shl activeDigit)) != 0

                            SudokuCellView(
                                idx = idx,
                                spec = spec,
                                given = given,
                                value = value,
                                noteMask = noteMask,
                                activeDigit = activeDigit,
                                isSelected = isSelected,
                                isPeer = isPeer,
                                isSameDigit = isSameDigit,
                                isSameNote = isSameNote,
                                isWrong = isWrong,
                                waveOrder = state.waveCellOrder[idx],
                                waveTrigger = state.waveTrigger,
                                popTrigger = if (state.placedPopCell == idx) state.placedPopTrigger else 0,
                                shakeTrigger = if (state.errorShakeCell == idx) state.errorShakeTrigger else 0,
                                isVictory = state.isVictory,
                                boardScale = boardScale,
                                onClick = { onCellClick(idx) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }

            // Crisp Grid & Box Lines Overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / spec.size
                val cellH = size.height / spec.size
                for (i in 1 until spec.size) {
                    val isBoxRow = i % spec.boxRows == 0
                    val isBoxCol = i % spec.boxCols == 0

                    // Horizontal line
                    drawLine(
                        color = if (isBoxRow) palette.boxBorder.copy(alpha = 0.85f) else palette.cellBorder,
                        start = Offset(0f, i * cellH),
                        end = Offset(size.width, i * cellH),
                        strokeWidth = if (isBoxRow) 2.2.dp.toPx() else 0.8.dp.toPx()
                    )
                    // Vertical line
                    drawLine(
                        color = if (isBoxCol) palette.boxBorder.copy(alpha = 0.85f) else palette.cellBorder,
                        start = Offset(i * cellW, 0f),
                        end = Offset(i * cellW, size.height),
                        strokeWidth = if (isBoxCol) 2.2.dp.toPx() else 0.8.dp.toPx()
                    )
                }
            }

            // Smart Laser Hint Overlay
            HintLaserOverlay(
                hint = state.activeHint,
                spec = spec,
                accentColor = palette.accent
            )

            // Freehand Chain / Drawing Layer
            DrawStrokesOverlay(
                strokes = state.drawStrokes,
                drawEnabled = state.drawMode,
                strokeColor = palette.drawStroke,
                onStrokeEnd = onDrawStrokeEnd
            )
        }

        // Pause Curtain
        AnimatedVisibility(
            visible = state.isPaused,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.94f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background.copy(alpha = 0.88f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onResumeClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.accent,
                    shadowElevation = 12.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.onAccent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            PausePlayGlyph(
                                isPaused = true,
                                tint = palette.onAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = LocalStrings.current.pausedOverlay,
                            color = palette.onAccent,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SudokuCellView(
    idx: Int,
    spec: GridSpec,
    given: Int,
    value: Int,
    noteMask: Int,
    activeDigit: Int?,
    isSelected: Boolean,
    isPeer: Boolean,
    isSameDigit: Boolean,
    isSameNote: Boolean,
    isWrong: Boolean,
    waveOrder: Int?,
    waveTrigger: Int,
    popTrigger: Int,
    shakeTrigger: Int,
    isVictory: Boolean,
    boardScale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSudokuPalette.current

    val isAltBox = ((spec.rowOf(idx) / spec.boxRows) + (spec.colOf(idx) / spec.boxCols)) % 2 == 1
    val defaultBoxBg = if (isAltBox) palette.surfaceElevated.copy(alpha = 0.42f) else Color.Transparent

    val targetBg = when {
        isSelected -> palette.cellSelected
        isWrong -> palette.cellErrorBg
        isSameDigit -> palette.cellSameDigit
        isSameNote -> palette.cellSameNote
        isPeer -> palette.cellPeer
        else -> defaultBoxBg
    }
    val bg by animateColorAsState(targetValue = targetBg, animationSpec = tween(150), label = "cellBg")

    val scaleAnim = remember { Animatable(1f) }
    val shakeAnim = remember { Animatable(0f) }
    val waveAlpha = remember { Animatable(0f) }

    LaunchedEffect(popTrigger) {
        if (popTrigger > 0) {
            scaleAnim.snapTo(0.62f)
            scaleAnim.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    LaunchedEffect(waveTrigger) {
        if (waveTrigger > 0 && waveOrder != null) {
            delay(waveOrder * 28L)
            waveAlpha.snapTo(0.55f)
            scaleAnim.animateTo(1.14f, tween(130))
            scaleAnim.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            waveAlpha.animateTo(0f, tween(280))
        }
    }

    LaunchedEffect(isVictory) {
        if (isVictory) {
            val diag = spec.rowOf(idx) + spec.colOf(idx)
            delay(diag * 34L)
            waveAlpha.snapTo(0.65f)
            scaleAnim.animateTo(1.18f, tween(140))
            scaleAnim.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy))
            waveAlpha.animateTo(0f, tween(380))
        }
    }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            shakeAnim.snapTo(0f)
            shakeAnim.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
            shakeAnim.snapTo(0f)
        }
    }

    val digitSize = when (spec) {
        GridSpec.GRID_4 -> (30f * boardScale).sp
        GridSpec.GRID_6 -> (25f * boardScale).sp
        GridSpec.GRID_9 -> (21f * boardScale).sp
    }

    Box(
        modifier = modifier
            .background(bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
                val s = shakeAnim.value
                if (s > 0f) {
                    translationX = sin(s * 5f * PI.toFloat()) * (1f - s) * 18f
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (waveAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.cellWaveGlow.copy(alpha = waveAlpha.value))
            )
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(2.dp, palette.accent)
            )
        }

        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (fadeIn(tween(130)) + scaleIn(initialScale = 0.72f, animationSpec = tween(150))) togetherWith
                    (fadeOut(tween(100)) + scaleOut(targetScale = 0.72f, animationSpec = tween(100)))
            },
            label = "cellDigit"
        ) { digit ->
            if (digit != 0) {
                val textColor = when {
                    isWrong -> palette.errorText
                    given != 0 -> palette.givenText
                    else -> palette.inputText
                }
                Text(
                    text = digit.toString(),
                    color = textColor,
                    fontSize = digitSize,
                    fontWeight = if (given != 0) FontWeight.Bold else FontWeight.SemiBold
                )
            } else if (noteMask != 0) {
                CandidateNotesGrid(
                    spec = spec,
                    noteMask = noteMask,
                    activeDigit = activeDigit,
                    cellPadding = 2.dp,
                    boardScale = boardScale
                )
            }
        }
    }
}

@Composable
private fun CandidateNotesGrid(
    spec: GridSpec,
    noteMask: Int,
    activeDigit: Int?,
    cellPadding: Dp,
    boardScale: Float
) {
    val palette = LocalSudokuPalette.current
    val rows = spec.boxRows
    val cols = spec.boxCols
    val noteFont = when (spec) {
        GridSpec.GRID_4 -> (11.5f * boardScale).sp
        GridSpec.GRID_6 -> (9.5f * boardScale).sp
        GridSpec.GRID_9 -> (8.8f * boardScale).sp
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(cellPadding),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        for (r in 0 until rows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (c in 0 until cols) {
                    val d = r * cols + c + 1
                    val present = d <= spec.size && (noteMask and (1 shl d)) != 0
                    val highlighted = present && activeDigit == d
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (present) {
                            Text(
                                text = d.toString(),
                                fontSize = noteFont,
                                lineHeight = noteFont,
                                fontWeight = if (highlighted) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (highlighted) palette.noteHighlightText else palette.noteText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawStrokesOverlay(
    strokes: List<DrawStroke>,
    drawEnabled: Boolean,
    strokeColor: Color,
    onStrokeEnd: (DrawStroke) -> Unit
) {
    val activePoints = remember { mutableStateListOf<Offset>() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (drawEnabled) {
                    Modifier.pointerInput(drawEnabled) {
                        detectDragGestures(
                            onDragStart = { pos ->
                                activePoints.clear()
                                activePoints.add(
                                    Offset(
                                        (pos.x / size.width).coerceIn(0f, 1f),
                                        (pos.y / size.height).coerceIn(0f, 1f)
                                    )
                                )
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                activePoints.add(
                                    Offset(
                                        (change.position.x / size.width).coerceIn(0f, 1f),
                                        (change.position.y / size.height).coerceIn(0f, 1f)
                                    )
                                )
                            },
                            onDragEnd = {
                                if (activePoints.size >= 2) {
                                    onStrokeEnd(DrawStroke(activePoints.toList()))
                                }
                                activePoints.clear()
                            },
                            onDragCancel = { activePoints.clear() }
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            fun drawList(pts: List<Offset>) {
                if (pts.size < 2) return
                val path = Path().apply {
                    moveTo(pts[0].x * size.width, pts[0].y * size.height)
                    for (i in 1 until pts.size) {
                        lineTo(pts[i].x * size.width, pts[i].y * size.height)
                    }
                }
                drawPath(
                    path = path,
                    color = strokeColor.copy(alpha = 0.8f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            for (s in strokes) drawList(s.points)
            if (activePoints.isNotEmpty()) drawList(activePoints)
        }
    }
}
