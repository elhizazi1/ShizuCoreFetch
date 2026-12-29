package xyz.siwane.shizucorefetch.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class CatalogGitHubStatsTest {
    private val apk = "https://github.com/example/store/releases/download/v3/phone.apk"

    @Test fun countsOnlyTheDisplayedApkNotOtherAssets() {
        val response = JSONObject("""
            {"tag_name":"v3","draft":false,"assets":[
              {"browser_download_url":"${apk.replace("phone.apk", "tv.apk")}","download_count":900},
              {"browser_download_url":"$apk","download_count":42}
            ]}
        """.trimIndent())
        assertEquals(42, CatalogGitHubStats.assetDownloads(response, "v3", apk))
        assertNull(CatalogGitHubStats.assetDownloads(response, "v2", apk))
        assertNull(CatalogGitHubStats.assetDownloads(response, "v3", apk.replace("phone.apk", "beta.apk")))
        response.put("draft", true)
        assertNull(CatalogGitHubStats.assetDownloads(response, "v3", apk))
    }

    @Test fun zeroIsDifferentFromAMissingCount() {
        val response = JSONObject("""{"tag_name":"v3","assets":[{"browser_download_url":"$apk","download_count":0}]}""")
        assertEquals(0, CatalogGitHubStats.assetDownloads(response, "v3", apk))
        response.getJSONArray("assets").getJSONObject(0).remove("download_count")
        assertNull(CatalogGitHubStats.assetDownloads(response, "v3", apk))
    }

    @Test fun exactAssetIdentityNormalizesRepositoryCaseButNotTheFileOrTag() {
        val enrolled = CatalogGitHubStats.assetIdentity(apk)
        assertEquals(enrolled, CatalogGitHubStats.assetIdentity(apk.replace("example/store", "Example/Store")))
        assertFalse(enrolled == CatalogGitHubStats.assetIdentity(apk.replace("phone.apk", "Phone.apk")))
        assertFalse(enrolled == CatalogGitHubStats.assetIdentity(apk.replace("/v3/", "/V3/")))
        assertNull(CatalogGitHubStats.assetIdentity("$apk?other=1"))
        assertNull(CatalogGitHubStats.assetIdentity(apk.replace("github.com", "f-droid.org")))
        assertNull(CatalogGitHubStats.assetIdentity(apk.replace("github.com", "github.com:8443")))
        assertNull(CatalogGitHubStats.assetIdentity(apk.replace("github.com", "token@github.com")))
    }

    @Test fun rollingQuotaLeavesMostPublicRequestsForTheRestOfTheApp() {
        var now = 1_000_000L
        val budget = CatalogGitHubRequestBudget({ now }, perHour = 3, perMinute = 2)
        assertTrue(budget.tryTake())
        assertTrue(budget.tryTake())
        assertFalse(budget.tryTake())
        now += 60_000L
        assertTrue(budget.tryTake())
        assertFalse(budget.tryTake())
        now += 3_600_000L
        assertTrue(budget.tryTake())
    }

    @Test fun serverQuotaStopsNewLookupsUntilResetOrRetryAfter() {
        var now = 1_000_000L
        val budget = CatalogGitHubRequestBudget({ now })
        budget.observe(code = 200, remaining = 7, resetEpochSeconds = 1100, retrySeconds = null)
        assertFalse(budget.tryTake())
        now += 100_000L
        assertTrue(budget.tryTake())
        budget.observe(code = 429, remaining = null, resetEpochSeconds = null, retrySeconds = 60)
        assertFalse(budget.tryTake())
        now += 60_000L
        assertTrue(budget.tryTake())
    }

    @Test fun concurrentCardsForOneAssetOnlyRequestItOnce() = runBlocking {
        withTimeout(2_000) {
            val cache = CatalogMetricCache<Int>(canStart = { true })
            val firstLoad = CompletableDeferred<Unit>()
            val reply = CompletableDeferred<Int>()
            var requests = 0
            val cards = (1..8).map {
                async {
                    cache.load("owner/app:v2") {
                        requests++
                        firstLoad.complete(Unit)
                        reply.await()
                    }
                }
            }
            firstLoad.await()
            reply.complete(42)
            assertEquals(List(8) { 42 }, cards.awaitAll())
            assertEquals(1, requests)
            assertEquals(42, cache.load("owner/app:v2") { error("Unnecessary request") })
        }
    }

    @Test fun absentValueIsNegativeCachedAndExistingCountsSurviveFailedRefresh() = runBlocking {
        var now = 1_000_000L
        val cache = CatalogMetricCache<Int>(canStart = { true }, now = { now }, normalTtlMs = 1000, retryTtlMs = 500)
        assertNull(cache.load("bad") { null })
        assertNull(cache.load("bad") { error("Unnecessary retry") })
        assertEquals(21, cache.load("good") { 21 })
        now += 1100
        assertEquals(21, cache.load("good") { null })
        assertEquals(21, cache.load("good") { error("Unnecessary retry") })
    }

    @Test fun readsOnlyWellFormedRepositoryTopics() {
        val repo = JSONObject("""{"topics":["shizuku","app-manager","Bad Topic","shizuku",7,"apk"]}""")
        assertEquals(listOf("shizuku", "app-manager", "apk"), CatalogGitHubStats.topicsOf(repo))
        assertEquals(emptyList<String>(), CatalogGitHubStats.topicsOf(JSONObject("{}")))
    }
}
