package xyz.siwane.shizucorefetch.data

import com.squareup.moshi.Moshi
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import xyz.siwane.shizucorefetch.network.GitHubComment

/** Guest comments are read only from the current CoreFetch Worker, never GitHub REST. */
internal object CoreFetchGuestReviews {
    private val packageId = Regex("[A-Za-z][A-Za-z0-9_]*(?:[.][A-Za-z0-9_]+)+")
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .callTimeout(8L, TimeUnit.SECONDS).build()
    private val commentAdapter = Moshi.Builder().build().adapter(GitHubComment::class.java)
    private const val maxBytes = 420L * 1024

    fun load(packageName: String): List<GitHubComment> {
        require(packageName.length <= 200 && packageId.matches(packageName))
        val keys = CoreFetchReviewIdentity.keys(packageName)
        val comments = loadExact(keys.first())
        val legacy = keys.getOrNull(1) ?: return comments
        val legacyComments = try {
            loadExact(legacy)
        } catch (e: Exception) {
            if (comments.isEmpty()) throw e
            emptyList()
        }
        return (comments + legacyComments).distinctBy { it.id }.sortedBy { it.id }.takeLast(50)
    }

    private fun loadExact(pkg: String): List<GitHubComment> {
        val url = (CoreFetchCatalog.ORIGIN + "/api/reviews").toHttpUrl().newBuilder()
            .addQueryParameter("package", pkg).build()
        val request = Request.Builder().url(url).header("Accept", "application/json").build()
        return client.newCall(request).execute().use { response ->
            check(response.isSuccessful)
            val body = checkNotNull(response.body)
            check(body.contentLength() <= maxBytes)
            val source = body.source()
            check(!source.request(maxBytes + 1))
            parse(pkg, source.readUtf8())
        }
    }

    fun parse(packageKey: String, raw: String): List<GitHubComment> {
        val data = JSONObject(raw)
        require(data.getString("package") == packageKey && data.getLong("updated_at") > 0)
        val rows = data.getJSONArray("comments")
        require(rows.length() <= 50)
        return (0 until rows.length()).map { index ->
            checkNotNull(commentAdapter.fromJson(rows.getJSONObject(index).toString()))
        }
    }
}
