package xyz.siwane.shizucorefetch.network

import xyz.siwane.shizucorefetch.BuildConfig

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import xyz.siwane.shizucorefetch.data.TokenStore

object NetworkModule {

    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private const val CACHE_TTL_SECONDS = 120

    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private val authInjectingInterceptor = okhttp3.Interceptor { chain ->
        val request = chain.request()
        if (request.url.isHttps && request.url.host == "api.github.com" &&
            request.url.port == 443 && request.header("Authorization") == null
        ) {
            val token = appContext?.let { TokenStore(it).getToken() }
            if (!token.isNullOrBlank()) {
                return@Interceptor chain.proceed(request.newBuilder()
                    .header("Authorization", "Bearer $token").build())
            }
        }
        chain.proceed(request)
    }

    private val diskCache: Cache? by lazy {
        appContext?.let { ctx ->
            Cache(File(ctx.cacheDir, "github_http_cache"), 10L * 1024 * 1024)
        }
    }

    private val cacheEnforcingInterceptor = okhttp3.Interceptor { chain ->
        val response = chain.proceed(chain.request())
        if (chain.request().method == "GET" && response.isSuccessful && chain.request().header("Authorization") == null && !chain.request().url.toString().contains(BuildConfig.REVIEWS_REPO, ignoreCase = true)) {
            response.newBuilder()
                .header("Cache-Control", "public, max-age=$CACHE_TTL_SECONDS")
                .removeHeader("Pragma")
                .build()
        } else {
            response
        }
    }

    private val cacheReadInterceptor = okhttp3.Interceptor { chain ->
        var request = chain.request()
        if (request.method == "GET" && (request.header("Authorization") != null || request.url.toString().contains(BuildConfig.REVIEWS_REPO, ignoreCase = true))) {
            request = request.newBuilder().header("Cache-Control", "no-cache, no-store").build()
        } else if (request.method == "GET") {
            request = request.newBuilder()
                .header("Cache-Control", "public, max-age=$CACHE_TTL_SECONDS")
                .build()
        }
        chain.proceed(request)
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .apply { diskCache?.let { cache(it) } }
            .addInterceptor(loggingInterceptor)
            .addInterceptor(authInjectingInterceptor)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("Accept", "application/vnd.github+json")
                    .addHeader("X-GitHub-Api-Version", "2022-11-28")
                    .addHeader("User-Agent", "ShizuCoreFetch-App")
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(cacheReadInterceptor)
            .addNetworkInterceptor(cacheEnforcingInterceptor)
            .build()
    }

    val githubApi: GitHubApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GitHubApiService::class.java)
    }

    // تعزيز العميل لتجاوز حظر Cloudflare برأس User-Agent شامل و وقت أطول
    val plainOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.0.0 Mobile Safari/537.36")
                    .addHeader("Accept", "*/*")
                    .addHeader("Connection", "close")
                    .build()
                chain.proceed(request)
            }
            .build()
    }
}
