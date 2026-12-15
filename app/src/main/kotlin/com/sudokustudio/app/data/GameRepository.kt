package com.sudokustudio.app.data

import android.content.Context
import com.sudokustudio.app.online.LeaderboardAggregatePayload
import com.sudokustudio.app.ui.effects.SoundStyle
import com.sudokustudio.app.ui.theme.AppLanguage
import com.sudokustudio.app.ui.theme.SudokuThemeId
import com.sudokustudio.core.sudoku.ChallengeMode
import com.sudokustudio.core.sudoku.Difficulty
import com.sudokustudio.core.sudoku.GridSpec
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import java.util.UUID

fun defaultSystemLanguage(): AppLanguage =
    if (Locale.getDefault().language.equals("zh", ignoreCase = true)) {
        AppLanguage.ZH
    } else {
        AppLanguage.EN
    }

data class UserSettings(
    val themeId: SudokuThemeId = SudokuThemeId.PARCHMENT,
    val language: AppLanguage = defaultSystemLanguage(),
    val soundEnabled: Boolean = true,
    val soundStyle: SoundStyle = SoundStyle.JUMP_BOUNCE,
    val hapticsEnabled: Boolean = true,
    val fastInputMode: Boolean = false,
    val autoClearNotes: Boolean = true,
    val highlightPeers: Boolean = true,
    val highlightSameDigits: Boolean = true,
    val highlightSameNotes: Boolean = true,
    val hideCompletedDigits: Boolean = true,
    val showTimer: Boolean = true,
    val analyticsEnabled: Boolean = true,
    val leaderboardOptIn: Boolean = false,
    val leaderboardNickname: String = ""
)

data class SavedGame(
    val spec: GridSpec,
    val difficulty: Difficulty,
    val challengeMode: ChallengeMode = ChallengeMode.STANDARD,
    val dailyDate: String?,
    val givens: IntArray,
    val solution: IntArray,
    val values: IntArray,
    val notes: IntArray,
    val mistakes: Int,
    val elapsedSeconds: Int,
    val hintsUsed: Int
)

data class DifficultyStats(
    val started: Int = 0,
    val won: Int = 0,
    val flawlessWon: Int = 0,
    val bestSeconds: Int? = null,
    val totalWinSeconds: Long = 0L
) {
    val winRatePercent: Int get() = if (started == 0) 0 else (won * 100) / started
    val avgSeconds: Int? get() = if (won == 0) null else (totalWinSeconds / won).toInt()
}

class GameRepository(context: Context) {

    private val prefs = context.getSharedPreferences("sudoku_studio_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): UserSettings {
        val raw = prefs.getString("settings_json", null) ?: return UserSettings()
        return runCatching {
            val o = JSONObject(raw)
            val themeName = o.optString("themeId", SudokuThemeId.PARCHMENT.name)
            val theme = SudokuThemeId.entries.firstOrNull { it.name == themeName } ?: SudokuThemeId.PARCHMENT
            val defaultLang = defaultSystemLanguage()
            val langName = o.optString("language", defaultLang.name)
            val lang = AppLanguage.entries.firstOrNull { it.name == langName } ?: defaultLang
            val styleName = o.optString("soundStyle", SoundStyle.JUMP_BOUNCE.name)
            val soundStyle = SoundStyle.entries.firstOrNull { it.name == styleName } ?: SoundStyle.JUMP_BOUNCE
            UserSettings(
                themeId = theme,
                language = lang,
                soundEnabled = o.optBoolean("soundEnabled", true),
                soundStyle = soundStyle,
                hapticsEnabled = o.optBoolean("hapticsEnabled", true),
                fastInputMode = o.optBoolean("fastInputMode", false),
                autoClearNotes = o.optBoolean("autoClearNotes", true),
                highlightPeers = o.optBoolean("highlightPeers", true),
                highlightSameDigits = o.optBoolean("highlightSameDigits", true),
                highlightSameNotes = o.optBoolean("highlightSameNotes", true),
                hideCompletedDigits = o.optBoolean("hideCompletedDigits", true),
                showTimer = o.optBoolean("showTimer", true),
                analyticsEnabled = o.optBoolean("analyticsEnabled", true),
                leaderboardOptIn = o.optBoolean("leaderboardOptIn", false),
                leaderboardNickname = o.optString("leaderboardNickname", "")
            )
        }.getOrDefault(UserSettings())
    }

    fun saveSettings(s: UserSettings) {
        val o = JSONObject().apply {
            put("themeId", s.themeId.name)
            put("language", s.language.name)
            put("soundEnabled", s.soundEnabled)
            put("soundStyle", s.soundStyle.name)
            put("hapticsEnabled", s.hapticsEnabled)
            put("fastInputMode", s.fastInputMode)
            put("autoClearNotes", s.autoClearNotes)
            put("highlightPeers", s.highlightPeers)
            put("highlightSameDigits", s.highlightSameDigits)
            put("highlightSameNotes", s.highlightSameNotes)
            put("hideCompletedDigits", s.hideCompletedDigits)
            put("showTimer", s.showTimer)
            put("analyticsEnabled", s.analyticsEnabled)
            put("leaderboardOptIn", s.leaderboardOptIn)
            put("leaderboardNickname", s.leaderboardNickname)
        }
        prefs.edit().putString("settings_json", o.toString()).apply()
    }

    fun getOrCreateInstallId(): String {
        val existing = prefs.getString("online_install_id", null)
        if (!existing.isNullOrBlank()) return existing
        val id = UUID.randomUUID().toString()
        prefs.edit().putString("online_install_id", id).apply()
        return id
    }

    fun getOrCreatePlayerSecret(): String {
        val existing = prefs.getString("online_player_secret", null)
        if (!existing.isNullOrBlank()) return existing
        val bytes = ByteArray(24)
        SecureRandom().nextBytes(bytes)
        val secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        prefs.edit().putString("online_player_secret", secret).apply()
        return secret
    }

    fun buildLeaderboardAggregate(): LeaderboardAggregatePayload {
        val all = Difficulty.entries.associateWith { loadStatsFor(it) }
        val totalWins = all.values.sumOf { it.won }
        val flawlessWins = all.values.sumOf { it.flawlessWon }
        val bestStreak = getStreaks().second
        return LeaderboardAggregatePayload(
            totalWins = totalWins,
            flawlessWins = flawlessWins,
            bestStreak = bestStreak,
            bestEasySec = all[Difficulty.EASY]?.bestSeconds,
            bestMediumSec = all[Difficulty.MEDIUM]?.bestSeconds,
            bestHardSec = all[Difficulty.HARD]?.bestSeconds,
            bestMasterSec = all[Difficulty.MASTER]?.bestSeconds
        )
    }

    fun loadSavedGame(): SavedGame? {
        val raw = prefs.getString("saved_game_json", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val spec = GridSpec.valueOf(o.getString("spec"))
            val diff = Difficulty.valueOf(o.getString("difficulty"))
            val daily = if (o.isNull("dailyDate")) null else o.getString("dailyDate")
            fun arr(key: String): IntArray {
                val ja = o.getJSONArray(key)
                return IntArray(ja.length()) { ja.getInt(it) }
            }
            val modeName = o.optString("challengeMode", ChallengeMode.STANDARD.name)
            val mode = ChallengeMode.entries.firstOrNull { it.name == modeName } ?: ChallengeMode.STANDARD
            SavedGame(
                spec = spec,
                difficulty = diff,
                challengeMode = mode,
                dailyDate = daily,
                givens = arr("givens"),
                solution = arr("solution"),
                values = arr("values"),
                notes = arr("notes"),
                mistakes = o.optInt("mistakes", 0),
                elapsedSeconds = o.optInt("elapsedSeconds", 0),
                hintsUsed = o.optInt("hintsUsed", 0)
            )
        }.getOrNull()
    }

    fun saveGame(g: SavedGame?) {
        if (g == null) {
            prefs.edit().remove("saved_game_json").apply()
            return
        }
        fun IntArray.toJson() = JSONArray().apply { for (v in this@toJson) put(v) }
        val o = JSONObject().apply {
            put("spec", g.spec.name)
            put("difficulty", g.difficulty.name)
            put("challengeMode", g.challengeMode.name)
            put("dailyDate", g.dailyDate ?: JSONObject.NULL)
            put("givens", g.givens.toJson())
            put("solution", g.solution.toJson())
            put("values", g.values.toJson())
            put("notes", g.notes.toJson())
            put("mistakes", g.mistakes)
            put("elapsedSeconds", g.elapsedSeconds)
            put("hintsUsed", g.hintsUsed)
        }
        prefs.edit().putString("saved_game_json", o.toString()).apply()
    }

    fun recordGameStarted(difficulty: Difficulty) {
        val cur = loadStatsFor(difficulty)
        saveStatsFor(difficulty, cur.copy(started = cur.started + 1))
    }

    fun recordGameWon(difficulty: Difficulty, seconds: Int, mistakes: Int) {
        val cur = loadStatsFor(difficulty)
        val best = if (cur.bestSeconds == null) seconds else minOf(cur.bestSeconds, seconds)
        saveStatsFor(
            difficulty,
            cur.copy(
                won = cur.won + 1,
                flawlessWon = cur.flawlessWon + if (mistakes == 0) 1 else 0,
                bestSeconds = best,
                totalWinSeconds = cur.totalWinSeconds + seconds
            )
        )
        val streak = prefs.getInt("win_streak", 0) + 1
        val bestStreak = maxOf(prefs.getInt("best_streak", 0), streak)
        prefs.edit().putInt("win_streak", streak).putInt("best_streak", bestStreak).apply()
    }

    fun resetStreak() {
        prefs.edit().putInt("win_streak", 0).apply()
    }

    fun getStreaks(): Pair<Int, Int> =
        prefs.getInt("win_streak", 0) to prefs.getInt("best_streak", 0)

    fun loadStatsFor(difficulty: Difficulty): DifficultyStats {
        val raw = prefs.getString("stats_${difficulty.name}", null) ?: return DifficultyStats()
        return runCatching {
            val o = JSONObject(raw)
            DifficultyStats(
                started = o.optInt("started", 0),
                won = o.optInt("won", 0),
                flawlessWon = o.optInt("flawlessWon", 0),
                bestSeconds = if (o.has("bestSeconds") && !o.isNull("bestSeconds")) o.getInt("bestSeconds") else null,
                totalWinSeconds = o.optLong("totalWinSeconds", 0L)
            )
        }.getOrDefault(DifficultyStats())
    }

    private fun saveStatsFor(difficulty: Difficulty, s: DifficultyStats) {
        val o = JSONObject().apply {
            put("started", s.started)
            put("won", s.won)
            put("flawlessWon", s.flawlessWon)
            put("bestSeconds", s.bestSeconds ?: JSONObject.NULL)
            put("totalWinSeconds", s.totalWinSeconds)
        }
        prefs.edit().putString("stats_${difficulty.name}", o.toString()).apply()
    }

    fun markDailyCompleted(dateKey: String, difficulty: Difficulty, seconds: Int) {
        val set = prefs.getStringSet("daily_done", emptySet())?.toMutableSet() ?: mutableSetOf()
        set.add("$dateKey:${difficulty.name}:$seconds")
        prefs.edit().putStringSet("daily_done", set).apply()
    }

    fun getCompletedDailies(): Map<String, Int> {
        val set = prefs.getStringSet("daily_done", emptySet()) ?: emptySet()
        val map = mutableMapOf<String, Int>()
        for (entry in set) {
            val parts = entry.split(":")
            if (parts.size == 3) {
                map["${parts[0]}:${parts[1]}"] = parts[2].toIntOrNull() ?: 0
            }
        }
        return map
    }

    fun clearAllStats() {
        val editor = prefs.edit()
        for (d in Difficulty.entries) editor.remove("stats_${d.name}")
        for (m in ChallengeMode.entries) editor.remove("ch_wins_${m.name}")
        editor.remove("win_streak").remove("best_streak").remove("rank_wins")
        editor.apply()
    }

    fun recordChallengeWin(mode: ChallengeMode) {
        val key = "ch_wins_${mode.name}"
        val next = prefs.getInt(key, 0) + 1
        val editor = prefs.edit().putInt(key, next)
        if (mode == ChallengeMode.RANK_TRIAL) {
            editor.putInt("rank_wins", prefs.getInt("rank_wins", 0) + 1)
        }
        editor.apply()
    }

    fun getChallengeWins(): Map<ChallengeMode, Int> =
        ChallengeMode.entries.associateWith { prefs.getInt("ch_wins_${it.name}", 0) }

    fun getRankWins(): Int = prefs.getInt("rank_wins", 0)
}
