package com.sudokustudio.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HighlightAlt
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudokustudio.app.ui.components.SoundStyleSelectorRow
import com.sudokustudio.app.ui.game.GameUiState
import com.sudokustudio.app.ui.game.GameViewModel
import com.sudokustudio.app.ui.theme.AppLanguage
import com.sudokustudio.app.ui.theme.LocalAdaptiveSpec
import com.sudokustudio.app.ui.theme.LocalStrings
import com.sudokustudio.app.ui.theme.LocalSudokuPalette
import com.sudokustudio.app.ui.theme.SudokuThemeId
import com.sudokustudio.app.ui.theme.localizedName
import com.sudokustudio.app.ui.theme.localizedSummary
import com.sudokustudio.app.ui.theme.localizedTip
import com.sudokustudio.app.ui.theme.paletteFor
import com.sudokustudio.app.update.InAppUpdateCard
import com.sudokustudio.app.update.PlatformUpdater
import com.sudokustudio.core.sudoku.TechniqueType
import kotlinx.coroutines.launch

@Composable
fun StudioSettingsScreen(
    state: GameUiState,
    viewModel: GameViewModel,
    enterKey: Int = 1
) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val adaptive = LocalAdaptiveSpec.current
    val subPagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val langAnim by animateFloatAsState(
        targetValue = state.settings.language.ordinal.toFloat(),
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
        label = "langSwitch"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .then(if (adaptive.isDualPane) Modifier.fillMaxSize() else Modifier.widthIn(max = 680.dp).fillMaxHeight())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Liquid Language Switcher (中文 | EN)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = s.settingsTitle,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.givenText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = s.settingsSubtitle,
                        fontSize = 12.sp,
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                LiquidCapsuleTabBar(
                    labels = AppLanguage.entries.map { it.shortLabel },
                    pagerPosition = langAnim,
                    onSelect = { idx -> viewModel.setLanguage(AppLanguage.entries[idx]) },
                    selectedTextColor = palette.onAccent,
                    pillHeight = 30.dp,
                    fontSize = 12.sp,
                    outerCorner = 13.dp,
                    pillCorner = 10.dp,
                    modifier = Modifier.width(106.dp)
                )
            }

            // Segmented Capsule Switcher (Continuous Liquid Capsule)
            LiquidCapsuleTabBar(
                labels = listOf(s.tabAppearance, s.tabTechniques, s.tabAbout),
                pagerPosition = subPagerState.continuousPosition(),
                onSelect = { idx -> scope.launch { subPagerState.animateSilkyToPage(idx) } },
                selectedTextColor = palette.onAccent
            )

            HorizontalPager(
                state = subPagerState,
                beyondViewportPageCount = 2,
                pageSpacing = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pagerDepthTransition(subPagerState, page)
                ) {
                    when (page) {
                        0 -> AppearanceAndPrefsTab(state = state, viewModel = viewModel, enterKey = enterKey)
                        1 -> TechniqueAtlasTab(enterKey = enterKey)
                        else -> AboutAppTab(enterKey = enterKey)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceAndPrefsTab(
    state: GameUiState,
    viewModel: GameViewModel,
    enterKey: Int
) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val adaptive = LocalAdaptiveSpec.current
    val settings = state.settings

    val themesSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = s.themeSectionTitle,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.secondaryText,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            val themes = SudokuThemeId.entries
            for (r in 0 until 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (c in 0 until 2) {
                        val idx = r * 2 + c
                        val theme = themes[idx]
                        AnimatedDeckCard(
                            index = idx,
                            playKey = enterKey,
                            modifier = Modifier.weight(1f)
                        ) {
                            ThemeSwatchCard(
                                themeId = theme,
                                selected = settings.themeId == theme,
                                onClick = { viewModel.setTheme(theme) }
                            )
                        }
                    }
                }
            }
        }
    }

    val audioSection: @Composable () -> Unit = {
        AnimatedDeckCard(index = 4, playKey = enterKey) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                shadowElevation = 1.5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.boardBorder.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (settings.soundEnabled) palette.accentSoft else palette.surfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = if (settings.soundEnabled) palette.accent else palette.secondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = s.toggleSoundTitle,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.givenText
                                )
                                Text(
                                    text = s.toggleSoundSub,
                                    fontSize = 11.sp,
                                    color = palette.secondaryText
                                )
                            }
                        }
                        Switch(
                            checked = settings.soundEnabled,
                            onCheckedChange = { checked ->
                                viewModel.updateSettings { it.copy(soundEnabled = checked) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }
                    HorizontalDivider(color = palette.boardBorder.copy(alpha = 0.25f))
                    SoundStyleSelectorRow(
                        selectedStyle = settings.soundStyle,
                        soundEnabled = settings.soundEnabled,
                        onSelect = { viewModel.setSoundStyle(it) }
                    )
                }
            }
        }
    }

    val controlsSection: @Composable (Modifier) -> Unit = { mod ->
        val gameplayItems = listOf(
            PrefToggleSpec(Icons.Rounded.Vibration, s.toggleHapticsTitle, s.toggleHapticsSub, settings.hapticsEnabled) {
                viewModel.updateSettings { it.copy(hapticsEnabled = !it.hapticsEnabled) }
            },
            PrefToggleSpec(Icons.Rounded.Bolt, s.toggleFastTitle, s.toggleFastSub, settings.fastInputMode) {
                viewModel.updateSettings { it.copy(fastInputMode = !it.fastInputMode) }
            },
            PrefToggleSpec(
                Icons.Rounded.Schedule,
                if (s.language == AppLanguage.ZH) "显示计时器" else "Show Timer",
                if (s.language == AppLanguage.ZH) "对局顶部显示实时用时" else "Display live clock during play",
                settings.showTimer
            ) {
                viewModel.updateSettings { it.copy(showTimer = !it.showTimer) }
            }
        )
        val boardItems = listOf(
            PrefToggleSpec(Icons.Rounded.AutoFixHigh, s.toggleAutoClearTitle, s.toggleAutoClearSub, settings.autoClearNotes) {
                viewModel.updateSettings { it.copy(autoClearNotes = !it.autoClearNotes) }
            },
            PrefToggleSpec(Icons.Rounded.GridView, s.togglePeersTitle, s.togglePeersSub, settings.highlightPeers) {
                viewModel.updateSettings { it.copy(highlightPeers = !it.highlightPeers) }
            },
            PrefToggleSpec(Icons.Rounded.FilterNone, s.toggleSameDigitsTitle, s.toggleSameDigitsSub, settings.highlightSameDigits) {
                viewModel.updateSettings { it.copy(highlightSameDigits = !it.highlightSameDigits) }
            },
            PrefToggleSpec(Icons.Rounded.HighlightAlt, s.toggleSameNotesTitle, s.toggleSameNotesSub, settings.highlightSameNotes) {
                viewModel.updateSettings { it.copy(highlightSameNotes = !it.highlightSameNotes) }
            },
            PrefToggleSpec(Icons.Rounded.VisibilityOff, s.toggleHideDoneTitle, s.toggleHideDoneSub, settings.hideCompletedDigits) {
                viewModel.updateSettings { it.copy(hideCompletedDigits = !it.hideCompletedDigits) }
            }
        )

        Column(
            modifier = mod,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedDeckCard(index = 5, playKey = enterKey) {
                SettingsGroupCard(
                    header = if (s.language == AppLanguage.ZH) "操作与反馈" else "Gameplay & Haptics",
                    items = gameplayItems
                )
            }
            AnimatedDeckCard(index = 6, playKey = enterKey) {
                SettingsGroupCard(
                    header = s.controlsSectionTitle,
                    items = boardItems
                )
            }
        }
    }

    if (adaptive.isDualPane) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.92f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                themesSection()
                audioSection()
            }
            controlsSection(
                Modifier
                    .weight(1.08f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 14.dp)
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            themesSection()
            audioSection()
            controlsSection(Modifier.fillMaxWidth())
        }
    }
}

private data class PrefToggleSpec(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val enabled: Boolean,
    val onToggle: () -> Unit
)

@Composable
private fun ThemeSwatchCard(
    themeId: SudokuThemeId,
    selected: Boolean,
    onClick: () -> Unit
) {
    val p = remember(themeId) { paletteFor(themeId) }
    val s = LocalStrings.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "swatchScale"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = p.background,
        shadowElevation = if (selected) 6.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) p.accent else p.boardBorder.copy(alpha = 0.6f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(p.boardCard)
                    .border(1.dp, p.boxBorder.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    .padding(4.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cell = size.width / 3f
                    for (r in 0 until 3) {
                        for (c in 0 until 3) {
                            val cellColor = when {
                                r == 1 && c == 1 -> p.cellSelected
                                r == 1 || c == 1 -> p.cellPeer
                                else -> p.surfaceElevated.copy(alpha = 0.55f)
                            }
                            drawRoundRect(
                                color = cellColor,
                                topLeft = Offset(c * cell + 1.5f, r * cell + 1.5f),
                                size = Size(cell - 3f, cell - 3f),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }
                    drawCircle(
                        color = p.accent,
                        radius = cell * 0.22f,
                        center = Offset(cell * 1.5f, cell * 1.5f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = themeId.localizedName(s),
                    color = p.givenText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = when {
                            selected -> s.themeActive
                            themeId.isDark -> s.themeDarkTag
                            else -> s.themeTapApply
                        },
                        color = if (selected) p.accent else p.secondaryText,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    header: String,
    items: List<PrefToggleSpec>
) {
    val palette = LocalSudokuPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = header,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = palette.secondaryText,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            shadowElevation = 1.5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.boardBorder.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { idx, spec ->
                    PrefToggleRow(spec = spec)
                    if (idx < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 58.dp, end = 14.dp),
                            color = palette.boardBorder.copy(alpha = 0.25f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefToggleRow(spec: PrefToggleSpec) {
    val palette = LocalSudokuPalette.current
    val badgeColor by animateColorAsState(
        targetValue = if (spec.enabled) palette.accentSoft else palette.surfaceElevated,
        animationSpec = tween(180),
        label = "prefBadge"
    )
    val iconTint by animateColorAsState(
        targetValue = if (spec.enabled) palette.accent else palette.secondaryText,
        animationSpec = tween(180),
        label = "prefTint"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = spec.onToggle)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = spec.icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = spec.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.givenText
            )
            Text(
                text = spec.subtitle,
                fontSize = 11.5.sp,
                color = palette.secondaryText,
                lineHeight = 15.sp
            )
        }
        Switch(
            checked = spec.enabled,
            onCheckedChange = { spec.onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent
            )
        )
    }
}

@Composable
private fun TechniqueAtlasTab(enterKey: Int) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val adaptive = LocalAdaptiveSpec.current
    var expanded by remember { mutableStateOf<TechniqueType?>(TechniqueType.HIDDEN_SINGLE) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (adaptive.isDualPane) 2 else 1),
        contentPadding = PaddingValues(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(TechniqueType.entries) { index, tech ->
            val isOpen = expanded == tech
            AnimatedDeckCard(index = index, playKey = enterKey) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            1.dp,
                            if (isOpen) palette.accent.copy(alpha = 0.35f) else palette.boardBorder.copy(alpha = 0.35f),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable { expanded = if (isOpen) null else tech }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = tech.localizedName(s),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = palette.givenText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${s.techLevelPrefix} ${"★".repeat(tech.level)}",
                                        fontSize = 11.sp,
                                        color = palette.accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isOpen) palette.accentSoft else palette.surfaceElevated
                            ) {
                                Text(
                                    text = if (isOpen) s.collapse else s.expand,
                                    color = if (isOpen) palette.accent else palette.secondaryText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        AnimatedVisibility(visible = isOpen) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(tech.localizedSummary(s), color = palette.givenText, fontSize = 13.sp, lineHeight = 19.sp)
                                Text(
                                    text = tech.localizedTip(s),
                                    color = palette.secondaryText,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutAppTab(enterKey: Int) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val adaptive = LocalAdaptiveSpec.current
    val context = LocalContext.current

    val versionName = remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        }.getOrDefault("1.0.0")
    }

    val copyEmail: (Boolean) -> Unit = { fallbackNoMail ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("support_email", s.aboutContactEmail))
        Toast.makeText(
            context,
            if (fallbackNoMail) s.aboutNoMailToast else s.aboutCopiedToast,
            Toast.LENGTH_SHORT
        ).show()
    }

    val brandHeroSection: @Composable () -> Unit = {
        AnimatedDeckCard(index = 0, playKey = enterKey) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                palette.accent,
                                palette.accent.copy(alpha = 0.80f),
                                palette.accent.copy(red = (palette.accent.red * 0.78f).coerceIn(0f, 1f))
                            )
                        )
                    )
            ) {
                // Decorative 3x3 grid artwork matching launcher emblem
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cell = size.height * 0.23f
                    val left = size.width - cell * 3.4f
                    val top = (size.height - cell * 3f) / 2f
                    for (r in 0 until 3) {
                        for (c in 0 until 3) {
                            drawRoundRect(
                                color = Color.White.copy(alpha = if (r == 1 && c == 1) 0.28f else 0.10f),
                                topLeft = Offset(left + c * cell, top + r * cell),
                                size = Size(cell - 5f, cell - 5f),
                                cornerRadius = CornerRadius(7f, 7f)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = s.appTitle,
                                color = palette.onAccent,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = s.appSubtitle,
                                color = palette.onAccent.copy(alpha = 0.82f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.22f)
                        ) {
                            val flavorTag = if (PlatformUpdater.isSupported) {
                                if (s.language == AppLanguage.ZH) " · 直装版" else " · Direct"
                            } else {
                                if (s.language == AppLanguage.ZH) " · 纯净版" else " · Store"
                            }
                            Text(
                                text = s.aboutVersionFormat(versionName) + flavorTag,
                                color = palette.onAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = s.aboutTagline,
                        color = palette.onAccent.copy(alpha = 0.94f),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }

    val privacySection: @Composable () -> Unit = {
        AnimatedDeckCard(index = 1, playKey = enterKey) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.success.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.success.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = palette.success,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = s.aboutPrivacyTitle,
                            color = palette.givenText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val privacyBody = if (PlatformUpdater.isSupported) {
                            if (s.language == AppLanguage.ZH) {
                                "所有对局、进度与战绩仅保存在设备本地，无广告、无任何第三方统计追踪。本直装版仅在检查或下载软件更新时连接官方更新服务。"
                            } else {
                                "All saves and stats stay strictly on your device with zero ads or trackers. Network access is used solely when checking or downloading official updates."
                            }
                        } else {
                            s.aboutPrivacyBody
                        }
                        Text(
                            text = privacyBody,
                            color = palette.secondaryText,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }
    }

    val contactSection: @Composable () -> Unit = {
        AnimatedDeckCard(index = 2, playKey = enterKey) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surface,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.boardBorder.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        text = s.aboutContactTitle,
                        color = palette.givenText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Column {
                            Text(s.aboutContactEmailLabel, fontSize = 10.sp, color = palette.secondaryText)
                            Text(
                                text = s.aboutContactEmail,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.givenText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(s.aboutContactSite)))
                                }
                            }
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(17.dp)
                            )
                            Column {
                                Text(s.aboutContactSiteLabel, fontSize = 10.sp, color = palette.secondaryText)
                                Text(
                                    text = if (s.language == AppLanguage.ZH) "前往查看使用说明与隐私条款" else "Open Guide & Privacy Policy",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accent
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { copyEmail(false) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("  ${s.aboutCopyBtn}", fontSize = 12.sp, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:${s.aboutContactEmail}")
                                    putExtra(Intent.EXTRA_SUBJECT, "${s.appTitle} v$versionName Feedback")
                                }
                                runCatching { context.startActivity(intent) }
                                    .onFailure { copyEmail(true) }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("  ${s.aboutEmailBtn}", fontSize = 12.sp, maxLines = 1)
                        }
                    }

                    Text(
                        text = s.aboutContactNote,
                        fontSize = 10.sp,
                        color = palette.secondaryText,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }

    if (adaptive.isDualPane) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                brandHeroSection()
                InAppUpdateCard()
                privacySection()
            }
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                contactSection()
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            brandHeroSection()
            InAppUpdateCard()
            privacySection()
            contactSection()
        }
    }
}
