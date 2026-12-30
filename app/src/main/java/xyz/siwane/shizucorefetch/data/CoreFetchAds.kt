package xyz.siwane.shizucorefetch.data

import java.net.URI
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import xyz.siwane.shizucorefetch.BuildConfig

/** Approved placements only. No credentials, fallback URL, or redirect. */
internal object CoreFetchAds {
    private val appId = Regex("[A-Za-z][A-Za-z0-9_]*(?:[.][A-Za-z0-9_]+)+")
    private const val maxBytes = 16L * 1024
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .callTimeout(8L, TimeUnit.SECONDS).build()

    fun load(packageName: String): List<StoreAdItem> {
        if (BuildConfig.FOSS_EDITION) return emptyList()
        if (packageName.length > 200 || !appId.matches(packageName)) return emptyList()
        val url = (CoreFetchCatalog.ORIGIN + "/api/ads").toHttpUrl().newBuilder()
            .addQueryParameter("package", packageName).build()
        return runCatching {
            client.newCall(Request.Builder().url(url).header("Accept", "application/json").build()).execute().use { res ->
                val body = res.body ?: return@use emptyList()
                if (!res.isSuccessful || body.contentLength() > maxBytes) return@use emptyList()
                val source = body.source()
                if (source.request(maxBytes + 1)) return@use emptyList()
                parse(source.readUtf8())
            }
        }.getOrDefault(emptyList())
    }

    fun parse(raw: String): List<StoreAdItem> {
        val array = JSONObject(raw).optJSONArray("ads") ?: return emptyList()
        if (array.length() > 2) return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            val ad = array.optJSONObject(i) ?: return@mapNotNull null
            val position = ad.optString("position").takeIf { it in setOf("top", "bottom") } ?: return@mapNotNull null
            val image = https(ad.optString("image_url")) ?: return@mapNotNull null
            val target = https(ad.optString("target_url")) ?: return@mapNotNull null
            StoreAdItem(position = position, image_url = image, target_url = target)
        }.groupBy { it.position }.values.mapNotNull { it.singleOrNull() }
    }

    private fun https(value: String): String? = runCatching { URI(value) }.getOrNull()?.takeIf {
        value.length <= 1024 && it.scheme == "https" && !it.host.isNullOrBlank() && it.rawUserInfo == null &&
            it.port in listOf(-1, 443)
    }?.toString()
}
