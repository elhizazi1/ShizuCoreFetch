package xyz.siwane.shizucorefetch.data

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.util.ArrayDeque
import java.util.LinkedHashMap
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/** Optional public metrics. Nothing here participates in catalog loading or installation. */
internal object CatalogGitHubStats {
    data class Counts(val stars: Int? = null, val apkDownloads: Int? = null, val topics: List<String> = emptyList())

    private val slug = Regex("[A-Za-z0-9_.-]{1,100}")
    private val budget = CatalogGitHubRequestBudget()
    private val cache = CatalogMetricCache<Payload>(canStart = budget::tryTake)
    private val http = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .callTimeout(5, TimeUnit.SECONDS).build()
    private data class Payload(val stars: Int? = null, val downloads: Map<Asset, Int> = emptyMap(), val topics: List<String> = emptyList())

    internal data class Asset(val owner: String, val repo: String, val tag: String, val file: String)
    private fun canonical(value: String) = value.lowercase(Locale.ROOT)
    private fun validSlug(value: String) = slug.matches(value) && value != "." && value != ".."

    internal fun assetIdentity(url: String): Asset? {
        val parsed = url.takeIf { it.length <= 2_048 && it.none { c -> c.isWhitespace() || c == '\\' } }?.toHttpUrlOrNull() ?: return null
        if (!parsed.isHttps || parsed.host != "github.com" || parsed.port != 443 ||
            parsed.username.isNotEmpty() || parsed.password.isNotEmpty() || parsed.query != null || parsed.fragment != null) return null
        val parts = parsed.pathSegments
        if (parts.size != 6 || parts[2] != "releases" || parts[3] != "download") return null
        if (!validSlug(parts[0]) || !validSlug(parts[1])) return null
        val tag = parts[4]
        val file = parts[5]
        if (tag.isBlank() || tag.length > 128 || tag in setOf(".", "..") || tag.any(Char::isISOControl) ||
            !file.endsWith(".apk", true) || '/' in file || '\\' in file || file.any(Char::isISOControl)) return null
        return Asset(canonical(parts[0]), canonical(parts[1]), tag, file)
    }

    private data class Query(val owner: String, val repo: String, val asset: Asset?) {
        val repoKey get() = "repo:$owner/$repo"
        val releaseKey get() = "release:$owner/$repo:${asset?.tag.orEmpty()}"
        val repoUrl get() = HttpUrl.Builder().scheme("https").host("api.github.com")
            .addPathSegment("repos").addPathSegment(owner).addPathSegment(repo).build()
    }

    private fun query(owner: String, repo: String, tag: String, apkUrl: String): Query? {
        if (!validSlug(owner) || !validSlug(repo)) return null
        val o = canonical(owner)
        val r = canonical(repo)
        // Some app editions have a display version that's not a Git tag. The exact
        // GitHub asset URL establishes the tag, and the API must confirm the same asset.
        val asset = assetIdentity(apkUrl)?.takeIf { it.owner == o && it.repo == r }
        return Query(o, r, asset?.takeIf { tag.isBlank() || it.tag == tag || it.tag.removePrefix("v") == tag.removePrefix("v") })
    }

    fun peek(owner: String, repo: String, tag: String, apkUrl: String): Counts {
        val q = query(owner, repo, tag, apkUrl) ?: return Counts()
        return Counts(cache.peek(q.repoKey)?.stars, q.asset?.let { cache.peek(q.releaseKey)?.downloads?.get(it) }, cache.peek(q.repoKey)?.topics.orEmpty())
    }

    suspend fun read(owner: String, repo: String, tag: String, apkUrl: String, wantStars: Boolean, wantDownloads: Boolean, wantTopics: Boolean = false): Counts {
        val q = query(owner, repo, tag, apkUrl) ?: return Counts()
        if (!wantStars && !wantTopics && (!wantDownloads || q.asset == null)) return Counts()
        val base = q.repoUrl
        return coroutineScope {
            val downloads = if (wantDownloads && q.asset != null) async {
                val release = base.newBuilder().addPathSegment("releases").addPathSegment("tags").addPathSegment(q.asset.tag).build()
                cache.load(q.releaseKey) { request(release) { releasePayload(it, q.asset.tag, q.owner, q.repo) } }?.downloads?.get(q.asset)
            } else null
            val repoInfo = if (wantStars || wantTopics) async { cache.load(q.repoKey) { request(base) { Payload(stars = it.readCount("stargazers_count"), topics = topicsOf(it)) } } } else null
            val info = repoInfo?.await()
            Counts(if (wantStars) info?.stars else null, downloads?.await(), if (wantTopics) info?.topics.orEmpty() else emptyList())
        }
    }

    internal fun assetDownloads(payload: JSONObject, tag: String, apkUrl: String): Int? {
        val asset = assetIdentity(apkUrl)?.takeIf { it.tag == tag } ?: return null
        return releasePayload(payload, tag, asset.owner, asset.repo)?.downloads?.get(asset)
    }

    private fun releasePayload(payload: JSONObject, tag: String, owner: String, repo: String): Payload? {
        if (payload.optBoolean("draft") || payload.optString("tag_name") != tag) return null
        val list = payload.optJSONArray("assets") ?: return null
        val counts = buildMap {
            for (i in 0 until minOf(list.length(), 500)) {
                val obj = list.optJSONObject(i) ?: continue
                val asset = assetIdentity(obj.optString("browser_download_url")) ?: continue
                if (asset.tag == tag && asset.owner == owner && asset.repo == repo) {
                    obj.readCount("download_count")?.let { putIfAbsent(asset, it) }
                }
            }
        }
        return Payload(downloads = counts)
    }

    /** GitHub topics are lowercase words with dashes; anything else is dropped. */
    internal fun topicsOf(repo: JSONObject): List<String> {
        val list = repo.optJSONArray("topics") ?: return emptyList()
        return (0 until minOf(list.length(), 30)).mapNotNull { (list.opt(it) as? String)?.trim() }
            .filter { it.length in 1..50 && it.matches(Regex("[a-z0-9][a-z0-9-]*")) }.distinct().take(12)
    }

    private fun JSONObject.readCount(key: String): Int? =
        (opt(key) as? Number)?.toString()?.toLongOrNull()?.takeIf { it >= 0 }?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt()

    private suspend fun request(url: HttpUrl, decode: (JSONObject) -> Payload?): Payload? =
        suspendCancellableCoroutine { cont ->
            val req = Request.Builder().url(url)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "CoreFetch Android").build()
            val call = http.newCall(req)
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resume(null)
                }

                override fun onResponse(call: Call, response: Response) {
                    val result = runCatching {
                        response.use {
                            budget.observe(
                                response.code,
                                response.header("x-ratelimit-remaining")?.toIntOrNull(),
                                response.header("x-ratelimit-reset")?.toLongOrNull(),
                                response.header("Retry-After")?.toLongOrNull()
                            )
                            if (!response.isSuccessful || !cont.isActive) return@use null
                            val source = response.body?.source() ?: return@use null
                            if (source.request(2_000_001)) return@use null
                            decode(JSONObject(source.readUtf8()))
                        }
                    }.getOrNull()
                    if (cont.isActive) cont.resume(result)
                }
            })
        }
}

/** Per-endpoint single-flight and short negative caching; no autonomous retry jobs. */
internal class CatalogMetricCache<T : Any>(
    private val canStart: () -> Boolean,
    private val now: () -> Long = System::currentTimeMillis,
    private val normalTtlMs: Long = 60 * 60 * 1000L,
    private val retryTtlMs: Long = 5 * 60 * 1000L,
    concurrency: Int = 2
) {
    private data class Cached<T>(val value: T?, val expiresAt: Long)
    private data class Gate(val mutex: Mutex = Mutex(), var callers: Int = 0)
    private val permits = Semaphore(concurrency)
    private val guard = Any()
    private val cache = LinkedHashMap<String, Cached<T>>(64, 0.75f, true)
    private val gates = HashMap<String, Gate>()

    fun peek(key: String): T? = synchronized(guard) { cache[key]?.value }

    suspend fun load(key: String, fetch: suspend () -> T?): T? {
        val gate = synchronized(guard) {
            cache[key]?.takeIf { it.expiresAt > now() }?.let { return it.value }
            gates.getOrPut(key) { Gate() }.also { it.callers++ }
        }
        return try {
            gate.mutex.withLock {
                val old = synchronized(guard) { cache[key] }
                if (old != null && old.expiresAt > now()) return@withLock old.value
                permits.withPermit {
                    if (!canStart()) return@withPermit old?.value
                    val result = fetch()
                    val retained = result ?: old?.value
                    synchronized(guard) {
                        cache[key] = Cached(retained, now() + if (result == null) retryTtlMs else normalTtlMs)
                        if (cache.size > 128) cache.entries.iterator().apply { next(); remove() }
                    }
                    retained
                }
            }
        } finally {
            synchronized(guard) {
                if (--gate.callers == 0) gates.remove(key)
            }
        }
    }
}

/** Leave most of GitHub's unauthenticated shared-IP quota to the app and the user. */
internal class CatalogGitHubRequestBudget(
    private val now: () -> Long = System::currentTimeMillis,
    private val perHour: Int = 24,
    private val perMinute: Int = 8
) {
    private val requests = ArrayDeque<Long>()
    private var pausedUntil = 0L

    @Synchronized
    fun tryTake(): Boolean {
        val time = now()
        if (time < pausedUntil) return false
        while (requests.isNotEmpty() && requests.first <= time - 3_600_000L) requests.removeFirst()
        if (requests.size >= perHour || requests.count { it > time - 60_000L } >= perMinute) return false
        requests.addLast(time)
        return true
    }

    @Synchronized
    fun observe(code: Int, remaining: Int?, resetEpochSeconds: Long?, retrySeconds: Long?) {
        val time = now()
        if (remaining != null && remaining <= 10) {
            // GitHub sends absolute epoch seconds for the primary rate window.
            val reset = resetEpochSeconds?.takeIf { it in 1..Long.MAX_VALUE / 1000 }?.times(1000)
            pausedUntil = maxOf(pausedUntil, reset?.takeIf { it > time } ?: time + 60_000L)
        }
        if (code == 429 || code == 403) {
            val seconds = (retrySeconds ?: 120L).coerceAtLeast(60L)
            val retryAt = if (seconds > (Long.MAX_VALUE - time) / 1000) Long.MAX_VALUE else time + seconds * 1000
            pausedUntil = maxOf(pausedUntil, retryAt)
        }
    }
}
