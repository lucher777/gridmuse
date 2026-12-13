package com.sudokustudio.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudokustudio.app.ui.theme.AppLanguage
import com.sudokustudio.app.ui.theme.LocalStrings
import com.sudokustudio.app.ui.theme.LocalSudokuPalette
import com.sudokustudio.app.ui.theme.SudokuThemeId
import com.sudokustudio.app.ui.theme.localizedName
import com.sudokustudio.app.ui.theme.paletteFor

private fun SudokuThemeId.moodTag(isZh: Boolean): String = when (this) {
    SudokuThemeId.MIST_BLUE -> if (isZh) "清冽纸感" else "Crisp Paper"
    SudokuThemeId.PARCHMENT -> if (isZh) "暖调护眼" else "Warm Ink"
    SudokuThemeId.MATCHA_SAGE -> if (isZh) "自然舒目" else "Soft Sage"
    SudokuThemeId.OBSIDIAN_GOLD -> if (isZh) "深邃黑金" else "Dark Gold"
}

/**
 * Compact horizontal skin specimen card (~58dp tall) featuring a mini 3x3 Sudoku swatch,
 * color DNA dots, and crisp selection state.
 */
@Composable
fun ThemeSwatchCard(
    themeId: SudokuThemeId,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = remember(themeId) { paletteFor(themeId) }
    val s = LocalStrings.current
    val isZh = s.language == AppLanguage.ZH

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "swatchScale"
    )
    val elevation by animateDpAsState(
        targetValue = if (selected) 5.dp else 1.5.dp,
        animationSpec = tween(200),
        label = "swatchElev"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) p.accent else p.boardBorder.copy(alpha = 0.50f),
        animationSpec = tween(180),
        label = "swatchBorder"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = p.surface,
        shadowElevation = elevation,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(p.background.copy(alpha = 0.55f))
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Compact 40dp miniature 3x3 specimen
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(p.boardCard)
                    .border(1.dp, p.boxBorder.copy(alpha = 0.72f), RoundedCornerShape(9.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    for (r in 0 until 3) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            for (c in 0 until 3) {
                                val isCenter = r == 1 && c == 1
                                val isPeer = !isCenter && (r == 1 || c == 1)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .background(
                                            when {
                                                isCenter -> p.cellSelected
                                                isPeer -> p.cellPeer
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            if (isCenter) Modifier.border(1.dp, p.accent)
                                            else Modifier.border(0.3.dp, p.cellBorder.copy(alpha = 0.8f))
                                        )
                                ) {
                                    when {
                                        r == 0 && c == 0 -> Text("5", color = p.givenText, fontSize = 7.sp, fontWeight = FontWeight.Bold, lineHeight = 7.sp)
                                        isCenter -> Text("8", color = p.inputText, fontSize = 7.5.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 8.sp)
                                        r == 2 && c == 2 -> Text("3", color = p.givenText, fontSize = 7.sp, fontWeight = FontWeight.Bold, lineHeight = 7.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = themeId.localizedName(s),
                    color = p.givenText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ColorDnaDot(p.accent, ring = p.surface, sizeDp = 7)
                    ColorDnaDot(p.inputText, ring = p.surface, sizeDp = 7)
                    Text(
                        text = if (selected) s.themeActive else themeId.moodTag(isZh),
                        color = if (selected) p.accent else p.secondaryText,
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (selected) p.accent else p.surface.copy(alpha = 0.9f))
                    .border(
                        width = 1.dp,
                        color = if (selected) p.accent else p.boardBorder.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = when {
                        selected -> Icons.Rounded.Check
                        themeId.isDark -> Icons.Rounded.DarkMode
                        else -> Icons.Rounded.LightMode
                    },
                    contentDescription = null,
                    tint = if (selected) p.onAccent else p.secondaryText,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

@Composable
private fun ColorDnaDot(
    fill: Color,
    ring: Color,
    sizeDp: Int = 10,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(fill)
            .border(0.8.dp, ring.copy(alpha = 0.85f), CircleShape)
    )
}

/**
 * Compact horizontal miniature skin tiles used inside the in-game quick Settings sheet.
 */
@Composable
fun CompactThemeSelectorRow(
    selectedTheme: SudokuThemeId,
    onSelect: (SudokuThemeId) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (t in SudokuThemeId.entries) {
            val p = remember(t) { paletteFor(t) }
            val selected = t == selectedTheme
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (pressed) 0.94f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "compactThemeScale"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) p.accent else p.boardBorder.copy(alpha = 0.55f),
                animationSpec = tween(180),
                label = "compactThemeBorder"
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = p.background,
                shadowElevation = if (selected) 4.dp else 1.dp,
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(RoundedCornerShape(14.dp))
                    .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                    .clickable(interactionSource = interaction, indication = null) { onSelect(t) }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    Box(modifier = Modifier.size(34.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(p.boardCard)
                                .border(1.dp, p.boxBorder.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.weight(1f).fillMaxSize().background(p.cellPeer)
                                    ) {
                                        Text("5", color = p.givenText, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Box(modifier = Modifier.weight(1f).fillMaxSize())
                                }
                                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    Box(modifier = Modifier.weight(1f).fillMaxSize())
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .background(p.cellSelected)
                                            .border(0.8.dp, p.accent)
                                    ) {
                                        Text("9", color = p.inputText, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }

                        if (selected) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 3.dp, y = (-3).dp)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(p.accent)
                                    .border(1.dp, p.surface, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = p.onAccent,
                                    modifier = Modifier.size(9.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = t.localizedName(s),
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (selected) p.givenText else palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
