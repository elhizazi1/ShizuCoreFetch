package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailsRecommendationsTest {
    private val target = app("current", "com.example.current", setOf("system"), listOf("service-monitor", "shizuku", "android"), mode = "primary")

    private fun app(
        id: String,
        pkg: String = "com.example.$id",
        categories: Set<String> = emptySet(),
        topics: List<String> = emptyList(),
        mode: String = "",
        section: String = "stable",
        repo: String = ""
    ) = DetailsRecommendations.App(id, pkg, repo, categories, topics, mode, section)

    @Test fun prioritizeFunctionalMatchesThenModeThenStableFallback() {
        val catalog = listOf(
            app("general", topics = listOf("shizuku", "android")),
            app("mode", mode = "primary"),
            app("category", categories = setOf(" SYSTEM ")),
            app("topic", topics = listOf("SERVICE-MONITOR"))
        )
        assertEquals(listOf("topic", "category", "mode", "general"), select(catalog))
    }

    @Test fun excludesCurrentPackageBannedAndUnstable() {
        val catalog = listOf(target, app("own-copy", "COM.EXAMPLE.CURRENT"),
            app("beta", section = "beta"), app("pending", section = "pending"),
            app("provider", section = "provider"), app("blocked"), app("allowed"))
        assertEquals(listOf("allowed"), select(catalog, excluded = setOf("blocked")))
    }

    @Test fun knownDistinctAppsInSameRepositoryRemainEligible() {
        val current = target.copy(repository = "dev/project")
        val catalog = listOf(app("maybe-current", pkg = "", repo = "DEV/PROJECT"),
            app("definitely-different", repo = "dev/project"))
        assertEquals(listOf("definitely-different"), DetailsRecommendations.select(current, catalog, emptySet(), 1))
    }

    @Test fun samePackageFromDifferentStoresAppearsOnlyOnce() {
        val catalog = listOf(app("github", "com.example.same", setOf("system")),
            app("fdroid", "com.example.same"), app("other"))
        assertEquals(listOf("github", "other"), select(catalog))
    }

    @Test fun stableWithinVisitVariedAcrossVisitsAndNeverMoreThanSix() {
        val catalog = (1..14).map { app("related$it", categories = setOf("system")) }
        val first = select(catalog, 123)
        assertEquals(6, first.size)
        assertEquals(6, first.toSet().size)
        assertEquals(first, select(catalog.reversed(), 123))
        assertTrue((124L..130L).any { select(catalog, it).toSet() != first.toSet() })
        assertFalse(first.contains(target.id))
    }

    @Test fun doesNotInventRecommendationsFromEmptyCatalog() {
        assertTrue(select(emptyList()).isEmpty())
    }

    private fun select(catalog: List<DetailsRecommendations.App>, seed: Long = 1, excluded: Set<String> = emptySet()) =
        DetailsRecommendations.select(target, catalog, excluded, seed)
}
