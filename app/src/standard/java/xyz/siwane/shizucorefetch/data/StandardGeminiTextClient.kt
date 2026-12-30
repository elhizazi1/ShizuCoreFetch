package xyz.siwane.shizucorefetch.data

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

internal class GeminiTextClient(private val client: OkHttpClient) {
    sealed interface Result {
        data class Success(val text: String, val truncated: Boolean) : Result
        data class Failure(val status: Int) : Result
    }

    private data class Remembered(val model: String, val expiresAt: Long)
    private val selected = LinkedHashMap<String, Remembered>()

    fun generate(key: String, prompt: String, maxTokens: Int, retryTokens: Int): Result {
        val keyId = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
            .joinToString("") { "%02x".format(it) }
        val initialModel = synchronized(selected) {
            selected[keyId]?.takeIf { System.nanoTime() - it.expiresAt < 0 }?.model
        } ?: preferredModel
        var model = initialModel
        // Retry only failures that occur before the request can be submitted.
        // Do not send the same generation twice on a timeout reading its reply.
        var response = try {
            request(key, prompt, model, maxTokens)
        } catch (_: UnknownHostException) {
            request(key, prompt, model, maxTokens)
        } catch (_: ConnectException) {
            request(key, prompt, model, maxTokens)
        }
        if (response is Result.Failure && response.status in setOf(404, 410, 503)) {
            // The list is scoped to this API key. Retry a single compatible model,
            // never on auth/billing/quota errors or with a different API service.
            val alternative = discover(key).firstOrNull { it != model }
            if (alternative != null) {
                model = alternative
                response = request(key, prompt, model, maxTokens)
            }
        }
        if (response !is Result.Success) return response
        if (response.truncated) {
            try {
                val retry = request(key, prompt, model, retryTokens)
                if (retry is Result.Success && retry.text.isNotBlank()) response = retry
            } catch (error: IOException) {
                // Keep a usable answer when a second request fails after the first answered.
                if (response.text.isBlank()) throw error
                return response
            }
        }
        if (response.text.isNotBlank() && model != initialModel) {
            synchronized(selected) {
                selected.remove(keyId)
                if (selected.size >= 8) selected.remove(selected.keys.first())
                selected[keyId] = Remembered(model, System.nanoTime() + TimeUnit.HOURS.toNanos(6))
            }
        }
        return response
    }

    private fun discover(key: String): List<String> {
        val candidates = linkedSetOf<String>()
        var page: String? = null
        try {
            repeat(3) {
                val url = modelsUrl.newBuilder().addQueryParameter("pageSize", "100").apply {
                    page?.let { addQueryParameter("pageToken", it) }
                }.build()
                val call = client.newCall(Request.Builder().url(url).header("x-goog-api-key", key).build())
                call.timeout().timeout(5, TimeUnit.SECONDS)
                val data = call.execute().use {
                    if (!it.isSuccessful) return rank(candidates)
                    JSONObject(it.body?.string().orEmpty())
                }
                val entries = data.optJSONArray("models") ?: return rank(candidates)
                for (i in 0 until entries.length()) {
                    val model = entries.optJSONObject(i) ?: continue
                    val methods = model.optJSONArray("supportedGenerationMethods") ?: continue
                    val name = model.optString("name")
                    if (name.startsWith("models/") &&
                        (0 until methods.length()).any { methods.optString(it) == "generateContent" }) {
                        candidates.add(name.removePrefix("models/"))
                    }
                }
                val next = data.optString("nextPageToken", "").takeIf { it.isNotBlank() && it != page }
                    ?: return rank(candidates)
                page = next
            }
        } catch (_: IOException) {
            // Discovery is optional; preserve the original generateContent error.
        } catch (_: JSONException) {
            // A malformed list must not hide the original error either.
        }
        return rank(candidates)
    }

    private fun request(key: String, prompt: String, model: String, maxTokens: Int): Result {
        val payload = JSONObject().put("contents", JSONArray().put(JSONObject()
            .put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", JSONObject().put("maxOutputTokens", maxTokens).apply {
                // Future models use their default; not every Flash accepts MINIMAL.
                when (model) {
                    preferredModel, "gemini-3.5-flash-lite" ->
                        put("thinkingConfig", JSONObject().put("thinkingLevel", "MINIMAL"))
                    "gemini-3.8-flash" ->
                        put("thinkingConfig", JSONObject().put("thinkingLevel", "LOW"))
                }
            })
        val url = modelsUrl.newBuilder().addPathSegment("$model:generateContent").build()
        val req = Request.Builder().url(url).header("x-goog-api-key", key)
            .post(payload.toString().toRequestBody("application/json".toMediaType())).build()
        return client.newCall(req).execute().use {
            if (!it.isSuccessful) return@use Result.Failure(it.code)
            val data = JSONObject(it.body?.string().orEmpty())
            val candidate = data.optJSONArray("candidates")?.optJSONObject(0)
            val parts = candidate?.optJSONObject("content")?.optJSONArray("parts") ?: JSONArray()
            val text = buildString {
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    if (!part.optBoolean("thought", false)) append(part.optString("text", ""))
                }
            }.trim()
            Result.Success(text, candidate?.optString("finishReason") == "MAX_TOKENS")
        }
    }

    companion object {
        fun transportErrorCode(error: IOException): String = when (error) {
            is UnknownHostException -> "NETWORK_DNS"
            is SSLException -> "NETWORK_TLS"
            is InterruptedIOException -> "NETWORK_TIMEOUT"
            is ConnectException -> "NETWORK_CONNECT"
            else -> "NETWORK"
        }

        private const val preferredModel = "gemini-3.6-flash"
        private val modelsUrl = "https://generativelanguage.googleapis.com/v1beta/models".toHttpUrl()
        // Only stable general-purpose Flash models. No experimental, media,
        // embedding, Pro or legacy 2.x models (whose thinking config differs).
        private val textModel = Regex("gemini-([3-9]|[1-9][0-9])(?:[.]([0-9]{1,2}))?-flash(-lite)?")

        private fun rank(names: Collection<String>): List<String> = names.mapNotNull { name ->
            if (name == "gemini-3.5-flash") return@mapNotNull null // Alias to 3.6 Flash.
            val match = textModel.matchEntire(name) ?: return@mapNotNull null
            val (major, minor, lite) = match.destructured
            Triple(name, major.toInt() * 100 + (minor.toIntOrNull() ?: 0), lite.isNotEmpty())
        }.sortedWith(compareByDescending<Triple<String, Int, Boolean>> { it.first == preferredModel }
            .thenByDescending { it.second }.thenByDescending { it.third }.thenBy { it.first })
            .map { it.first }
    }
}
