package xyz.siwane.shizucorefetch.data

import android.content.Context
import android.util.AtomicFile
import com.squareup.moshi.Moshi
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Cache
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import xyz.siwane.shizucorefetch.BuildConfig
import xyz.siwane.shizucorefetch.network.NetworkModule
import okio.buffer
import okio.source
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
internal data class CachedCoreFetch(
    val fetchedAt: Long, val generatedAt: String, val apps: List<StoreAppDto>, val hasSupplement: Boolean = false
)

/** Only the public CoreFetch Worker may supply the Android catalog. */
class StoreCacheManager(context: Context) {
    private val appContext = context.applicationContext
    private val cacheAdapter = Moshi.Builder().build().adapter(CachedCoreFetch::class.java)
    private val cacheFile by lazy { AtomicFile(File(appContext.filesDir, if (BuildConfig.FOSS_EDITION) "corefetch_foss_catalog_v1.json" else "corefetch_public_catalog_v3.json")) }
    private val lock = Mutex()
    private val publicationGuard = Any()
    @Volatile private var cacheGeneration = 0L
    private val httpCatalogCache by lazy {
        Cache(File(appContext.cacheDir, "corefetch_catalog_http_v1"), 40L * 1024 * 1024)
    }
    private val catalogClient by lazy {
        NetworkModule.plainOkHttpClient.newBuilder()
            .cache(httpCatalogCache)
            .followRedirects(false).followSslRedirects(false).build()
    }
    private val catalogOrigin = CoreFetchCatalog.ORIGIN.toHttpUrl()
    @Volatile private var memoryCache: CachedCoreFetch? = null

    companion object {
        private const val CACHE_TTL_MS = 5 * 60 * 1000L
        private const val MAX_CATALOG = 20L * 1024 * 1024
        private const val MAX_COMPANION = 12L * 1024 * 1024
    }

    /**
     * The callback gets the last local CoreFetch snapshot (when permitted), then the newly
     * fetched base catalog, before the optional companion page is ready. The final result
     * keeps existing callers compatible and the callback only emits changed snapshots.
     */
    suspend fun getStoreApps(
        forceRefresh: Boolean = false,
        allowOfflineFallback: Boolean = true,
        revalidateCached: Boolean = false,
        onPrimaryReady: suspend () -> Unit = {},
        onSnapshot: suspend (List<StoreAppDto>) -> Unit = {}
    ): Result<List<StoreAppDto>> = withContext(Dispatchers.IO) {
        lock.withLock {
            val originalGeneration = cacheGeneration
            val saved = memoryCache ?: readDiskCache()
            val fresh = saved != null && (System.currentTimeMillis() - saved.fetchedAt) in 0 until CACHE_TTL_MS
            var lastEmission: List<StoreAppDto>? = null
            suspend fun emit(apps: List<StoreAppDto>) {
                ensureActive()
                if (lastEmission != apps) {
                    lastEmission = apps
                    onSnapshot(apps)
                }
            }

            if (allowOfflineFallback && saved != null) {
                synchronized(publicationGuard) {
                    if (originalGeneration == cacheGeneration) memoryCache = saved
                }
                emit(saved.apps)
            }
            if (!forceRefresh && !revalidateCached && fresh) {
                emit(saved.apps)
                return@withLock Result.success(saved.apps)
            }

            try {
                val decoded = refreshCoreFetch(
                    loadCatalog = { fetch(CoreFetchCatalog.ENDPOINT, MAX_CATALOG) },
                    loadCompanion = { fetch(CoreFetchCatalog.SUPPLEMENT, MAX_COMPANION) },
                    cachedGeneration = saved?.generatedAt,
                    cachedApps = saved?.apps,
                    cachedSupplementReady = saved?.hasSupplement == true,
                    onPrimaryReady = onPrimaryReady,
                    requireModeration = BuildConfig.FOSS_EDITION,
                    emit = ::emit
                )
                ensureActive()
                val next = CachedCoreFetch(System.currentTimeMillis(), decoded.generatedAt, decoded.apps, decoded.hasSupplement)
                synchronized(publicationGuard) {
                    if (originalGeneration == cacheGeneration) {
                        if (saved == null || saved.generatedAt != next.generatedAt ||
                            saved.hasSupplement != next.hasSupplement || saved.apps != next.apps || !fresh) {
                            runCatching { writeDiskCache(next) }
                        }
                        memoryCache = next
                    }
                }
                Result.success(decoded.apps)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!allowOfflineFallback || saved == null) Result.failure(e) else Result.success(saved.apps)
            }
        }
    }

    fun invalidateMemory() {
        synchronized(publicationGuard) {
            cacheGeneration++
            memoryCache = null
            cacheFile.delete()
            runCatching { httpCatalogCache.evictAll() }
        }
    }

    private suspend fun fetch(endpoint: String, maxBytes: Long): String =
        suspendCancellableCoroutine { continuation ->
            // max-age=0 still revalidates via If-None-Match/Last-Modified when a
            // server-provided validator exists. OkHttp merges 304 with the cached body.
            val request = catalogRevalidationRequest(endpoint)
            val call = catalogClient.newCall(request)
            call.timeout().timeout(if (endpoint == CoreFetchCatalog.SUPPLEMENT) 30L else 20L, TimeUnit.SECONDS)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) continuation.resumeWith(Result.failure(e))
                }

                override fun onResponse(call: Call, response: Response) {
                    val result = runCatching {
                        response.use {
                            if (!continuation.isActive) return
                            check(response.isSuccessful) { "CoreFetch HTTP ${response.code}" }
                            val finalUrl = response.request.url
                            check(finalUrl.isHttps && finalUrl.host == catalogOrigin.host && finalUrl.port == catalogOrigin.port) {
                                "Unexpected CoreFetch catalog host"
                            }
                            val body = response.body ?: error("Empty CoreFetch response")
                            val source = body.source()
                            check(!source.request(maxBytes + 1L)) { "CoreFetch response is too large" }
                            source.readUtf8()
                        }
                    }
                    if (continuation.isActive) continuation.resumeWith(result)
                }
            })
        }

    private fun readDiskCache(): CachedCoreFetch? = runCatching {
        cacheFile.openRead().source().buffer().use { cacheAdapter.fromJson(it) }
            ?.takeIf { it.apps.isNotEmpty() }
    }.getOrNull()

    private fun writeDiskCache(saved: CachedCoreFetch) {
        val payload = cacheAdapter.toJson(saved)
        val file = cacheFile.startWrite()
        try {
            file.write(payload.toByteArray(Charsets.UTF_8))
            cacheFile.finishWrite(file)
        } catch (e: Exception) {
            cacheFile.failWrite(file)
            throw e
        }
    }
}
