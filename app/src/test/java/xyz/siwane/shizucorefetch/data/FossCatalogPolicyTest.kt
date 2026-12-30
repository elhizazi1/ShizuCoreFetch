package xyz.siwane.shizucorefetch.data

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class FossCatalogPolicyTest {
    private fun catalog(withPolicy: Boolean, ids: String = "[]") = """
        {"schemaVersion":1,"generatedAt":"2026-12-29T23:00:00Z",
         "apps":[{"package":"org.example.allowed","name":"Allowed"},
                 {"package":"org.example.blocked","name":"Blocked"}]
         ${if (withPolicy) ""","moderation":{"schemaVersion":1,"blockedAppIds":$ids}""" else ""}}
    """.trimIndent()

    @Test fun standardStillAcceptsExistingCatalog() {
        assertEquals(2, CoreFetchCatalog.decodeBase(catalog(false)).apps.size)
    }

    @Test fun fossRequiresExplicitPolicyAndFiltersExactIds() {
        val original = CoreFetchCatalog.decodeBase(catalog(false)).apps
        val id = original.single { it.packageName == "org.example.blocked" }.id
        val approved = org.json.JSONArray().put(AppBanKeys.normalize(id)).toString()
        val filtered = CoreFetchCatalog.decodeBase(catalog(true, approved), requireModeration = true)
        assertEquals(listOf("org.example.allowed"), filtered.apps.map { it.packageName })
        assertEquals(2, CoreFetchCatalog.decodeBase(catalog(true), requireModeration = true).apps.size)
        assertTrue(runCatching { CoreFetchCatalog.decodeBase(catalog(false), requireModeration = true) }.isFailure)
    }

    @Test fun malformedPolicyCannotBeTreatedAsEmpty() {
        assertTrue(runCatching { FossCatalogPolicy.blockedAppIds(JSONObject("""{"moderation":{"schemaVersion":1,"blockedAppIds":[null]}}""")) }.isFailure)
        assertTrue(runCatching { FossCatalogPolicy.blockedAppIds(JSONObject("""{"moderation":{"schemaVersion":2,"blockedAppIds":[]}}""")) }.isFailure)
        assertTrue(runCatching { FossCatalogPolicy.blockedAppIds(JSONObject("""{"moderation":{"schemaVersion":1,"blockedAppIds":["invalid id"]}}""")) }.isFailure)
    }

    @Test fun cachedSupplementIsAlsoFiltered() = runBlocking {
        val companion = """<script type="application/json" id="cfPendingData">{"generatedAt":"2026-12-29T23:00:00Z","apps":[{"package":"org.example.pending","pendingReview":true}]}</script>"""
        val old = CoreFetchCatalog.decode(catalog(false), companion).apps
        val id = old.single { it.packageName == "org.example.pending" }.id
        val approved = org.json.JSONArray().put(AppBanKeys.normalize(id)).toString()
        val frames = mutableListOf<List<StoreAppDto>>()
        val result = refreshCoreFetch({ catalog(true, approved) }, { companion }, "2026-12-29T23:00:00Z",
            old, requireModeration = true) { frames += it }
        assertTrue(frames.all { rows -> rows.none { it.packageName == "org.example.pending" } })
        assertTrue(result.apps.none { it.packageName == "org.example.pending" })
    }
}
