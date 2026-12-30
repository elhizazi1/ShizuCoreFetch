package xyz.siwane.shizucorefetch.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONObject
import xyz.siwane.shizucorefetch.auth.GitHubAuth
import xyz.siwane.shizucorefetch.network.NetworkModule

internal object CommunitySession {
    suspend fun signIn(githubToken: String) {
        try {
            val body = FormBody.Builder()
                .add("action", "firebase_token")
                .add("github_token", githubToken)
                .build()
            val request = Request.Builder()
                .url(GitHubAuth.FIREBASE_TOKEN_EXCHANGE_URL)
                .header("Accept", "application/json")
                .post(body)
                .build()
            val customToken = withContext(Dispatchers.IO) {
                NetworkModule.plainOkHttpClient.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string() ?: return@use null
                    if (!response.isSuccessful) return@use null
                    val json = JSONObject(bodyStr)
                    json.optString("firebase_token").ifBlank { null }
                }
            } ?: return
            com.google.firebase.auth.FirebaseAuth.getInstance().signInWithCustomToken(customToken).await()
        } catch (_: Exception) {
        }
    }

}
