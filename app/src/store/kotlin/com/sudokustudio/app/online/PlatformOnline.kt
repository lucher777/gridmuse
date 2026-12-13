package com.sudokustudio.app.online

object PlatformOnline {
    const val isSupported: Boolean = false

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
    ) = Unit

    suspend fun saveProfile(
        installId: String,
        playerSecret: String,
        nickname: String,
        joinLeaderboard: Boolean,
        stats: LeaderboardAggregatePayload,
        isZh: Boolean
    ): ProfileSaveResult = ProfileSaveResult.Error(false, "Offline")

    suspend fun submitStats(
        installId: String,
        playerSecret: String,
        stats: LeaderboardAggregatePayload
    ) = Unit

    suspend fun fetchLeaderboard(
        category: LeaderboardCategory,
        installId: String
    ): Result<LeaderboardSnapshot> = Result.failure(UnsupportedOperationException("Offline"))
}
