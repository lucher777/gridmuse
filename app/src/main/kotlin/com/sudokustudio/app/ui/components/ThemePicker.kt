package com.sudokustudio.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
    SudokuThemeId.OBSIDIAN_GOLD -> if (isZh) "深邃静谧" else "Dark Gold"
}

/**
 * Apple-style tactile skin specimen card showing a miniature 3x3 Sudoku grid preview
 * with authentic digits, highlight cells, pencil marks, and theme color DNA beads.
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
        targetValue = when {
            pressed -> 0.96f
            selected -> 1.0f
            else -> 0.99f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "swatchScale"
    )
    val elevation by animateDpAsState(
        targetValue = if (selected) 7.dp else 1.5.dp,
        animationSpec = tween(220),
        label = "swatchElev"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) p.accent else p.boardBorder.copy(alpha = 0.50f),
        animationSpec = tween(200),
        label = "swatchBorder"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = p.surface,
        shadowElevation = elevation,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = if (selected) 2.2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top interactive miniature board showcase stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                p.background,
                                p.surfaceElevated.copy(alpha = 0.95f)
                            )
                        )
                    )
                    .padding(horizontal = 11.dp, vertical = 8.dp)
            ) {
                // Soft ambient accent aura behind the mini board
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(p.accent.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(size.width * 0.28f, size.height * 0.5f),
                            radius = size.width * 0.55f
                        ),
                        radius = size.width * 0.55f,
                        center = Offset(size.width * 0.28f, size.height * 0.5f)
                    )
                }

                // Miniature 3x3 realistic grid preview
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(58.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(p.boardCard)
                        .border(1.2.dp, p.boxBorder.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        for (r in 0 until 3) {
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                for (c in 0 until 3) {
                                    val isCenter = r == 1 && c == 1
                                    val isPeer = !isCenter && (r == 1 || c == 1)
                                    val cellBg = when {
                                        isCenter -> p.cellSelected
                                        isPeer -> p.cellPeer
                                        else -> Color.Transparent
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .background(cellBg)
                                            .then(
                                                if (isCenter) {
                                                    Modifier.border(1.2.dp, p.accent.copy(alpha = 0.85f))
                                                } else {
                                                    Modifier.border(0.4.dp, p.cellBorder.copy(alpha = 0.85f))
                                                }
                                            )
                                    ) {
                                        when {
                                            r == 0 && c == 0 -> Text(
                                                text = "5",
                                                color = p.givenText,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                lineHeight = 10.sp
                                            )
                                            isCenter -> Text(
                                                text = "8",
                                                color = p.inputText,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                lineHeight = 10.sp
                                            )
                                            r == 0 && c == 2 -> Text(
                                                text = "14",
                                                color = p.noteText,
                                                fontSize = 6.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                lineHeight = 7.sp
                                            )
                                            r == 2 && c == 1 -> Text(
                                                text = "3",
                                                color = p.givenText,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 10.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Right column: selection badge at top, 3-dot palette DNA strip at bottom
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .height(58.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (selected) p.accent else p.surface.copy(alpha = 0.90f))
                            .border(
                                width = 1.dp,
                                color = if (selected) p.accent else p.boardBorder.copy(alpha = 0.6f),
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
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    // 3 clean color DNA swatches aligned flush right
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ColorDnaDot(p.boardCard, ring = p.boardBorder)
                        ColorDnaDot(p.accent, ring = p.surface)
                        ColorDnaDot(p.inputText, ring = p.surface)
                    }
                }
            }

            HorizontalDivider(color = p.boardBorder.copy(alpha = 0.25f))

            // Clean typography footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.surface)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = themeId.localizedName(s),
                        color = p.givenText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selected) "${s.themeActive} · ${themeId.moodTag(isZh)}" else themeId.moodTag(isZh),
                        color = if (selected) p.accent else p.secondaryText,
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

@Composable
private fun ColorDnaDot(
    fill: Color,
    ring: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(fill)
            .border(1.dp, ring.copy(alpha = 0.85f), CircleShape)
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
                        // Mini 2x2 board specimen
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
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxSize()
                                    )
                                }
                                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxSize()
                                    )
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
