package xyz.siwane.shizucorefetch.data

import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiTextClientTest {
    private val preferred = "gemini-3.6-flash:generateContent"
    private val other = "gemini-4.2-flash-lite:generateContent"
    private val requests = mutableListOf<Request>()

    private fun transport(answer: (Request) -> Pair<Int, String>): GeminiTextClient {
        return GeminiTextClient(OkHttpClient.Builder().addInterceptor { chain ->
            val req = chain.request()
            requests.add(req)
            val (code, body) = answer(req)
            Response.Builder().request(req).protocol(Protocol.HTTP_1_1)
                .message("Fake").code(code).body(body.toResponseBody()).build()
        }.build())
    }

    private fun text(result: String, truncated: Boolean = false) = 200 to
        """{"candidates":[{"finishReason":"${if (truncated) "MAX_TOKENS" else "STOP"}","content":{"parts":[{"thought":true,"text":"hidden"},{"text":"$result"}]}}]}"""

    @Test fun prefers36AndDoesNotDiscoverOrPutKeyInTheUrl() {
        val client = transport { text("وصف") }
        assertEquals(GeminiTextClient.Result.Success("وصف", false), client.generate("private-key", "prompt", 50, 100))
        val request = requests.single()
        assertEquals(preferred, request.url.pathSegments.last())
        assertEquals("private-key", request.header("x-goog-api-key"))
        assertFalse(request.url.toString().contains("private-key"))
        assertEquals("POST", request.method)
    }

    @Test fun discoversOnUnavailableAndRemembersWorkingModelForTheSameKey() {
        val client = transport { request ->
            when (request.url.pathSegments.last()) {
                preferred -> 404 to "{}"
                "models" -> if (request.url.queryParameter("pageToken") == null) 200 to """
                    {"nextPageToken":"next","models":[
                       {"name":"models/gemini-9.9-flash-preview","supportedGenerationMethods":["generateContent"]},
                       {"name":"models/gemini-8.1-flash","supportedGenerationMethods":["embedContent"]},
                       {"name":"models/gemini-8.1-flash-image","supportedGenerationMethods":["generateContent"]},
                       {"name":"models/gemini-3.5-flash","supportedGenerationMethods":["generateContent"]}
                    ]}""".trimIndent() else 200 to """
                    {"models":[{"name":"models/gemini-4.2-flash-lite","supportedGenerationMethods":["generateContent"]}]}
                    """.trimIndent()
                other -> text("alternative")
                else -> error("Incompatible model was selected")
            }
        }
        repeat(2) {
            assertEquals(GeminiTextClient.Result.Success("alternative", false), client.generate("key", "prompt", 50, 100))
        }
        assertEquals(listOf(preferred, "models", "models", other, other), requests.map { it.url.pathSegments.last() })
        assertEquals(listOf("POST", "GET", "GET", "POST", "POST"), requests.map { it.method })
        val buffer = okio.Buffer()
        requests.last().body!!.writeTo(buffer)
        assertFalse(buffer.readUtf8().contains("thinkingLevel"))
    }

    @Test fun neverChangesModelOnQuotaOrPermissions() {
        for (status in listOf(401, 403, 429)) {
            requests.clear()
            val client = transport { status to "{}" }
            assertEquals(GeminiTextClient.Result.Failure(status), client.generate("key", "prompt", 50, 100))
            assertEquals(preferred, requests.single().url.pathSegments.last())
        }
    }

    @Test fun retriesDnsOnceWithoutChangingModel() {
        val client = transport {
            if (requests.size == 1) throw java.net.UnknownHostException()
            text("works")
        }
        assertEquals(GeminiTextClient.Result.Success("works", false), client.generate("key", "prompt", 50, 100))
        assertEquals(listOf(preferred, preferred), requests.map { it.url.pathSegments.last() })
    }

    @Test fun aReadTimeoutDoesNotReplayGeneration() {
        val client = transport { throw java.net.SocketTimeoutException() }
        val error = org.junit.Assert.assertThrows(java.net.SocketTimeoutException::class.java) {
            client.generate("key", "prompt", 50, 100)
        }
        assertEquals("NETWORK_TIMEOUT", GeminiTextClient.transportErrorCode(error))
        assertEquals(1, requests.size)
    }

    @Test fun aTimeoutInTheTruncationRetryKeepsThePartialAnswer() {
        val client = transport {
            if (requests.size == 1) text("usable", true) else throw java.net.SocketTimeoutException()
        }
        assertEquals(GeminiTextClient.Result.Success("usable", true), client.generate("key", "prompt", 50, 100))
        assertEquals(2, requests.size)
    }

    @Test fun malformedListPreservesTheOriginalError() {
        val client = transport { if (it.method == "POST") 503 to "{}" else 200 to "not json" }
        assertEquals(GeminiTextClient.Result.Failure(503), client.generate("key", "prompt", 50, 100))
        assertEquals(2, requests.size)
    }

    @Test fun retriesTruncatedResponseOnTheSameModelWithMoreOutputTokens() {
        val client = transport { text(if (requests.size == 1) "cut" else "full", requests.size == 1) }
        assertEquals(GeminiTextClient.Result.Success("full", false), client.generate("key", "prompt", 50, 100))
        assertTrue(requests.all { it.url.pathSegments.last() == preferred })
        val buffer = okio.Buffer()
        requests.last().body!!.writeTo(buffer)
        assertTrue(buffer.readUtf8().contains("\"maxOutputTokens\":100"))
    }
}
