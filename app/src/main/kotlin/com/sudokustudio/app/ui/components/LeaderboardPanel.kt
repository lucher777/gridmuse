package com.sudokustudio.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudokustudio.app.online.LeaderboardCategory
import com.sudokustudio.app.online.LeaderboardEntry
import com.sudokustudio.app.ui.game.GameUiState
import com.sudokustudio.app.ui.game.GameViewModel
import com.sudokustudio.app.ui.theme.AppLanguage
import com.sudokustudio.app.ui.theme.LocalStrings
import com.sudokustudio.app.ui.theme.LocalSudokuPalette
import java.util.Locale

private val GoldCrown = Color(0xFFF59E0B)
private val GoldCrownLight = Color(0xFFFDE047)
private val SilverCrown = Color(0xFF94A3B8)
private val SilverCrownLight = Color(0xFFE2E8F0)
private val BronzeCrown = Color(0xFFCD7F32)
private val BronzeCrownLight = Color(0xFFFDBA74)

@Composable
fun LeaderboardPanel(
    state: GameUiState,
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val palette = LocalSudokuPalette.current
    val s = LocalStrings.current
    val isZh = s.language == AppLanguage.ZH
    val settings = state.settings

    var isEditing by rememberSaveable { mutableStateOf(false) }
    var draftName by rememberSaveable(settings.leaderboardNickname) {
        mutableStateOf(settings.leaderboardNickname)
    }

    LaunchedEffect(Unit) {
        if (state.leaderboardSnapshot == null && !state.leaderboardLoading) {
            viewModel.loadLeaderboard(state.leaderboardCategory)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Compact Profile join / nickname card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.boardBorder.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(palette.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (isZh) "全球排行榜" else "Global Leaderboard",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.givenText
                            )
                            val countText = state.leaderboardSnapshot?.let {
                                if (isZh) "${it.totalPlayers} 位玩家已上榜" else "${it.totalPlayers} ranked players"
                            } ?: if (isZh) "仅统计选择加入的玩家" else "Opt-in players only"
                            Text(
                                text = countText,
                                fontSize = 11.sp,
                                color = palette.secondaryText
                            )
                        }
                    }

                    state.leaderboardSnapshot?.myEntry?.let { mine ->
                        if (settings.leaderboardOptIn) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.accentSoft
                            ) {
                                Text(
                                    text = if (isZh) "第 #${mine.rank} 名" else "Rank #${mine.rank}",
                                    color = palette.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (settings.leaderboardOptIn && settings.leaderboardNickname.isNotBlank() && !isEditing) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surfaceElevated.copy(alpha = 0.68f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.leaderboardNickname,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.givenText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isZh) "胜局与最佳用时自动同步" else "Wins & best times sync automatically",
                                fontSize = 10.5.sp,
                                color = palette.secondaryText
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    draftName = settings.leaderboardNickname
                                    viewModel.clearLeaderboardProfileError()
                                    isEditing = true
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                                Text(if (isZh) " 改名" else " Rename", fontSize = 11.5.sp)
                            }
                            TextButton(
                                onClick = {
                                    viewModel.saveLeaderboardProfile(settings.leaderboardNickname, join = false)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isZh) "退出" else "Leave",
                                    fontSize = 11.5.sp,
                                    color = palette.secondaryText
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = if (isZh) {
                            "输入唯一玩家名称（2-16 个字符，不可与已有玩家重复）即可加入排行榜。"
                        } else {
                            "Enter a unique name (2-16 chars) to join the global leaderboard."
                        },
                        fontSize = 11.5.sp,
                        color = palette.secondaryText,
                        lineHeight = 16.sp
                    )

                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { next ->
                            if (next.length <= 16) {
                                draftName = next
                                if (state.leaderboardProfileError != null) {
                                    viewModel.clearLeaderboardProfileError()
                                }
                            }
                        },
                        singleLine = true,
                        label = {
                            Text(
                                text = if (isZh) "玩家名称（不可重复）" else "Unique Player Name",
                                fontSize = 12.sp
                            )
                        },
                        isError = state.leaderboardProfileError != null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.boardBorder,
                            focusedTextColor = palette.givenText,
                            unfocusedTextColor = palette.givenText,
                            cursorColor = palette.accent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    state.leaderboardProfileError?.let { errMsg ->
                        Text(
                            text = errMsg,
                            color = palette.errorText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isEditing) {
                            TextButton(
                                onClick = {
                                    viewModel.clearLeaderboardProfileError()
                                    isEditing = false
                                }
                            ) {
                                Text(s.cancel)
                            }
                        }
                        Button(
                            onClick = {
                                viewModel.saveLeaderboardProfile(draftName, join = true) {
                                    isEditing = false
                                }
                            },
                            enabled = !state.leaderboardSaving,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            if (state.leaderboardSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.onAccent
                                )
                            } else {
                                Text(
                                    text = if (isEditing) {
                                        if (isZh) "保存新名称" else "Save Name"
                                    } else {
                                        if (isZh) "加入排行榜" else "Join Leaderboard"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category pills + refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (cat in LeaderboardCategory.entries) {
                    val active = cat == state.leaderboardCategory
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) palette.accent else palette.surface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .border(
                                1.dp,
                                if (active) palette.accent else palette.boardBorder.copy(alpha = 0.45f),
                                RoundedCornerShape(999.dp)
                            )
                            .clickable { viewModel.loadLeaderboard(cat) }
                    ) {
                        Text(
                            text = if (isZh) cat.zhLabel else cat.enLabel,
                            color = if (active) palette.onAccent else palette.givenText,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = { viewModel.loadLeaderboard(state.leaderboardCategory) },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Content: Podium for Top 3 + sleek list for #4..#50
        when {
            state.leaderboardLoading && state.leaderboardSnapshot == null -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = palette.accent, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    }
                }
            }
            state.leaderboardError != null -> {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(state.leaderboardError, color = palette.errorText, fontSize = 12.sp)
                        TextButton(onClick = { viewModel.loadLeaderboard(state.leaderboardCategory) }) {
                            Text(if (isZh) "重试" else "Retry")
                        }
                    }
                }
            }
            else -> {
                val entries = state.leaderboardSnapshot?.entries.orEmpty()
                if (entries.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isZh) "暂无上榜记录，完成一局后抢占榜首！" else "No entries yet. Complete a puzzle to claim #1!",
                                color = palette.secondaryText,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                } else {
                    val podiumEntries = entries.take(3)
                    PodiumStage(
                        podium = podiumEntries,
                        category = state.leaderboardCategory,
                        isZh = isZh
                    )

                    val rest = entries.drop(3)
                    if (rest.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surface,
                            shadowElevation = 1.5.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.boardBorder.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                rest.forEachIndexed { idx, entry ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = palette.boardBorder.copy(alpha = 0.16f),
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        )
                                    }
                                    LeaderboardEntryRow(
                                        entry = entry,
                                        category = state.leaderboardCategory,
                                        isZh = isZh
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumStage(
    podium: List<LeaderboardEntry>,
    category: LeaderboardCategory,
    isZh: Boolean
) {
    val first = podium.getOrNull(0)
    val second = podium.getOrNull(1)
    val third = podium.getOrNull(2)

    // Classic podium visual arrangement: #2 left, #1 center (elevated higher), #3 right
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        if (second != null) {
            PodiumCard(
                entry = second,
                category = category,
                isZh = isZh,
                isChampion = false,
                topOffset = 14.dp,
                modifier = Modifier.weight(1f)
            )
        }
        if (first != null) {
            PodiumCard(
                entry = first,
                category = category,
                isZh = isZh,
                isChampion = true,
                topOffset = 0.dp,
                modifier = Modifier.weight(1.08f)
            )
        }
        if (third != null) {
            PodiumCard(
                entry = third,
                category = category,
                isZh = isZh,
                isChampion = false,
                topOffset = 18.dp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PodiumCard(
    entry: LeaderboardEntry,
    category: LeaderboardCategory,
    isZh: Boolean,
    isChampion: Boolean,
    topOffset: Dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalSudokuPalette.current
    val (crownDark, crownLight, tintBg) = when (entry.rank) {
        1 -> Triple(
            GoldCrown,
            GoldCrownLight,
            if (palette.isDark) Color(0xFF2D210B) else Color(0xFFFFFBEB)
        )
        2 -> Triple(
            SilverCrown,
            SilverCrownLight,
            if (palette.isDark) Color(0xFF1E293B) else Color(0xFFF8FAFC)
        )
        else -> Triple(
            BronzeCrown,
            BronzeCrownLight,
            if (palette.isDark) Color(0xFF2A1910) else Color(0xFFFFF7ED)
        )
    }

    val scoreColor = when (entry.rank) {
        1 -> Color(0xFFD97706)
        2 -> if (palette.isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
        else -> Color(0xFFB45309)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        shadowElevation = if (isChampion) 5.dp else 2.dp,
        modifier = modifier
            .padding(top = topOffset)
            .border(
                width = if (entry.isMe || isChampion) 1.6.dp else 1.dp,
                color = if (entry.isMe) palette.accent else crownDark.copy(alpha = if (isChampion) 0.7f else 0.45f),
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(tintBg, palette.surface)
                    )
                )
                .padding(horizontal = 8.dp, vertical = if (isChampion) 12.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CrownGlyph(
                primary = crownDark,
                highlight = crownLight,
                size = if (isChampion) 26.dp else 20.dp
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (isChampion) 34.dp else 28.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(colors = listOf(crownLight, crownDark))
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
            ) {
                Text(
                    text = entry.rank.toString(),
                    color = if (entry.rank == 2) Color(0xFF1E293B) else Color.White,
                    fontSize = if (isChampion) 15.sp else 12.5.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
            ) {
                Text(
                    text = entry.nickname,
                    color = palette.givenText,
                    fontSize = if (isChampion) 13.5.sp else 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.isMe) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                    )
                }
            }

            Text(
                text = formatScore(entry.primaryValue, category, isZh),
                color = if (palette.isDark && entry.rank == 1) GoldCrownLight else scoreColor,
                fontSize = if (isChampion) 15.sp else 13.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = crownDark.copy(alpha = 0.12f)
            ) {
                Text(
                    text = if (isZh) "${entry.flawlessWins} 零失误" else "${entry.flawlessWins} flawless",
                    color = palette.secondaryText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/** Crisp custom geometric 3-peak Royal Crown vector icon. */
@Composable
private fun CrownGlyph(
    primary: Color,
    highlight: Color,
    size: Dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.74f)
            lineTo(w * 0.08f, h * 0.30f)
            lineTo(w * 0.33f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.67f, h * 0.50f)
            lineTo(w * 0.92f, h * 0.30f)
            lineTo(w * 0.86f, h * 0.74f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(colors = listOf(highlight, primary))
        )
        drawPath(
            path = path,
            color = primary,
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Crown base band
        drawRoundRect(
            color = primary,
            topLeft = Offset(w * 0.14f, h * 0.79f),
            size = Size(w * 0.72f, h * 0.13f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        // 3 jewel tips
        drawCircle(color = highlight, radius = w * 0.065f, center = Offset(w * 0.50f, h * 0.14f))
        drawCircle(color = highlight, radius = w * 0.052f, center = Offset(w * 0.08f, h * 0.27f))
        drawCircle(color = highlight, radius = w * 0.052f, center = Offset(w * 0.92f, h * 0.27f))
    }
}

@Composable
private fun LeaderboardEntryRow(
    entry: LeaderboardEntry,
    category: LeaderboardCategory,
    isZh: Boolean
) {
    val palette = LocalSudokuPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (entry.isMe) palette.accentSoft else Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (entry.isMe) palette.accent else palette.surfaceElevated)
        ) {
            Text(
                text = entry.rank.toString(),
                color = if (entry.isMe) palette.onAccent else palette.secondaryText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.nickname,
                    fontSize = 13.5.sp,
                    fontWeight = if (entry.isMe) FontWeight.ExtraBold else FontWeight.Bold,
                    color = palette.givenText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.isMe) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.accent
                    ) {
                        Text(
                            text = if (isZh) "我" else "YOU",
                            color = palette.onAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text(
                text = if (isZh) "${entry.totalWins} 胜 · ${entry.flawlessWins} 零失误" else "${entry.totalWins} wins · ${entry.flawlessWins} flawless",
                fontSize = 11.sp,
                color = palette.secondaryText
            )
        }

        Text(
            text = formatScore(entry.primaryValue, category, isZh),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (entry.isMe) palette.accent else palette.givenText
        )
    }
}

private fun formatScore(value: Int, category: LeaderboardCategory, isZh: Boolean): String = when (category) {
    LeaderboardCategory.WINS -> if (isZh) "$value 胜" else "$value"
    LeaderboardCategory.STREAK -> if (isZh) "$value 连胜" else "$value streak"
    LeaderboardCategory.SPEED_MEDIUM,
    LeaderboardCategory.SPEED_HARD,
    LeaderboardCategory.SPEED_MASTER -> {
        val sec = value.coerceAtLeast(0)
        String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60)
    }
}
