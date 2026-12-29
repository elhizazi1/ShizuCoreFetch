package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogHomeRankingTest {
    private data class App(val id: String, val stable: Boolean = true, val timestamp: Long = 0L, val metric: Int? = null)

    @Test fun latestUsesDatedStableAppsInDescendingOrder() {
        val items = listOf(
            App("old", timestamp = 100),
            App("unknown"),
            App("beta", stable = false, timestamp = 700),
            App("latest", timestamp = 500),
            App("middle", timestamp = 300)
        )
        assertEquals(listOf("latest", "middle", "old"), CatalogHomeRanking.latestStable(items, App::stable, App::timestamp).map(App::id))
    }

    @Test fun ranksReportedCountsIncludingZeroAndKeepsUnknownAtEnd() {
        val items = listOf(App("unknown"), App("zero", metric = 0), App("first", metric = 24), App("second", metric = 4))
        assertEquals(listOf("first", "second", "zero", "unknown"), CatalogHomeRanking.byReportedCount(items, App::metric).map(App::id))
    }

    @Test fun sameCountPreservesExistingOrderAndEmptyInputStaysEmpty() {
        val items = listOf(App("b", metric = 7), App("a", metric = 7))
        assertEquals(items, CatalogHomeRanking.byReportedCount(items, App::metric))
        assertEquals(emptyList<App>(), CatalogHomeRanking.byReportedCount(emptyList(), App::metric))
    }
}
