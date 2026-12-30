package xyz.siwane.shizucorefetch.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** Community services are intentionally unavailable in the FOSS edition. */
private fun unavailable(): Nothing = throw UnsupportedOperationException("Community services are unavailable in this edition")

class RatingsRepository {
    fun observeRating(owner: String, repo: String): Flow<AppRatingSummary> = emptyFlow()
    suspend fun getMyRating(owner: String, repo: String, username: String): Int? = unavailable()
    suspend fun submitRating(owner: String, repo: String, username: String, stars: Int): Unit = unavailable()
}

class ModerationRepository {
    fun observeBannedApps(): Flow<Set<String>> = emptyFlow()
    fun observeBannedUsers(): Flow<Set<String>> = emptyFlow()
    suspend fun getUserBan(login: String): BanInfo? = unavailable()
    suspend fun banApp(appId: String, adminLogin: String, reason: String, durationDays: Int?, name: String = "", packageName: String = ""): Unit = unavailable()
    suspend fun unbanApp(appId: String): Unit = unavailable()
}
