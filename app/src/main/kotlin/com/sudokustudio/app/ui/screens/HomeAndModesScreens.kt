package com.sudokustudio.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudokustudio.app.data.DifficultyStats
import com.sudokustudio.app.online.PlatformOnline
import com.sudokustudio.app.ui.components.LeaderboardPanel
import com.sudokustudio.app.ui.game.GameUiState
import com.sudokustudio.app.ui.game.GameViewModel
import com.sudokustudio.app.ui.game.formatDuration
import com.sudokustudio.app.ui.theme.AppLanguage
import com.sudokustudio.app.ui.theme.LocalAdaptiveSpec
import com.sudokustudio.app.ui.theme.LocalStrings
import com.sudokustudio.app.ui.theme.LocalSudokuPalette
import com.sudokustudio.app.ui.theme.SudokuThemeId
import com.sudokustudio.app.ui.theme.localizedName
import com.sudokustudio.app.ui.theme.localizedTitle
import com.sudokustudio.core.sudoku.ChallengeMode
import com.sudokustudio.core.sudoku.Difficulty
import com.sudokustudio.core.sudoku.GridSpec
import com.sudokustudio.core.sudoku.RankTier
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal fun PagerState.continuousPosition(): Float =
    (currentPage + currentPageOffsetFraction).coerceIn(0f, (pageCount - 1).coerceAtLeast(0).toFloat())

internal fun Modifier.pagerDepthTransition(pagerState: PagerState, page: Int): Modifier = graphicsLayer {
    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
    val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)
    val scale = 1f - 0.055f * absOffset
    alpha = 1f - 0.22f * absOffset
    scaleX = scale
    scaleY = scale
    rotationY = (-pageOffset * 7f).coerceIn(-10f, 10f)
    cameraDistance = 16f * density
}

internal suspend fun PagerState.animateSilkyToPage(target: Int) {
    animateScrollToPage(
        page = target.coerceIn(0, (pageCount - 1).coerceAtLeast(0)),
        animationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = 340f
        )
    )
}

@Composable
internal fun LiquidCapsuleTabBar(
    labels: List<String>,
    pagerPosition: Float,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pillColorForIndex: ((Int) -> Color)? = null,
    unselectedTextColor: Color? = null,
    selectedTextColor: Color = Color.White,
    pillHeight: Dp = 36.dp,
    fontSize: TextUnit = 13.sp,
    outerCorner: Dp = 15.dp,
    pillCorner: Dp = 11.dp
) {
    val palette = LocalSudokuPalette.current
    val resolvedPillColor = pillColorForIndex ?: { palette.accent }
    val resolvedUnselected = unselectedTextColor ?: palette.secondaryText
    val maxIdx = (labels.size - 1).coerceAtLeast(0)
    val clampedPos = pagerPosition.coerceIn(0f, maxIdx.toFloat())
    val loIdx = floor(clampedPos).toInt().coerceIn(0, maxIdx)
    val hiIdx = ceil(clampedPos).toInt().coerceIn(0, maxIdx)
    val blend = (clampedPos - loIdx).coerceIn(0f, 1f)
    val activePillColor = lerp(resolvedPillColor(loIdx), resolvedPillColor(hiIdx), blend)

    val nearest = clampedPos.roundToInt().coerceIn(0, maxIdx)
    val travelFrac = abs(clampedPos - nearest) * 2f
    val stretchFactor = sin(travelFrac * PI / 2.0).toFloat().coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(outerCorner),
        color = palette.surface,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, palette.boardBorder.copy(alpha = 0.4f), RoundedCornerShape(outerCorner))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val slotWidth = maxWidth / labels.size.coerceAtLeast(1)

            Box(
                modifier = Modifier
                    .width(slotWidth)
                    .height(pillHeight)
                    .graphicsLayer {
                        translationX = slotWidth.toPx() * clampedPos
                        scaleX = 1f + 0.12f * stretchFactor
                        scaleY = 1f - 0.06f * stretchFactor
                    }
                    .clip(RoundedCornerShape(pillCorner))
                    .background(activePillColor)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pillHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                labels.forEachIndexed { idx, label ->
                    val closeness = (1f - abs(clampedPos - idx)).coerceIn(0f, 1f)
                    val textColor = lerp(resolvedUnselected, selectedTextColor, closeness)
                    val textScale = 0.94f + 0.07f * closeness
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(pillCorner))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(idx) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = textColor,
                            fontSize = fontSize,
                            fontWeight = if (closeness > 0.5f) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.graphicsLayer {
                                scaleX = textScale
                                scaleY = textScale
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AnimatedDeckCard(
    index: Int,
    playKey: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(if (playKey <= 0) 1f else 0f) }
    LaunchedEffect(playKey) {
        if (playKey <= 0) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        delay((index.coerceAtMost(10)) * 45L)
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = 380f
                )
            )
        }
    }
    val p = progress.value
    val lateralTilt = if (index % 2 == 0) 8f else -8f
    Box(
        modifier = modifier.graphicsLayer {
            val inv = 1f - p
            alpha = p.coerceIn(0f, 1f)
            scaleX = 0.88f + 0.12f * p
            scaleY = 0.88f + 0.12f * p
            translationY = 42f * inv
            rotationX = -14f * inv
            rotationY = lateralTilt * inv
            cameraDistance = 14f * density
        }
    ) {
        content()
    }
}

private fun difficultyAccent(d: Difficulty): Color = when (d) {
    Difficulty.BEGINNER -> Color(0xFF10B981)
    Difficulty.EASY -> Color(0xFF0EA5E9)
    Difficulty.MEDIUM -> Color(0xFFF59E0B)
    Difficulty.HARD -> Color(0xFFF97316)
    Difficulty.EXPERT -> Color(0xFF8B5CF6)
    Difficulty.MASTER -> Color(0xFFEF4444)
}

@Composable
fun HomeScreen(
    state: GameUiState,
    viewModel: GameViewModel,
    enterKey: Int = 1,
    onStartGame: (GridSpec, Difficulty, String?) -> Unit,
    onResumeGame: () -> Unit,
    onOpenDaily: () -> Unit
) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val adaptive = LocalAdaptiveSpec.current
    val specPagerState = rememberPagerState(
        initialPage = GridSpec.GRID_9.ordinal,
        pageCount = { GridSpec.entries.size }
    )
    val scope = rememberCoroutineScope()
    val today = remember { GameViewModel.todayDateKey() }

    val headerSection: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                Text(
                    text = s.appTitle,
                    fontSize = if (s.language == AppLanguage.EN) 24.sp else 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.givenText,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = s.appSubtitle,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                    letterSpacing = 1.6.sp,
                    maxLines = 1
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFF97316),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${state.streaks.first}",
                            color = palette.givenText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    shadowElevation = 2.dp,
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
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(state.settings.themeId.previewColor)
                        )
                        Text(
                            text = state.settings.themeId.localizedName(s),
                            color = palette.givenText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }

    val dailyBannerSection: @Composable () -> Unit = {
        val doneCount = listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD).count {
            state.completedDailies.containsKey("$today:${it.name}")
        }
        AnimatedDeckCard(index = 0, playKey = enterKey) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                palette.accent,
                                palette.accent.copy(alpha = 0.78f),
                                palette.accent.copy(red = (palette.accent.red * 0.85f).coerceIn(0f, 1f))
                            )
                        )
                    )
                    .clickable(onClick = onOpenDaily)
            ) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(end = 8.dp)
                ) {
                    val boxSize = size.height * 0.82f
                    val left = size.width - boxSize - 10f
                    val top = (size.height - boxSize) / 2f
                    val cell = boxSize / 3f
                    val highlights = setOf(0, 4, 8, 2)
                    for (r in 0 until 3) {
                        for (c in 0 until 3) {
                            val idx = r * 3 + c
                            drawRoundRect(
                                color = Color.White.copy(alpha = if (idx in highlights) 0.16f else 0.07f),
                                topLeft = Offset(left + c * cell + 3f, top + r * cell + 3f),
                                size = Size(cell - 6f, cell - 6f),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = palette.onAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = s.dailyBannerTitle(today),
                                color = palette.onAccent.copy(alpha = 0.9f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = if (doneCount == 3) s.dailyAllClear else s.dailyProgress(doneCount),
                            color = palette.onAccent,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD).forEach { d ->
                                val done = state.completedDailies.containsKey("$today:${d.name}")
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White.copy(alpha = if (done) 0.34f else 0.16f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (done) "${d.localizedTitle(s)} ✓" else d.localizedTitle(s),
                                        color = palette.onAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.onAccent,
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = s.goChallenge,
                            color = palette.accent,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    val resumeBannerSection: @Composable () -> Unit = {
        AnimatedVisibility(visible = state.savedGamePreview != null) {
            state.savedGamePreview?.let { saved ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, palette.accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onResumeGame),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = s.resumeAction,
                                    tint = palette.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = s.resumeTitle(saved.spec.shortLabel, saved.difficulty.localizedTitle(s)),
                                    color = palette.givenText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = s.resumeSubtitle(formatDuration(saved.elapsedSeconds), saved.mistakes),
                                    color = palette.secondaryText,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.accentSoft
                        ) {
                            Text(
                                text = s.resumeAction,
                                color = palette.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    val specSelectorSection: @Composable () -> Unit = {
        AnimatedDeckCard(index = 1, playKey = enterKey) {
            LiquidCapsuleTabBar(
                labels = GridSpec.entries.map { spec ->
                    when (spec) {
                        GridSpec.GRID_4 -> s.specMini
                        GridSpec.GRID_6 -> s.specWarmup
                        GridSpec.GRID_9 -> s.specClassic
                    }
                },
                pagerPosition = specPagerState.continuousPosition(),
                onSelect = { idx -> scope.launch { specPagerState.animateSilkyToPage(idx) } },
                selectedTextColor = palette.onAccent
            )
        }
    }

    val difficultyPagerSection: @Composable (Modifier) -> Unit = { mod ->
        HorizontalPager(
            state = specPagerState,
            beyondViewportPageCount = 2,
            pageSpacing = 12.dp,
            modifier = mod
        ) { page ->
            val spec = GridSpec.entries[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pagerDepthTransition(specPagerState, page),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                val diffs = Difficulty.entries
                for (rowIdx in 0 until 3) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        for (colIdx in 0 until 2) {
                            val tileIdx = rowIdx * 2 + colIdx
                            val diff = diffs[tileIdx]
                            AnimatedDeckCard(
                                index = tileIdx + 2,
                                playKey = enterKey,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            ) {
                                DifficultyLaunchTile(
                                    spec = spec,
                                    difficulty = diff,
                                    stats = state.statsByDifficulty[diff] ?: DifficultyStats(),
                                    onClick = { onStartGame(spec, diff, null) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        if (adaptive.isDualPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.88f)
                        .fillMaxHeight()
                        .then(if (adaptive.isShortHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    headerSection()
                    dailyBannerSection()
                    resumeBannerSection()
                    specSelectorSection()
                }
                difficultyPagerSection(
                    Modifier
                        .weight(1.12f)
                        .fillMaxHeight()
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                headerSection()
                dailyBannerSection()
                resumeBannerSection()
                specSelectorSection()
                difficultyPagerSection(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DifficultyLaunchTile(
    spec: GridSpec,
    difficulty: Difficulty,
    stats: DifficultyStats,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val tierColor = difficultyAccent(difficulty)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tileScale"
    )

    Surface(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, tierColor.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        color = palette.surface,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            tierColor.copy(alpha = if (palette.isDark) 0.12f else 0.07f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 11.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(tierColor)
                        )
                        Text(
                            text = difficulty.localizedTitle(s),
                            color = palette.givenText,
                            fontSize = if (s.language == AppLanguage.EN) 14.sp else 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = tierColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = s.cluesFormat(difficulty.clueTarget(spec)),
                            color = tierColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // 6-segment difficulty meter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val level = difficulty.ordinal + 1
                    for (seg in 1..6) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (seg <= level) tierColor.copy(alpha = 0.85f)
                                    else palette.boardBorder.copy(alpha = 0.35f)
                                )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stats.bestSeconds?.let { s.bestTimeFormat(formatDuration(it)) } ?: s.tapToPlay,
                        color = if (stats.bestSeconds != null) tierColor else palette.secondaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = s.winsFormat(stats.won),
                        color = palette.secondaryText,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ChallengeCenterScreen(
    state: GameUiState,
    enterKey: Int = 1,
    onStartChallenge: (ChallengeMode) -> Unit
) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val adaptive = LocalAdaptiveSpec.current
    val today = remember { LocalDate.now() }
    val monday = remember(today) { today.with(DayOfWeek.MONDAY) }
    val curTier = RankTier.forWins(state.rankWins)
    val nextTier = RankTier.entries.getOrNull(curTier.ordinal + 1)

    val headerSection: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = s.challengeTitle,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                color = palette.givenText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.accentSoft,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = curTier.localizedTitle(s),
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    val weekStripSection: @Composable () -> Unit = {
        AnimatedDeckCard(index = 0, playKey = enterKey) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val labels = s.weekdayLabels
                    for (i in 0 until 7) {
                        val d = monday.plusDays(i.toLong())
                        val key = d.format(DateTimeFormatter.ISO_LOCAL_DATE)
                        val done = state.completedDailies.keys.any { it.startsWith("$key:") }
                        val isToday = d == today

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = labels[i],
                                fontSize = 10.sp,
                                color = if (isToday) palette.accent else palette.secondaryText,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            done -> palette.success
                                            isToday -> palette.accentSoft
                                            else -> palette.surfaceElevated
                                        }
                                    )
                                    .then(
                                        if (isToday && !done) Modifier.border(1.5.dp, palette.accent, CircleShape)
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (done) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                } else {
                                    Text(
                                        text = d.dayOfMonth.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isToday) palette.accent else palette.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val rankHeroSection: @Composable (Modifier) -> Unit = { mod ->
        AnimatedDeckCard(index = 1, playKey = enterKey, modifier = mod) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (adaptive.isDualPane && !adaptive.isShortHeight) Modifier.fillMaxHeight() else Modifier)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF4338CA), Color(0xFF6D28D9))
                        )
                    )
                    .clickable { onStartChallenge(ChallengeMode.RANK_TRIAL) }
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cell = size.height * 0.25f
                    val startX = size.width - cell * 3.4f
                    val startY = (size.height - cell * 3f) / 2f
                    for (r in 0 until 3) {
                        for (c in 0 until 3) {
                            drawRoundRect(
                                color = Color.White.copy(alpha = if ((r + c) % 2 == 0) 0.14f else 0.06f),
                                topLeft = Offset(startX + c * cell, startY + r * cell),
                                size = Size(cell - 5f, cell - 5f),
                                cornerRadius = CornerRadius(7f, 7f)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = s.rankCardTag,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = s.rankTitleFormat(curTier.localizedTitle(s), curTier.ordinal + 1),
                                color = Color.White,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            shadowElevation = 4.dp
                        ) {
                            Text(
                                text = s.rankStartAction,
                                color = Color(0xFF4338CA),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }

                    val targetProgress = if (nextTier == null) {
                        1f
                    } else {
                        val span = (nextTier.requiredWins - curTier.requiredWins).coerceAtLeast(1)
                        ((state.rankWins - curTier.requiredWins).toFloat() / span).coerceIn(0.06f, 1f)
                    }
                    val animProgress by animateFloatAsState(
                        targetValue = targetProgress,
                        animationSpec = tween(550),
                        label = "rankProgress"
                    )
                    LinearProgressIndicator(
                        progress = { animProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Color(0xFFFDE047),
                        trackColor = Color.White.copy(alpha = 0.22f)
                    )
                    Text(
                        text = if (nextTier != null) s.rankNextTierHint(
                            nextTier.requiredWins - state.rankWins,
                            nextTier.localizedTitle(s),
                            curTier.difficulty.localizedTitle(s)
                        ) else s.rankMaxHint(state.rankWins),
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    val posterMatrixSection: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedDeckCard(
                    index = 2,
                    playKey = enterKey,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    ChallengePosterCard(
                        title = s.blitzTitle,
                        subtitle = s.blitzSubtitle,
                        badge = s.blitzBadge,
                        footer = s.clearedTimesFormat(state.challengeWins[ChallengeMode.SPEED_BLITZ] ?: 0),
                        icon = Icons.Rounded.Bolt,
                        gradient = listOf(Color(0xFF0284C7), Color(0xFF2563EB)),
                        onClick = { onStartChallenge(ChallengeMode.SPEED_BLITZ) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                AnimatedDeckCard(
                    index = 3,
                    playKey = enterKey,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    ChallengePosterCard(
                        title = s.oneLifeTitle,
                        subtitle = s.oneLifeSubtitle,
                        badge = s.oneLifeBadge,
                        footer = s.clearedTimesFormat(state.challengeWins[ChallengeMode.ONE_LIFE] ?: 0),
                        icon = Icons.Rounded.Shield,
                        gradient = listOf(Color(0xFFEA580C), Color(0xFFDC2626)),
                        onClick = { onStartChallenge(ChallengeMode.ONE_LIFE) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedDeckCard(
                    index = 4,
                    playKey = enterKey,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    ChallengePosterCard(
                        title = s.clue17Title,
                        subtitle = s.clue17Subtitle,
                        badge = s.clue17Badge,
                        footer = s.clearedTimesFormat(state.challengeWins[ChallengeMode.CLUE_17] ?: 0),
                        icon = Icons.Rounded.AutoAwesome,
                        gradient = listOf(Color(0xFF334155), Color(0xFF0F172A)),
                        onClick = { onStartChallenge(ChallengeMode.CLUE_17) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                val todayKey = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val todaySec = state.completedDailies["$todayKey:${Difficulty.MEDIUM.name}"]
                AnimatedDeckCard(
                    index = 5,
                    playKey = enterKey,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    ChallengePosterCard(
                        title = s.dailyPeakTitle,
                        subtitle = s.dailyPeakSubtitle,
                        badge = if (todaySec != null) s.dailyDoneBadge else s.dailyTodayBadge,
                        footer = todaySec?.let { s.todayTimeFormat(formatDuration(it)) } ?: s.tapCheckIn,
                        icon = Icons.Rounded.CalendarMonth,
                        gradient = listOf(Color(0xFF059669), Color(0xFF0D9488)),
                        onClick = { onStartChallenge(ChallengeMode.DAILY_PEAK) },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        if (adaptive.isDualPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.86f)
                        .fillMaxHeight()
                        .then(if (adaptive.isShortHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    headerSection()
                    weekStripSection()
                    rankHeroSection(
                        if (adaptive.isShortHeight) Modifier.fillMaxWidth()
                        else Modifier.weight(1f).fillMaxWidth()
                    )
                }
                posterMatrixSection(
                    Modifier
                        .weight(1.14f)
                        .fillMaxHeight()
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                headerSection()
                weekStripSection()
                rankHeroSection(Modifier.fillMaxWidth())
                posterMatrixSection(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ChallengePosterCard(
    title: String,
    subtitle: String,
    badge: String,
    footer: String,
    icon: ImageVector,
    gradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "posterScale"
    )

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(gradient))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        // Subtle vector art circles in bottom-right
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.9f, size.height * 0.85f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.minDimension * 0.24f,
                center = Offset(size.width * 0.68f, size.height * 0.95f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badge,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.84f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }

            Text(
                text = footer,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun StatsScreen(
    state: GameUiState,
    viewModel: GameViewModel,
    enterKey: Int = 1
) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val adaptive = LocalAdaptiveSpec.current
    val statsTabPager = rememberPagerState(
        initialPage = 0,
        pageCount = { if (PlatformOnline.isSupported) 2 else 1 }
    )
    val diffPagerState = rememberPagerState(
        initialPage = Difficulty.EASY.ordinal,
        pageCount = { Difficulty.entries.size }
    )
    val scope = rememberCoroutineScope()
    val selectedDiff = Difficulty.entries[diffPagerState.currentPage]
    var showClearDialog by remember { mutableStateOf(false) }
    val totalWon = state.statsByDifficulty.values.sumOf { it.won }
    val totalFlawless = state.statsByDifficulty.values.sumOf { it.flawlessWon }

    val headerSection: @Composable () -> Unit = {
        val showClear = statsTabPager.currentPage == 0
        val clearAlpha by animateFloatAsState(
            targetValue = if (showClear) 1f else 0f,
            animationSpec = tween(180),
            label = "clearAlpha"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(s.statsTitle, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = palette.givenText)
            TextButton(
                onClick = { showClearDialog = true },
                enabled = showClear,
                modifier = Modifier.graphicsLayer { alpha = clearAlpha }
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.clearStatsAction)
            }
        }
    }

    val kpiGridSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            AnimatedDeckCard(index = 0, playKey = enterKey) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    StatBadgeCard(Icons.Rounded.LocalFireDepartment, s.kpiCurrentStreak, s.gamesFormat(state.streaks.first), Color(0xFFF97316), Modifier.weight(1f))
                    StatBadgeCard(Icons.Rounded.Timer, s.kpiBestStreak, s.gamesFormat(state.streaks.second), palette.accent, Modifier.weight(1f))
                }
            }
            AnimatedDeckCard(index = 1, playKey = enterKey) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    StatBadgeCard(Icons.Rounded.EmojiEvents, s.kpiTotalWins, s.gamesFormat(totalWon), Color(0xFF10B981), Modifier.weight(1f))
                    StatBadgeCard(Icons.Rounded.Verified, s.kpiFlawless, s.gamesFormat(totalFlawless), Color(0xFF8B5CF6), Modifier.weight(1f))
                }
            }
        }
    }

    val barChartSection: @Composable () -> Unit = {
        AnimatedDeckCard(index = 2, playKey = enterKey) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.boardBorder.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.winDistTitle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.givenText)
                    val maxWon = (state.statsByDifficulty.values.maxOfOrNull { it.won } ?: 1).coerceAtLeast(1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Difficulty.entries.forEach { d ->
                            val w = state.statsByDifficulty[d]?.won ?: 0
                            val targetRatio = (w.toFloat() / maxWon).coerceAtLeast(0.10f)
                            val animRatio by animateFloatAsState(
                                targetValue = targetRatio * 0.68f,
                                animationSpec = spring(dampingRatio = 0.7f, stiffness = 360f),
                                label = "barHeight"
                            )
                            val isSelected = d == selectedDiff
                            val barColor = difficultyAccent(d)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { scope.launch { diffPagerState.animateSilkyToPage(d.ordinal) } },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = w.toString(),
                                    fontSize = 10.sp,
                                    color = if (isSelected) barColor else palette.secondaryText,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .width(if (isSelected) 22.dp else 18.dp)
                                        .fillMaxHeight(animRatio)
                                        .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                        .background(
                                            when {
                                                w > 0 -> barColor
                                                isSelected -> barColor.copy(alpha = 0.45f)
                                                else -> palette.surfaceElevated
                                            }
                                        )
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = d.localizedTitle(s),
                                    fontSize = 10.sp,
                                    color = if (isSelected) barColor else palette.secondaryText,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val diffSelectorSection: @Composable () -> Unit = {
        AnimatedDeckCard(index = 3, playKey = enterKey) {
            LiquidCapsuleTabBar(
                labels = Difficulty.entries.map { it.localizedTitle(s) },
                pagerPosition = diffPagerState.continuousPosition(),
                onSelect = { idx -> scope.launch { diffPagerState.animateSilkyToPage(idx) } },
                pillColorForIndex = { idx -> difficultyAccent(Difficulty.entries[idx]) },
                fontSize = 11.sp,
                outerCorner = 16.dp,
                pillCorner = 12.dp
            )
        }
    }

    val detailPagerSection: @Composable () -> Unit = {
        AnimatedDeckCard(index = 4, playKey = enterKey) {
            HorizontalPager(
                state = diffPagerState,
                beyondViewportPageCount = 5,
                pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val diff = Difficulty.entries[page]
                val stats = state.statsByDifficulty[diff] ?: DifficultyStats()
                val accent = difficultyAccent(diff)
                val animRate by animateFloatAsState(
                    targetValue = (stats.winRatePercent / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(450),
                    label = "winRateBar"
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pagerDepthTransition(diffPagerState, page)
                        .border(
                            1.dp,
                            accent.copy(alpha = 0.25f),
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Text(s.diffWinRateFormat(diff.localizedTitle(s)), color = palette.secondaryText, fontSize = 14.sp)
                            }
                            Text(
                                text = "${stats.winRatePercent}%",
                                color = accent,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animRate },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = accent,
                            trackColor = palette.surfaceElevated
                        )
                        StatRow(s.rowPlayedWon, s.playedWonValue(stats.started, stats.won))
                        StatRow(s.rowFlawless, s.gamesFormat(stats.flawlessWon))
                        StatRow(s.rowBestTime, stats.bestSeconds?.let { formatDuration(it) } ?: "--:--")
                        StatRow(s.rowAvgTime, stats.avgSeconds?.let { formatDuration(it) } ?: "--:--")
                    }
                }
            }
        }
    }

    val personalStatsContent: @Composable () -> Unit = {
        if (adaptive.isDualPane) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .then(if (adaptive.isShortHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    kpiGridSection()
                    barChartSection()
                }
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .then(if (adaptive.isShortHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                    verticalArrangement = Arrangement.spacedBy(11.dp, Alignment.CenterVertically)
                ) {
                    diffSelectorSection()
                    detailPagerSection()
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                kpiGridSection()
                barChartSection()
                diffSelectorSection()
                detailPagerSection()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .then(if (adaptive.isDualPane) Modifier.fillMaxSize() else Modifier.widthIn(max = 680.dp).fillMaxHeight())
                .padding(horizontal = if (adaptive.isDualPane) 18.dp else 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            headerSection()
            if (PlatformOnline.isSupported) {
                LiquidCapsuleTabBar(
                    labels = listOf(
                        if (s.language == AppLanguage.ZH) "我的战绩" else "My Stats",
                        if (s.language == AppLanguage.ZH) "全球排行" else "Leaderboard"
                    ),
                    pagerPosition = statsTabPager.continuousPosition(),
                    onSelect = { idx -> scope.launch { statsTabPager.animateSilkyToPage(idx) } },
                    pillHeight = 36.dp,
                    fontSize = 13.sp,
                    outerCorner = 15.dp,
                    pillCorner = 11.dp
                )
            }
            HorizontalPager(
                state = statsTabPager,
                userScrollEnabled = false,
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) { tabIdx ->
                if (tabIdx == 0) {
                    personalStatsContent()
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LeaderboardPanel(
                            state = state,
                            viewModel = viewModel,
                            modifier = Modifier.widthIn(max = 720.dp)
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(s.clearDialogTitle) },
            text = { Text(s.clearDialogBody) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllStats()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.errorText)
                ) { Text(s.clearDialogConfirm) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun StatBadgeCard(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalSudokuPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(label, fontSize = 11.sp, color = palette.secondaryText)
                Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = palette.givenText)
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    val palette = LocalSudokuPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = palette.secondaryText, fontSize = 13.sp)
        Text(value, color = palette.givenText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}
