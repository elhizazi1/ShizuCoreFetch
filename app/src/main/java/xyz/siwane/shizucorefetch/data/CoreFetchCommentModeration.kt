package xyz.siwane.shizucorefetch.data

import com.squareup.moshi.Moshi
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import xyz.siwane.shizucorefetch.network.GitHubComment
import java.util.concurrent.TimeUnit

/** All administrative decisions are enforced by the current Worker, not by local account labels. */
internal object CoreFetchCommentModeration {
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .retryOnConnectionFailure(false).callTimeout(12L, TimeUnit.SECONDS).build()
    private val adapter = Moshi.Builder().build().adapter(GitHubComment::class.java)
    private const val maxBytes = 4L * 1024L * 1024L
    private val permissions = setOf("comments.hide", "comments.delete", "users.ban", "users.unban")
    private val json = "application/json; charset=utf-8".toMediaType()

    data class Entry(val comment: GitHubComment, val appTitle: String, val hidden: Boolean)
    data class Ban(val login: String, val reason: String)
    data class Snapshot(val entries: List<Entry>, val bans: List<Ban>)

    private fun call(path: String, token: String? = null, body: JSONObject? = null): JSONObject {
        val request = Request.Builder().url("${CoreFetchCatalog.ORIGIN}/api/moderation/$path")
            .header("Accept", "application/json")
        if (!token.isNullOrBlank()) request.header("Authorization", "Bearer $token")
        if (body != null) request.post(body.toString().toRequestBody(json))
        return client.newCall(request.build()).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code}" }
            val data = checkNotNull(response.body)
            check(data.contentLength() <= maxBytes)
            val source = data.source()
            check(!source.request(maxBytes + 1))
            JSONObject(source.readUtf8())
        }
    }

    fun permissions(token: String): Set<String> {
        val data = call("me", token)
        val actual = data.getJSONArray("permissions")
        return (0 until actual.length()).map(actual::getString).filter { it in permissions }.toSet()
    }

    fun comments(token: String): Snapshot {
        val data = call("comments", token)
        val entries = data.getJSONArray("entries")
        val bans = data.getJSONArray("bans")
        return Snapshot(
            (0 until entries.length()).map { index ->
                val row = entries.getJSONObject(index)
                Entry(checkNotNull(adapter.fromJson(row.getJSONObject("comment").toString())),
                    row.optString("appTitle"), row.optBoolean("hidden"))
            }.distinctBy { it.comment.id },
            (0 until bans.length()).map { index ->
                val row = bans.getJSONObject(index)
                Ban(row.getString("login").lowercase(java.util.Locale.ROOT), row.optString("reason"))
            }.distinctBy { it.login }
        )
    }

    fun hiddenIds(): Set<Long> {
        val ids = call("hidden").getJSONArray("ids")
        return (0 until ids.length()).map(ids::getLong).filter { it > 0 }.toSet()
    }

    fun action(token: String, action: String, commentId: Long?, login: String?, reason: String?, durationDays: Int?) {
        val data = JSONObject().put("action", action)
        commentId?.let { data.put("commentId", it) }
        login?.let { data.put("login", it) }
        reason?.let { data.put("reason", it) }
        durationDays?.let { data.put("durationDays", it) }
        check(call("action", token, data).getBoolean("ok"))
    }
}
