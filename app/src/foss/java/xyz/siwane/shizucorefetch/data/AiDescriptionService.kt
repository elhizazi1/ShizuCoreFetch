package xyz.siwane.shizucorefetch.data

import android.content.Context

/** FOSS never includes the Gemini transport or performs AI network requests. */
@Suppress("UNUSED_PARAMETER")
object AiDescriptionService {
    sealed class AiResult {
        data class Success(val text: String, val fromCache: Boolean) : AiResult()
        data class Error(val message: String) : AiResult()
    }
    suspend fun generate(
        context: Context, appId: String, appName: String, developer: String,
        category: String, originalDescription: String, languageCode: String,
        forceRefresh: Boolean = false
    ): AiResult = AiResult.Error("DISABLED")

    suspend fun generateChangelogExplanation(
        context: Context, appId: String, appName: String, developer: String,
        category: String, versionLabel: String, changelogText: String,
        languageCode: String, forceRefresh: Boolean = false
    ): AiResult = AiResult.Error("DISABLED")
}
