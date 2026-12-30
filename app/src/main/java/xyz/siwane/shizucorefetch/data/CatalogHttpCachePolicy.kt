package xyz.siwane.shizucorefetch.data

import okhttp3.CacheControl
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** Request conditional HTTP revalidation instead of forcing an unconditional download. */
internal fun catalogRevalidationRequest(endpoint: String): Request =
    Request.Builder()
        .url(endpoint)
        .cacheControl(CacheControl.Builder().maxAge(0, TimeUnit.SECONDS).build())
        .build()
