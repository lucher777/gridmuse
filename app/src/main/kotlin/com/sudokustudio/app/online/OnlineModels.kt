package com.sudokustudio.app.online

enum class LeaderboardCategory(
    val apiKey: String,
    val zhLabel: String,
    val enLabel: String
) {
    WINS("wins", "总胜局", "Total Wins"),
    STREAK("streak", "最佳连胜", "Best Streak"),
    SPEED_MEDIUM("speed_medium", "中等极速", "Medium Speed"),
    SPEED_HARD("speed_hard", "困难极速", "Hard Speed"),
    SPEED_MASTER("speed_master", "宗师极速", "Master Speed")
}

data class LeaderboardEntry(
    val rank: Int,
    val nickname: String,
    val isMe: Boolean,
    val totalWins: Int,
    val flawlessWins: Int,
    val bestStreak: Int,
    val primaryValue: Int
)

data class LeaderboardSnapshot(
    val category: LeaderboardCategory,
    val totalPlayers: Int,
    val entries: List<LeaderboardEntry>,
    val myEntry: LeaderboardEntry?
)

sealed interface ProfileSaveResult {
    data class Success(val optedIn: Boolean, val nickname: String) : ProfileSaveResult
    data class Error(val isNameTaken: Boolean, val message: String) : ProfileSaveResult
}

data class LeaderboardAggregatePayload(
    val totalWins: Int,
    val flawlessWins: Int,
    val bestStreak: Int,
    val bestEasySec: Int?,
    val bestMediumSec: Int?,
    val bestHardSec: Int?,
    val bestMasterSec: Int?
)
