package com.sudokustudio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sudokustudio.app.ui.game.GameScreen
import com.sudokustudio.app.ui.game.GameViewModel
import com.sudokustudio.app.ui.screens.ChallengeCenterScreen
import com.sudokustudio.app.ui.screens.HomeScreen
import com.sudokustudio.app.ui.screens.StatsScreen
import com.sudokustudio.app.ui.screens.StudioSettingsScreen
import com.sudokustudio.app.ui.screens.animateSilkyToPage
import com.sudokustudio.app.ui.screens.continuousPosition
import com.sudokustudio.app.ui.screens.pagerDepthTransition
import androidx.compose.ui.platform.LocalContext
import com.sudokustudio.app.ui.theme.AppLanguage
import com.sudokustudio.app.ui.theme.LocalAdaptiveSpec
import com.sudokustudio.app.ui.theme.LocalStrings
import com.sudokustudio.app.ui.theme.LocalSudokuPalette
import com.sudokustudio.app.ui.theme.SudokuStudioTheme
import com.sudokustudio.app.ui.theme.computeAdaptiveSpec
import com.sudokustudio.app.update.AppUpdateState
import com.sudokustudio.app.update.PlatformUpdater
import com.sudokustudio.app.update.StartupUpdateDialogHost
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: GameViewModel = viewModel()
            val state by vm.uiState.collectAsState()

            SudokuStudioTheme(
                themeId = state.settings.themeId,
                language = state.settings.language
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val adaptive = computeAdaptiveSpec(maxWidth, maxHeight)
                    CompositionLocalProvider(LocalAdaptiveSpec provides adaptive) {
                        SudokuStudioApp(viewModel = vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun SudokuStudioApp(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsState()
    val palette = LocalSudokuPalette.current
    val adaptive = LocalAdaptiveSpec.current
    var inGame by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val enterCounts = remember { mutableStateListOf(1, 0, 0, 0) }
    var lastTargetPage by remember { mutableIntStateOf(0) }
    val appContext = LocalContext.current

    LaunchedEffect(Unit) {
        if (PlatformUpdater.isSupported) {
            AppUpdateState.check(
                context = appContext,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME,
                isZh = state.settings.language == AppLanguage.ZH,
                silent = true
            )
        }
    }

    LaunchedEffect(pagerState.targetPage) {
        val target = pagerState.targetPage
        if (target != lastTargetPage) {
            lastTargetPage = target
            enterCounts[target] = enterCounts[target] + 1
        }
    }

    val scrollToTab: (Int) -> Unit = { target ->
        scope.launch { pagerState.animateSilkyToPage(target) }
    }

    BackHandler(enabled = !inGame && pagerState.currentPage != 0) {
        scrollToTab(0)
    }

    AnimatedContent(
        targetState = inGame,
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
            } else {
                (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 4 } + fadeOut())
            }
        },
        label = "rootNav"
    ) { playing ->
        if (playing) {
            GameScreen(
                state = state,
                viewModel = viewModel,
                onBack = {
                    viewModel.refreshMetaState()
                    inGame = false
                }
            )
        } else {
            val pagerPosition = pagerState.continuousPosition()
            val pagerContent: @Composable (Modifier) -> Unit = { mod ->
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 3,
                    modifier = mod
                ) { page ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pagerDepthTransition(pagerState, page)
                    ) {
                        when (page) {
                            0 -> HomeScreen(
                                state = state,
                                viewModel = viewModel,
                                enterKey = enterCounts[0],
                                onStartGame = { spec, diff, daily ->
                                    viewModel.startNewGame(spec, diff, daily)
                                    inGame = true
                                },
                                onResumeGame = {
                                    if (viewModel.resumeSavedGame()) inGame = true
                                },
                                onOpenDaily = { scrollToTab(1) }
                            )
                            1 -> ChallengeCenterScreen(
                                state = state,
                                enterKey = enterCounts[1],
                                onStartChallenge = { mode ->
                                    viewModel.startChallenge(mode)
                                    inGame = true
                                }
                            )
                            2 -> StatsScreen(
                                state = state,
                                viewModel = viewModel,
                                enterKey = enterCounts[2]
                            )
                            3 -> StudioSettingsScreen(
                                state = state,
                                viewModel = viewModel,
                                enterKey = enterCounts[3]
                            )
                        }
                    }
                }
            }

            if (adaptive.isDualPane) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.background)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    FloatingCapsuleNavRail(
                        pagerPosition = pagerPosition,
                        onSelectTab = scrollToTab
                    )
                    pagerContent(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Scaffold(
                    containerColor = palette.background,
                    bottomBar = {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            FloatingCapsuleNavBar(
                                pagerPosition = pagerPosition,
                                onSelectTab = scrollToTab,
                                modifier = Modifier.widthIn(max = 520.dp)
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        pagerContent(Modifier.fillMaxSize())
                    }
                }
            }
        }
    }

    StartupUpdateDialogHost(visible = !inGame)
}

@Composable
private fun FloatingCapsuleNavBar(
    pagerPosition: Float,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val tabs = listOf(
        s.navHome to Icons.Rounded.GridOn,
        s.navChallenge to Icons.Rounded.EmojiEvents,
        s.navStats to Icons.Rounded.BarChart,
        s.navSettings to Icons.Rounded.Tune
    )
    val nearestTab = pagerPosition.roundToInt().coerceIn(0, tabs.lastIndex)
    val travelFrac = abs(pagerPosition - nearestTab) * 2f
    val stretchFactor = sin(travelFrac * PI / 2.0).toFloat().coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.surface,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.boardBorder.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                val slotWidth = maxWidth / tabs.size

                Box(
                    modifier = Modifier
                        .width(slotWidth)
                        .height(50.dp)
                        .graphicsLayer {
                            translationX = slotWidth.toPx() * pagerPosition
                            scaleX = 1f + 0.14f * stretchFactor
                            scaleY = 1f - 0.06f * stretchFactor
                        }
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.accentSoft)
                        .border(1.dp, palette.accent.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { idx, (label, icon) ->
                        val closeness = (1f - abs(pagerPosition - idx)).coerceIn(0f, 1f)
                        val tint = lerp(palette.secondaryText, palette.accent, closeness)
                        val iconScale = 0.94f + 0.16f * closeness
                        val selected = nearestTab == idx

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelectTab(idx) }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                        translationY = -1.5.dp.toPx() * closeness
                                    }
                            )
                            Text(
                                text = label,
                                color = tint,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingCapsuleNavRail(
    pagerPosition: Float,
    onSelectTab: (Int) -> Unit
) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val tabs = listOf(
        s.navHome to Icons.Rounded.GridOn,
        s.navChallenge to Icons.Rounded.EmojiEvents,
        s.navStats to Icons.Rounded.BarChart,
        s.navSettings to Icons.Rounded.Tune
    )
    val nearestTab = pagerPosition.roundToInt().coerceIn(0, tabs.lastIndex)
    val travelFrac = abs(pagerPosition - nearestTab) * 2f
    val stretchFactor = sin(travelFrac * PI / 2.0).toFloat().coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.surface,
            shadowElevation = 10.dp,
            modifier = Modifier
                .width(74.dp)
                .border(1.dp, palette.boardBorder.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp)
            ) {
                val slotHeight = 62.dp

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(slotHeight)
                        .graphicsLayer {
                            translationY = slotHeight.toPx() * pagerPosition
                            scaleY = 1f + 0.14f * stretchFactor
                            scaleX = 1f - 0.06f * stretchFactor
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.accentSoft)
                        .border(1.dp, palette.accent.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    tabs.forEachIndexed { idx, (label, icon) ->
                        val closeness = (1f - abs(pagerPosition - idx)).coerceIn(0f, 1f)
                        val tint = lerp(palette.secondaryText, palette.accent, closeness)
                        val iconScale = 0.94f + 0.16f * closeness
                        val selected = nearestTab == idx

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(slotHeight)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelectTab(idx) }
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Text(
                                text = label,
                                color = tint,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
