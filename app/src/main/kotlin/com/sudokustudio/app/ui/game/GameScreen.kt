package com.sudokustudio.app.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudokustudio.app.ui.components.ChevronBackGlyph
import com.sudokustudio.app.ui.components.PausePlayGlyph
import com.sudokustudio.app.ui.components.SettingsSlidersGlyph
import com.sudokustudio.app.ui.components.SoundStyleSelectorRow
import com.sudokustudio.app.ui.components.TopBarActionPill
import com.sudokustudio.app.ui.effects.VictoryConfettiOverlay
import kotlin.math.roundToInt
import com.sudokustudio.app.ui.screens.LiquidCapsuleTabBar
import com.sudokustudio.app.ui.theme.AppLanguage
import com.sudokustudio.app.ui.theme.LocalAdaptiveSpec
import com.sudokustudio.app.ui.theme.LocalStrings
import com.sudokustudio.app.ui.theme.LocalSudokuPalette
import com.sudokustudio.app.ui.theme.SudokuThemeId
import com.sudokustudio.app.ui.theme.localizedExplanation
import com.sudokustudio.app.ui.theme.localizedName
import com.sudokustudio.app.ui.theme.localizedTitle
import com.sudokustudio.core.sudoku.ChallengeMode
import com.sudokustudio.core.sudoku.GridSpec
import com.sudokustudio.core.sudoku.SudokuBoardOps

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    state: GameUiState,
    viewModel: GameViewModel,
    onBack: () -> Unit
) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val adaptive = LocalAdaptiveSpec.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    var showSettingsSheet by remember { mutableStateOf(false) }

    val exitGame: () -> Unit = {
        viewModel.stopTimerOnExit()
        onBack()
    }

    BackHandler {
        if (showSettingsSheet) {
            showSettingsSheet = false
        } else {
            exitGame()
        }
    }

    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    val animatedDragPx by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = if (dragOffsetPx == 0f) {
            spring(dampingRatio = 0.85f, stiffness = 420f)
        } else {
            spring(stiffness = Spring.StiffnessHigh)
        },
        label = "swipeBackOffset"
    )
    val edgeZonePx = with(density) { 52.dp.toPx() }
    val swipeThresholdPx = with(density) { 84.dp.toPx() }
    val maxSwipeDragPx = with(density) { 180.dp.toPx() }

    val completedDigits = remember(state.values, state.solution, state.spec) {
        SudokuBoardOps.completedDigits(state.values, state.solution, state.spec)
    }
    val remainingCounts = remember(state.values, state.spec) {
        SudokuBoardOps.digitRemainingCounts(state.values, state.spec)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(state.drawMode, showSettingsSheet, state.isVictory, state.isGameOver) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val fromLeftEdge = down.position.x <= edgeZonePx
                    if (showSettingsSheet || state.isVictory || state.isGameOver) return@awaitEachGesture
                    if (state.drawMode && !fromLeftEdge) return@awaitEachGesture

                    var triggeredHaptic = false
                    var currentDrag = 0f
                    var didSwipe = false
                    val touchSlopChange = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                        if (over > 0f) {
                            change.consume()
                            didSwipe = true
                            currentDrag = over.coerceIn(0f, maxSwipeDragPx)
                            dragOffsetPx = currentDrag
                        }
                    }
                    if (touchSlopChange != null && didSwipe) {
                        val completed = horizontalDrag(touchSlopChange.id) { dragEvent ->
                            val dx = dragEvent.positionChange().x
                            currentDrag = (currentDrag + dx).coerceIn(0f, maxSwipeDragPx)
                            dragOffsetPx = currentDrag
                            if (!triggeredHaptic && currentDrag >= swipeThresholdPx) {
                                triggeredHaptic = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            dragEvent.consume()
                        }
                        if (completed && currentDrag >= swipeThresholdPx) {
                            dragOffsetPx = 0f
                            exitGame()
                        } else {
                            dragOffsetPx = 0f
                        }
                    } else {
                        dragOffsetPx = 0f
                    }
                }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        val boardElement: @Composable (Modifier) -> Unit = { mod ->
            if (state.isLoading) {
                Box(modifier = mod, contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent)
                }
            } else {
                SudokuBoardView(
                    state = state,
                    onCellClick = { viewModel.selectCell(it) },
                    onDrawStrokeEnd = { viewModel.addDrawStroke(it) },
                    onResumeClick = { viewModel.togglePause() },
                    modifier = mod
                )
            }
        }

        val hintAndDrawOverlay: @Composable () -> Unit = {
            AnimatedVisibility(
                visible = state.activeHint != null,
                enter = expandVertically(tween(220)) + fadeIn(),
                exit = shrinkVertically(tween(180)) + fadeOut()
            ) {
                state.activeHint?.let { hint ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surface,
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = hint.localizedTitle(s),
                                    color = palette.accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = hint.localizedExplanation(s),
                                    color = palette.givenText,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { viewModel.applyActiveHint() }) {
                                Icon(Icons.Rounded.Check, contentDescription = s.cdApplyHint, tint = palette.success)
                            }
                            IconButton(onClick = { viewModel.dismissHint() }) {
                                Icon(Icons.Rounded.Close, contentDescription = s.cdCloseHint, tint = palette.secondaryText)
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = state.drawMode || state.drawStrokes.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.drawMode) s.drawModeActiveBanner else s.drawStrokesCount(state.drawStrokes.size),
                        color = palette.drawStroke,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { viewModel.undoDrawStroke() }) {
                            Text(s.undoStroke, fontSize = 12.sp)
                        }
                        TextButton(onClick = { viewModel.clearDrawStrokes() }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.clearStrokes, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        val actionToolbars: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ToolActionButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = s.toolUndo,
                    enabled = state.canUndo,
                    onClick = { viewModel.undo() },
                    modifier = Modifier.weight(1f)
                )
                ToolActionButton(
                    icon = Icons.AutoMirrored.Rounded.Backspace,
                    label = s.toolErase,
                    onClick = { viewModel.eraseSelected() },
                    modifier = Modifier.weight(1f)
                )
                ToolActionButton(
                    icon = Icons.Rounded.Edit,
                    label = if (state.notesMode) s.toolNotesOn else s.toolNotes,
                    active = state.notesMode,
                    onClick = { viewModel.toggleNotesMode() },
                    modifier = Modifier.weight(1f)
                )
                ToolActionButton(
                    icon = Icons.Rounded.AutoFixHigh,
                    label = s.toolFastNotes,
                    onClick = { viewModel.autoFillNotes() },
                    modifier = Modifier.weight(1f)
                )
                ToolActionButton(
                    icon = Icons.Rounded.Lightbulb,
                    label = s.toolHint,
                    onClick = { viewModel.requestHint() },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProModeChip(
                    icon = Icons.Rounded.Bolt,
                    label = if (state.settings.fastInputMode) s.chipFastLocked else s.chipFastNormal,
                    active = state.settings.fastInputMode,
                    onClick = {
                        viewModel.updateSettings { it.copy(fastInputMode = !it.fastInputMode) }
                    },
                    modifier = Modifier.weight(1f)
                )
                ProModeChip(
                    icon = Icons.Rounded.Brush,
                    label = if (state.drawMode) s.chipDrawOn else s.chipDrawOff,
                    active = state.drawMode,
                    onClick = { viewModel.toggleDrawMode() },
                    modifier = Modifier.weight(0.75f)
                )
            }
        }

        Column(
            modifier = Modifier
                .then(if (adaptive.isDualPane) Modifier.fillMaxSize() else Modifier.widthIn(max = 620.dp).fillMaxHeight())
                .graphicsLayer {
                    translationX = animatedDragPx * 0.28f
                }
                .padding(horizontal = if (adaptive.isDualPane) 20.dp else 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TopBarActionPill(
                    contentDescription = s.cdBack,
                    onClick = exitGame
                ) { tint ->
                    ChevronBackGlyph(tint = tint, modifier = Modifier.size(18.dp))
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    val modeTag = if (state.challengeMode != ChallengeMode.STANDARD) "${state.challengeMode.localizedTitle(s)} · " else ""
                    Text(
                        text = "$modeTag${state.spec.shortLabel} · ${state.difficulty.localizedTitle(s)}",
                        color = palette.givenText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (state.dailyDate != null) {
                        Text(
                            text = state.dailyDate,
                            color = palette.secondaryText,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TopBarActionPill(
                        contentDescription = s.cdPause,
                        highlighted = state.isPaused,
                        highlightColor = Color(0xFFF59E0B),
                        onClick = { viewModel.togglePause() }
                    ) { tint ->
                        PausePlayGlyph(
                            isPaused = state.isPaused,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    TopBarActionPill(
                        contentDescription = s.cdSettings,
                        highlighted = showSettingsSheet,
                        highlightColor = palette.accent,
                        onClick = { showSettingsSheet = true }
                    ) { tint ->
                        SettingsSlidersGlyph(tint = tint, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Status Strip (Hearts + Quick Theme Pill + Live Timer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val limit = state.effectiveMistakeLimit
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (state.mistakes > 0 && limit != null) palette.cellErrorBg.copy(alpha = 0.7f) else palette.surface,
                    shadowElevation = 1.dp
                ) {
                    if (limit != null) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val remainingLives = (limit - state.mistakes).coerceAtLeast(0)
                            for (i in 0 until limit) {
                                val alive = i < remainingLives
                                val heartScale by animateFloatAsState(
                                    targetValue = if (alive) 1f else 0.78f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "heart$i"
                                )
                                Icon(
                                    imageVector = if (alive) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (alive) Color(0xFFEF4444) else palette.secondaryText.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .graphicsLayer { scaleX = heartScale; scaleY = heartScale }
                                )
                            }
                        }
                    } else {
                        Text(
                            text = s.practiceFreeLabel,
                            color = palette.success,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Quick theme switcher pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val all = SudokuThemeId.entries
                            val next = all[(all.indexOf(state.settings.themeId) + 1) % all.size]
                            viewModel.setTheme(next)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = state.settings.themeId.localizedName(s),
                            color = palette.secondaryText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (state.settings.showTimer || state.timeLimitSeconds != null) {
                    val timeLimit = state.timeLimitSeconds
                    val displaySeconds = if (timeLimit != null) (timeLimit - state.elapsedSeconds).coerceAtLeast(0) else state.elapsedSeconds
                    val urgent = timeLimit != null && displaySeconds <= 30
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (urgent) palette.cellErrorBg else palette.surface,
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            urgent -> palette.errorText
                                            state.isPaused -> Color(0xFFF59E0B)
                                            else -> palette.success
                                        }
                                    )
                            )
                            Text(
                                text = formatDuration(displaySeconds),
                                color = if (urgent) palette.errorText else palette.givenText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (adaptive.isDualPane) {
                // Foldable / Wide / Landscape Tablet Two-Pane Layout
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    boardElement(
                        Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                    )

                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight()
                            .widthIn(max = 420.dp)
                            .then(
                                if (adaptive.isShortHeight) Modifier.verticalScroll(rememberScrollState())
                                else Modifier
                            ),
                        verticalArrangement = Arrangement.Center
                    ) {
                        hintAndDrawOverlay()
                        actionToolbars()

                        // Grid Keypad (3x3 / 3x2 / 2x2) when comfortable height; 1-row when short
                        if (!adaptive.isShortHeight) {
                            val cols = when (state.spec) {
                                GridSpec.GRID_4 -> 2
                                GridSpec.GRID_6 -> 3
                                GridSpec.GRID_9 -> 3
                            }
                            val rows = (state.spec.size + cols - 1) / cols
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (r in 0 until rows) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        for (c in 0 until cols) {
                                            val d = r * cols + c + 1
                                            if (d <= state.spec.size) {
                                                NumberPadKey(
                                                    digit = d,
                                                    remaining = remainingCounts[d],
                                                    isCompleted = state.settings.hideCompletedDigits && d in completedDigits,
                                                    isLocked = state.settings.fastInputMode && state.lockedDigit == d,
                                                    notesMode = state.notesMode,
                                                    onClick = { viewModel.tapNumber(d) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (d in 1..state.spec.size) {
                                    NumberPadKey(
                                        digit = d,
                                        remaining = remainingCounts[d],
                                        isCompleted = state.settings.hideCompletedDigits && d in completedDigits,
                                        isLocked = state.settings.fastInputMode && state.lockedDigit == d,
                                        notesMode = state.notesMode,
                                        onClick = { viewModel.tapNumber(d) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Portrait (Phone / Folded / Wide Portrait / Tablet Portrait)
                boardElement(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                hintAndDrawOverlay()
                Spacer(modifier = Modifier.height(4.dp))
                actionToolbars()

                // Horizontal Number Pad Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (d in 1..state.spec.size) {
                        val isDone = state.settings.hideCompletedDigits && d in completedDigits
                        val isLocked = state.settings.fastInputMode && state.lockedDigit == d
                        val rem = remainingCounts[d]
                        NumberPadKey(
                            digit = d,
                            remaining = rem,
                            isCompleted = isDone,
                            isLocked = isLocked,
                            notesMode = state.notesMode,
                            onClick = { viewModel.tapNumber(d) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Edge Swipe-Back Visual Pill
        if (animatedDragPx > 2f) {
            val progress = (animatedDragPx / swipeThresholdPx).coerceIn(0f, 1f)
            val ready = animatedDragPx >= swipeThresholdPx
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
                    .graphicsLayer {
                        translationX = (-36f + 42f * progress)
                        alpha = (progress * 1.15f).coerceIn(0f, 1f)
                        val sPill = 0.82f + 0.18f * progress
                        scaleX = sPill
                        scaleY = sPill
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (ready) palette.accent else palette.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(width = 40.dp, height = 56.dp)
                        .border(
                            1.dp,
                            if (ready) palette.accent else palette.boardBorder.copy(alpha = 0.6f),
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ChevronBackGlyph(
                            tint = if (ready) palette.onAccent else palette.givenText,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.4.dp
                        )
                    }
                }
            }
        }

        // Victory Confetti Overlay
        VictoryConfettiOverlay(
            triggerKey = state.victoryTrigger,
            accentColor = palette.accent
        )

        // Victory Dialog
        if (state.isVictory) {
            AlertDialog(
                onDismissRequest = {},
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(44.dp)
                    )
                },
                title = {
                    Text(s.winTitle, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(s.winDiffFormat(state.spec.shortLabel, state.difficulty.localizedTitle(s)))
                        Text(s.winTimeFormat(formatDuration(state.elapsedSeconds)))
                        Text(s.winMistakesHintsFormat(state.mistakes, state.hintsUsed))
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (state.challengeMode != ChallengeMode.STANDARD) {
                                viewModel.startChallenge(state.challengeMode)
                            } else {
                                viewModel.startNewGame(state.spec, state.difficulty)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) {
                        Text(s.playAgain)
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = onBack) {
                        Text(s.backHome)
                    }
                }
            )
        }

        // Game Over Dialog (Mistake Limit or Timeout)
        if (state.isGameOver) {
            AlertDialog(
                onDismissRequest = {},
                title = {
                    Text(
                        text = if (state.isTimedOut) s.timeOutTitle else s.mistakeLimitTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = if (state.isTimedOut) s.timeOutBody
                        else s.mistakeLimitBody(state.mistakes)
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.reviveAfterMistakeLimit() },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                    ) {
                        Text(if (state.isTimedOut) s.addExtraMinute else s.continueChallenge)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onBack) {
                        Text(s.backHome)
                    }
                }
            )
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            containerColor = palette.surface
        ) {
            GameSettingsSheet(
                state = state,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun ToolActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSudokuPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "toolScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (active) palette.accent else palette.surface,
        animationSpec = tween(180),
        label = "toolBg"
    )
    val fgColor = when {
        !enabled -> palette.secondaryText.copy(alpha = 0.4f)
        active -> palette.onAccent
        else -> palette.givenText
    }

    val borderColor by animateColorAsState(
        targetValue = if (active) palette.accent else palette.boardBorder.copy(alpha = 0.45f),
        animationSpec = tween(180),
        label = "toolBorder"
    )

    Column(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .padding(horizontal = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = fgColor, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(3.dp))
        Text(text = label, color = fgColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ProModeChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSudokuPalette.current
    val bg by animateColorAsState(if (active) palette.accentSoft else palette.surfaceElevated, tween(160), label = "chipBg")
    val borderColor by animateColorAsState(if (active) palette.accent else palette.boardBorder.copy(alpha = 0.5f), tween(160), label = "chipBorder")
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) palette.accent else palette.secondaryText,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = if (active) palette.accent else palette.secondaryText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NumberPadKey(
    digit: Int,
    remaining: Int,
    isCompleted: Boolean,
    isLocked: Boolean,
    notesMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSudokuPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressShift by animateFloatAsState(
        targetValue = if (pressed && !isCompleted) 5f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "keyShift"
    )
    val scale by animateFloatAsState(
        targetValue = when {
            isCompleted -> 0.84f
            pressed -> 0.94f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "keyScale"
    )
    val alpha by animateFloatAsState(if (isCompleted) 0.25f else 1f, tween(260), label = "keyAlpha")
    val bg by animateColorAsState(
        targetValue = if (isLocked) palette.accent else palette.surface,
        animationSpec = tween(160),
        label = "keyBg"
    )
    val ledgeColor = if (isLocked) palette.accent.copy(alpha = 0.65f) else palette.boardBorder.copy(alpha = 0.7f)

    Box(
        modifier = modifier
            .height(64.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }
    ) {
        // Tactile 3D bottom ledge
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 3.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ledgeColor)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.dp)
                .graphicsLayer { translationY = pressShift }
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
                .border(
                    width = if (isLocked) 1.5.dp else 1.dp,
                    color = if (isLocked) palette.accent else palette.boardBorder.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable(enabled = !isCompleted, interactionSource = interaction, indication = null, onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = digit.toString(),
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                color = when {
                    isLocked -> palette.onAccent
                    notesMode -> palette.secondaryText
                    else -> palette.inputText
                }
            )
            Text(
                text = if (isCompleted) "✓" else remaining.toString(),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isLocked) palette.onAccent.copy(alpha = 0.85f) else palette.secondaryText
            )
        }
    }
}

@Composable
private fun GameSettingsSheet(
    state: GameUiState,
    viewModel: GameViewModel
) {
    val palette = LocalSudokuPalette.current
    val str = LocalStrings.current
    val s = state.settings
    val langAnim by animateFloatAsState(
        targetValue = s.language.ordinal.toFloat(),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
        label = "sheetLang"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(str.gameSettingsTitle, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = palette.givenText)
        Spacer(Modifier.height(2.dp))

        // Language Switcher Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = str.languageRowLabel, color = palette.givenText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            LiquidCapsuleTabBar(
                labels = AppLanguage.entries.map { it.label },
                pagerPosition = langAnim,
                onSelect = { idx -> viewModel.setLanguage(AppLanguage.entries[idx]) },
                selectedTextColor = palette.onAccent,
                pillHeight = 30.dp,
                fontSize = 12.sp,
                outerCorner = 12.dp,
                pillCorner = 9.dp,
                modifier = Modifier.width(148.dp)
            )
        }

        // Theme Picker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (t in SudokuThemeId.entries) {
                val selected = s.themeId == t
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { viewModel.setTheme(t) }
                        .padding(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(t.previewColor)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) palette.givenText else palette.boardBorder,
                                shape = CircleShape
                            )
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = t.localizedName(str),
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) palette.accent else palette.secondaryText
                    )
                }
            }
        }

        SettingSwitchRow(str.sheetSound, s.soundEnabled) { v -> viewModel.updateSettings { it.copy(soundEnabled = v) } }
        SoundStyleSelectorRow(
            selectedStyle = s.soundStyle,
            soundEnabled = s.soundEnabled,
            onSelect = { viewModel.setSoundStyle(it) }
        )
        SettingSwitchRow(str.sheetHaptics, s.hapticsEnabled) { v -> viewModel.updateSettings { it.copy(hapticsEnabled = v) } }
        SettingSwitchRow(str.sheetPeers, s.highlightPeers) { v -> viewModel.updateSettings { it.copy(highlightPeers = v) } }
        SettingSwitchRow(str.sheetSameDigits, s.highlightSameDigits) { v -> viewModel.updateSettings { it.copy(highlightSameDigits = v) } }
        SettingSwitchRow(str.sheetSameNotes, s.highlightSameNotes) { v -> viewModel.updateSettings { it.copy(highlightSameNotes = v) } }
        SettingSwitchRow(str.sheetAutoClear, s.autoClearNotes) { v -> viewModel.updateSettings { it.copy(autoClearNotes = v) } }
        SettingSwitchRow(str.sheetHideCompleted, s.hideCompletedDigits) { v -> viewModel.updateSettings { it.copy(hideCompletedDigits = v) } }
        SettingSwitchRow(str.sheetShowTimer, s.showTimer) { v -> viewModel.updateSettings { it.copy(showTimer = v) } }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SettingSwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalSudokuPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, color = palette.givenText, fontSize = 15.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%02d:%02d".format(m, s)
}
