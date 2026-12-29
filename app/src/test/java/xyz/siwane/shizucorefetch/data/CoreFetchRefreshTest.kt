package xyz.siwane.shizucorefetch.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreFetchRefreshTest {
    private fun catalog(generation: String) = """
        {"schemaVersion":1,"generatedAt":"$generation","apps":[{"package":"org.example.phone","name":"Phone"}],
         "providers":[{"package":"org.example.provider","repository":"Example/Provider","providerKind":"official"}]}
    """.trimIndent()

    private fun html(generation: String) = """
        <script type="application/json" id="cfPendingData">
        {"generatedAt":"$generation","apps":[{"package":"org.example.pending","pendingReview":true}],
          "betaApps":[{"package":"org.example.beta","betaRelease":true,"repository":"Example/Beta",
           "apk":{"download":"https://github.com/Example/Beta/releases/download/v2-beta/beta.apk"}}]}
        </script>
    """.trimIndent()

    @Test fun stableAndProviderArePublishedBeforeCompanionOnColdStart() = runBlocking {
        withTimeout(2_000) {
            val companionReply = CompletableDeferred<String>()
            val firstFrame = CompletableDeferred<List<StoreAppDto>>()
            val frames = mutableListOf<List<String>>()
            val refresh = async {
                refreshCoreFetch({ catalog("now") }, { assertTrue(firstFrame.isCompleted); companionReply.await() }, null, null) { rows ->
                    frames += rows.map { it.sectionKind }
                    firstFrame.complete(rows)
                }
            }
            assertEquals(listOf("stable", "provider"), firstFrame.await().map { it.sectionKind })
            assertFalse(refresh.isCompleted)
            companionReply.complete(html("now"))
            val result = refresh.await()
            assertTrue(result.hasSupplement)
            assertEquals(listOf("stable", "provider", "pending", "beta"), result.apps.map { it.sectionKind })
            assertEquals(2, frames.size)
        }
    }

    @Test fun oldCompanionNeverLeaksIntoNewSnapshot() = runBlocking {
        val oldRows = CoreFetchCatalog.decode(catalog("old"), html("old")).apps
        val frames = mutableListOf<List<String>>()
        val result = refreshCoreFetch({ catalog("new") }, { html("old") }, "old", oldRows) { rows ->
            frames += rows.map { it.sectionKind }
        }
        assertFalse(result.hasSupplement)
        assertEquals(listOf(listOf("stable", "provider")), frames)
    }

    @Test fun matchingCachedCompanionCanSurviveUnavailableHtml() = runBlocking {
        val oldRows = CoreFetchCatalog.decode(catalog("now"), html("now")).apps
        val result = refreshCoreFetch({ catalog("now") }, { throw java.io.IOException("offline") }, "now", oldRows) {}
        assertEquals(oldRows, result.apps)
        assertFalse(result.hasSupplement)
    }
    @Test fun warmRefreshSignalsEvenWithIdenticalCardsAndSlowCompanion() = runBlocking {
        withTimeout(2_000) {
            val cached = CoreFetchCatalog.decode(catalog("now"), null).apps
            val companion = CompletableDeferred<String?>()
            val primary = CompletableDeferred<Unit>()
            val job = async {
                refreshCoreFetch({ catalog("now") }, { companion.await() }, "now", cached,
                    onPrimaryReady = { primary.complete(Unit); Unit }) {
                    assertEquals(cached, it)
                }
            }
            primary.await()
            assertFalse(job.isCompleted)
            companion.complete(null)
            assertEquals(cached, job.await().apps)
        }
    }

    @Test fun verifiedSameGenerationSupplementDoesNotRefetchAndStillSignalsPrimary() = runBlocking {
        val cached = CoreFetchCatalog.decode(catalog("now"), html("now")).apps
        var signaled = false
        val result = refreshCoreFetch({ catalog("now") }, { error("Should reuse matching companion") },
            "now", cached, cachedSupplementReady = true, onPrimaryReady = { signaled = true }) {}
        assertTrue(signaled)
        assertTrue(result.hasSupplement)
        assertEquals(cached, result.apps)
    }

    @Test fun aFailedPrimaryDoesNotSignalReadyFromStaleCache() = runBlocking {
        val cached = CoreFetchCatalog.decode(catalog("now"), html("now")).apps
        var signaled = false
        try {
            refreshCoreFetch({ throw java.io.IOException("offline") }, { error("Should not start companion") },
                "now", cached, cachedSupplementReady = true, onPrimaryReady = { signaled = true }) {}
            throw AssertionError("Expected primary error")
        } catch (e: java.io.IOException) {
            assertEquals("offline", e.message)
        }
        assertFalse(signaled)
    }
}
