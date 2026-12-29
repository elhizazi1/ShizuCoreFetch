package xyz.siwane.shizucorefetch.data

import org.junit.Assert.*
import org.junit.Test

class StoreHomeSelectionTest {
    private data class App(val id: String, val configured: Boolean)
    @Test fun classicSelectionPrefersConfiguredAppsAndDoesNotDuplicateThem() {
        val apps = listOf(App("a", false), App("b", true), App("c", true), App("d", false))
        val (classic, compact) = StoreHomeSelection.split(apps, { it.id }, { it.configured })
        assertEquals(listOf("b", "c"), classic.map { it.id })
        assertEquals(listOf("a", "d"), compact.map { it.id })
        assertTrue(classic.map { it.id }.toSet().intersect(compact.map { it.id }.toSet()).isEmpty())
    }
    @Test fun fallbackIsBoundedAndAllUniqueAppsRemainAvailable() {
        val apps = listOf(App("a", false), App("a", false), App("b", false), App("c", false))
        val (classic, compact) = StoreHomeSelection.split(apps, { it.id }, { it.configured }, 2)
        assertEquals(listOf("a", "b"), classic.map { it.id })
        assertEquals(listOf("c"), compact.map { it.id })
    }
    @Test fun emptyCatalogIsSafe() {
        val (classic, compact) = StoreHomeSelection.split(emptyList<App>(), { it.id }, { it.configured })
        assertTrue(classic.isEmpty())
        assertTrue(compact.isEmpty())
    }
    @Test fun verifiedShelfMovesOnlyExactPublisherToTheStartWithoutLosingAnyApps() {
        val original = listOf("other/Essentials", "elhizazi1/Castix", "elhizazi10/Fork",
            "ELHIZAZI1/DrawixPRO", "another/Thor", "elhizazi1/RawanIDE")
        val ordered = StoreHomeSelection.prioritizeVerifiedPublisher(original) { it.substringBefore('/') }
        assertEquals(listOf("elhizazi1/Castix", "ELHIZAZI1/DrawixPRO", "elhizazi1/RawanIDE",
            "other/Essentials", "elhizazi10/Fork", "another/Thor"), ordered)
        assertEquals(original.toSet(), ordered.toSet())
        assertEquals(emptyList<String>(), StoreHomeSelection.prioritizeVerifiedPublisher(emptyList<String>()) { it })
    }

    @Test fun verifiedShelfIncludesBetaOnlyProjectsWithoutDuplicatingStableCards() {
        fun id(release: String) = "owner/repo" to release.substringBefore(':')
        val stable = listOf("stable:stable")
        val beta = listOf("stable:beta", "nxtpaper:beta", "nxtpaper:duplicate")
        assertEquals(listOf("stable:stable", "nxtpaper:beta"), StoreHomeSelection.verifiedShelf(stable, beta, ::id))
    }

    @Test fun betaOnlyVerifiedProjectsComeAfterOwnerAndBeforeOtherVerifiedProjects() {
        val input = listOf("another/Stable", "arazi/Beta", "elhizazi1/Drawix", "other/Stable")
        val ordered = StoreHomeSelection.prioritizeVerifiedPublisher(input, { it.endsWith("/Beta") }) { it.substringBefore('/') }
        assertEquals(listOf("elhizazi1/Drawix", "arazi/Beta", "another/Stable", "other/Stable"), ordered)
    }

}
