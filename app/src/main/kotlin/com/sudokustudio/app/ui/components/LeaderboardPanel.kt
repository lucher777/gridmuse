package com.sudokustudio.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
        // Profile join / nickname card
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp)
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
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.leaderboardNickname,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.givenText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isZh) "胜局与最佳用时自动同步" else "Wins & best times sync automatically",
                                fontSize = 11.sp,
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
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text(if (isZh) " 改名" else " Rename", fontSize = 12.sp)
                            }
                            TextButton(
                                onClick = {
                                    viewModel.saveLeaderboardProfile(settings.leaderboardNickname, join = false)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isZh) "退出榜单" else "Leave",
                                    fontSize = 12.sp,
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
                        fontSize = 12.sp,
                        color = palette.secondaryText,
                        lineHeight = 17.sp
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

        // Leaderboard entries card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            shadowElevation = 1.5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.boardBorder.copy(alpha = 0.32f), RoundedCornerShape(18.dp))
        ) {
            when {
                state.leaderboardLoading && state.leaderboardSnapshot == null -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = palette.accent, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    }
                }
                state.leaderboardError != null -> {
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
                else -> {
                    val entries = state.leaderboardSnapshot?.entries.orEmpty()
                    if (entries.isEmpty()) {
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
                    } else {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (entry in entries) {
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

@Composable
private fun LeaderboardEntryRow(
    entry: LeaderboardEntry,
    category: LeaderboardCategory,
    isZh: Boolean
) {
    val palette = LocalSudokuPalette.current
    val badgeColor = when (entry.rank) {
        1 -> Color(0xFFF59E0B)
        2 -> Color(0xFF94A3B8)
        3 -> Color(0xFFD97706)
        else -> palette.surfaceElevated
    }
    val badgeTextColor = if (entry.rank <= 3) Color.White else palette.secondaryText

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (entry.isMe) palette.accentSoft else Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(badgeColor)
        ) {
            Text(
                text = entry.rank.toString(),
                color = badgeTextColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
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

        val scoreText = when (category) {
            LeaderboardCategory.WINS -> if (isZh) "${entry.primaryValue} 胜" else "${entry.primaryValue}"
            LeaderboardCategory.STREAK -> if (isZh) "${entry.primaryValue} 连胜" else "${entry.primaryValue} streak"
            LeaderboardCategory.SPEED_MEDIUM,
            LeaderboardCategory.SPEED_HARD,
            LeaderboardCategory.SPEED_MASTER -> {
                val sec = entry.primaryValue.coerceAtLeast(0)
                String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60)
            }
        }
        Text(
            text = scoreText,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (entry.rank == 1 || entry.isMe) palette.accent else palette.givenText
        )
    }
}
