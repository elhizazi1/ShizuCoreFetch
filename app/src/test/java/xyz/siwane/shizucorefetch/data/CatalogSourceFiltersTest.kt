package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogSourceFiltersTest {
    @Test fun realMultipleDistributionsCanMatchTheirOwnFilters() {
        val choices = listOf(
            CatalogReleaseChoice(source = "github", apkUrl = "https://github.com/org/app/releases/download/v1/base.apk"),
            CatalogReleaseChoice(source = "fdroid", apkUrl = "https://f-droid.org/repo/org.app_1.apk"),
            CatalogReleaseChoice(source = "google_play", playUrl = "https://play.google.com/store/apps/details?id=org.app")
        )
        for (source in listOf("github", "fdroid", "google_play")) {
            assertTrue(CatalogSourceFilters.matches("open_source", choices, "", source, true))
        }
        assertFalse(CatalogSourceFilters.matches("open_source", choices, "", "izzy", true))
        assertFalse(CatalogSourceFilters.matches("source_available", choices, "", "github", true))
        assertTrue(CatalogSourceFilters.matches("source_available", choices, "", "github", false))
        assertTrue(CatalogSourceFilters.matches("open_source", emptyList(), "", "", true))
    }

    @Test fun sourceOnlyFallbackUsesReleaseListingsNotJustRepositoryNames() {
        assertEquals("", CatalogSourceFilters.listingSource("https://github.com/org/app"))
        assertEquals("", CatalogSourceFilters.listingSource("https://github.com@wrong.example/org/app/releases"))
        val github = CatalogSourceFilters.listingSource("https://github.com/org/app/releases/tag/v1")
        assertTrue(CatalogSourceFilters.matches("source_unverified", emptyList(), github, "github", false))
        val izzy = CatalogSourceFilters.listingSource("https://apt.izzysoft.de/fdroid/index/apk/org.app")
        assertEquals("izzy", izzy)
        val mirror = CatalogReleaseChoice(source = izzy, apkUrl = "https://apt.izzysoft.de/fdroid/repo/org.app_1.apk")
        assertFalse(CatalogSourceFilters.matches("open_source", listOf(mirror), github, "github", false))
        assertTrue(CatalogSourceFilters.matches("open_source", listOf(mirror), github, "izzy", true))
    }

    @Test fun publicFeedMakesSourceFieldsAvailableInTheApp() {
        val catalog = """
          {"schemaVersion":1,"apps":[{"package":"org.example.test","name":"Test","repository":"Dev/App",
           "sourceType":"open_source","releaseUrl":"https://github.com/Dev/App/releases/tag/v1","releaseTag":"v1",
           "apk":{"download":"https://github.com/Dev/App/releases/download/v1/test.apk"}}]}
        """.trimIndent()
        val app = CoreFetchCatalog.decode(catalog,null).apps.single()
        assertEquals("open_source", app.catalogSourceType)
        assertEquals("github", app.catalogListingSource)
        assertTrue(CatalogSourceFilters.matches(app.catalogSourceType, app.releaseChoices, app.catalogListingSource, "github", true))
    }
    @Test fun multiSourceBadgeOrderPrefersTheActiveFilterThenExactPrimary() {
        val github = CatalogReleaseChoice(source = "github", apkUrl = "https://github.com/team/app/releases/download/v1/a.apk")
        val variant = github.copy(apkUrl = "https://github.com/team/app/releases/download/v1/b.apk")
        val fdroid = CatalogReleaseChoice(source = "fdroid", apkUrl = "https://f-droid.org/repo/foo.app_1.apk")
        val choices = listOf(github, variant, fdroid, CatalogReleaseChoice(source = "google_play"))
        assertEquals(listOf("github", "fdroid"), CatalogSourceFilters.sources(choices, "", github.apkUrl))
        assertEquals(listOf("fdroid", "github"), CatalogSourceFilters.sources(choices, "", github.apkUrl, "fdroid"))
        assertEquals(listOf("github", "fdroid"), CatalogSourceFilters.sources(choices, "", github.apkUrl, "google_play"))
        assertEquals(listOf("fdroid"), CatalogSourceFilters.sources(listOf(fdroid), "github"))
        assertFalse(CatalogSourceFilters.matches("",listOf(fdroid),"github","github",false))
    }

    @Test fun blockerUsesExistingPlayListingRatherThanInferringAStoreFromItsName() {
        val raw = """
          {"schemaVersion":1,"apps":[{"package":"com.merxury.blocker","name":"Blocker",
           "repository":"lihenggui/blocker","releaseTag":"v2.0",
           "apk":{"download":"https://github.com/lihenggui/blocker/releases/download/v2.0/blocker.apk"},
           "googlePlay":{"package":"com.merxury.blocker","url":"https://play.google.com/store/apps/details?id=com.merxury.blocker"}}]}
        """.trimIndent()
        val app = CoreFetchCatalog.decode(raw,null).apps.single()
        assertEquals(listOf("google_play", "github"),
            CatalogSourceFilters.sources(app.releaseChoices, app.catalogListingSource, app.apkUrl, "google_play"))
        assertFalse(CatalogSourceFilters.matches("",app.releaseChoices,app.catalogListingSource,"fdroid",false))
    }
}
