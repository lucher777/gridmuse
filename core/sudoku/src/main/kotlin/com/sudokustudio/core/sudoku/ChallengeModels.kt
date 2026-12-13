package com.sudokustudio.core.sudoku

enum class ChallengeMode(
    val title: String,
    val badge: String,
    val timeLimitSeconds: Int? = null,
    val overrideMistakeLimit: Int? = null
) {
    STANDARD("自由练习", "经典", null, null),
    DAILY_PEAK("每日巅峰", "每日", null, 3),
    SPEED_BLITZ("限时极速", "3分钟", 180, 3),
    ONE_LIFE("一命零失误", "零容错", null, 1),
    CLUE_17("17数极限", "17线索", null, 3),
    RANK_TRIAL("段位试炼", "晋级", null, 3)
}

enum class RankTier(val title: String, val requiredWins: Int, val difficulty: Difficulty) {
    ROOKIE("数独新秀", 0, Difficulty.EASY),
    STAR("数独之星", 2, Difficulty.MEDIUM),
    PRODIGY("数独奇才", 5, Difficulty.HARD),
    MASTER("数独大师", 9, Difficulty.EXPERT),
    GRANDMASTER("数独宗师", 14, Difficulty.MASTER);

    companion object {
        fun forWins(wins: Int): RankTier =
            entries.lastOrNull { wins >= it.requiredWins } ?: ROOKIE
    }
}
