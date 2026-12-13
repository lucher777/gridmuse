package com.sudokustudio.app.online

import com.sudokustudio.app.BuildConfig
import com.sudokustudio.app.update.PlatformUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder

object PlatformOnline {
    val isSupported: Boolean = BuildConfig.IN_APP_UPDATE_ENABLED

    private const val API_BASE = "https://gridmuse.pages.dev/api"
    private const val USER_AGENT = "GridMuse-Android/${BuildConfig.VERSION_NAME}"

    suspend fun trackEvent(
        installId: String,
        event: String,
        theme: String,
        sound: String,
        lang: String,
        spec: Int? = null,
        difficulty: String? = null,
        mode: String? = null,
        won: Boolean? = null,
        elapsedSeconds: Int? = null,
        mistakes: Int? = null,
        hintsUsed: Int? = null
    ) = withContext(Dispatchers.IO) {
        if (!isSupported) return@withContext
        runCatching {
            val payload = JSONObject().apply {
                put("installId", installId)
                put("event", event)
                put("version", BuildConfig.VERSION_NAME)
                put("theme", theme)
                put("sound", sound)
                put("lang", lang)
                if (spec != null) put("spec", spec)
                if (difficulty != null) put("difficulty", difficulty)
                if (mode != null) put("mode", mode)
                if (won != null) put("won", won)
                if (elapsedSeconds != null) put("elapsedSeconds", elapsedSeconds)
                if (mistakes != null) put("mistakes", mistakes)
                if (hintsUsed != null) put("hintsUsed", hintsUsed)
            }
            PlatformUpdater.openWithDohFallback(
                urlStr = "$API_BASE/telemetry",
                userAgent = USER_AGENT,
                readTimeoutMs = 7000,
                method = "POST",
                jsonBody = payload.toString()
            ) { conn ->
                conn.responseCode
            }
        }
    }

    suspend fun saveProfile(
        installId: String,
        playerSecret: String,
        nickname: String,
        joinLeaderboard: Boolean,
        stats: LeaderboardAggregatePayload,
        isZh: Boolean
    ): ProfileSaveResult = withContext(Dispatchers.IO) {
        if (!isSupported) return@withContext ProfileSaveResult.Error(false, "Unsupported")
        runCatching {
            val payload = JSONObject().apply {
                put("installId", installId)
                put("playerSecret", playerSecret)
                put("nickname", nickname.trim())
                put("joinLeaderboard", joinLeaderboard)
                put("totalWins", stats.totalWins)
                put("flawlessWins", stats.flawlessWins)
                put("bestStreak", stats.bestStreak)
                stats.bestEasySec?.let { put("bestEasySec", it) }
                stats.bestMediumSec?.let { put("bestMediumSec", it) }
                stats.bestHardSec?.let { put("bestHardSec", it) }
                stats.bestMasterSec?.let { put("bestMasterSec", it) }
            }
            PlatformUpdater.openWithDohFallback(
                urlStr = "$API_BASE/leaderboard/profile",
                userAgent = USER_AGENT,
                readTimeoutMs = 10000,
                method = "POST",
                jsonBody = payload.toString()
            ) { conn ->
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: "{}"
                val obj = JSONObject(raw)
                if (code in 200..299 && obj.optBoolean("ok", false)) {
                    ProfileSaveResult.Success(
                        optedIn = obj.optBoolean("optedIn", joinLeaderboard),
                        nickname = obj.optString("nickname", nickname.trim())
                    )
                } else {
                    val errCode = obj.optString("error", "")
                    val msg = if (isZh) {
                        obj.optString("messageZh", "").ifBlank { "保存失败（$code）" }
                    } else {
                        obj.optString("messageEn", "").ifBlank { "Save failed ($code)" }
                    }
                    ProfileSaveResult.Error(
                        isNameTaken = errCode == "NAME_TAKEN" || code == 409,
                        message = msg
                    )
                }
            }
        }.getOrElse { err ->
            ProfileSaveResult.Error(
                isNameTaken = false,
                message = if (isZh) "网络请求失败：${err.message ?: "请检查网络"}" else "Network error: ${err.message ?: "check connection"}"
            )
        }
    }

    suspend fun submitStats(
        installId: String,
        playerSecret: String,
        stats: LeaderboardAggregatePayload
    ) = withContext(Dispatchers.IO) {
        if (!isSupported) return@withContext
        runCatching {
            val payload = JSONObject().apply {
                put("installId", installId)
                put("playerSecret", playerSecret)
                put("totalWins", stats.totalWins)
                put("flawlessWins", stats.flawlessWins)
                put("bestStreak", stats.bestStreak)
                stats.bestEasySec?.let { put("bestEasySec", it) }
                stats.bestMediumSec?.let { put("bestMediumSec", it) }
                stats.bestHardSec?.let { put("bestHardSec", it) }
                stats.bestMasterSec?.let { put("bestMasterSec", it) }
            }
            PlatformUpdater.openWithDohFallback(
                urlStr = "$API_BASE/leaderboard/submit",
                userAgent = USER_AGENT,
                readTimeoutMs = 8000,
                method = "POST",
                jsonBody = payload.toString()
            ) { conn ->
                conn.responseCode
            }
        }
    }

    suspend fun fetchLeaderboard(
        category: LeaderboardCategory,
        installId: String
    ): Result<LeaderboardSnapshot> = withContext(Dispatchers.IO) {
        if (!isSupported) return@withContext Result.failure(IllegalStateException("Offline build"))
        runCatching {
            val encodedId = URLEncoder.encode(installId, "UTF-8")
            val url = "$API_BASE/leaderboard?category=${category.apiKey}&installId=$encodedId&_t=${System.currentTimeMillis()}"
            PlatformUpdater.openWithDohFallback(
                urlStr = url,
                userAgent = USER_AGENT,
                readTimeoutMs = 10000
            ) { conn ->
                val code = conn.responseCode
                if (code !in 200..299) error("HTTP $code")
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(raw)
                val arr = root.optJSONArray("entries")
                val entries = buildList {
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            add(parseEntry(o))
                        }
                    }
                }
                val myObj = root.optJSONObject("myEntry")
                LeaderboardSnapshot(
                    category = category,
                    totalPlayers = root.optInt("totalPlayers", entries.size),
                    entries = entries,
                    myEntry = myObj?.let(::parseEntry)
                )
            }
        }
    }

    private fun parseEntry(o: JSONObject): LeaderboardEntry = LeaderboardEntry(
        rank = o.optInt("rank", 0),
        nickname = o.optString("nickname", "-"),
        isMe = o.optBoolean("isMe", false),
        totalWins = o.optInt("totalWins", 0),
        flawlessWins = o.optInt("flawlessWins", 0),
        bestStreak = o.optInt("bestStreak", 0),
        primaryValue = o.optInt("primaryValue", 0)
    )
}
