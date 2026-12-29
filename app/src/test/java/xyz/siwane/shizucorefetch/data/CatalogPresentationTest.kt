package xyz.siwane.shizucorefetch.data
import org.junit.Assert.assertEquals
import org.junit.Test
class CatalogPresentationTest {
    @Test fun onlyExplicitKindsAreClassified() {
        assertEquals("", CatalogPresentation.kind(""))
        assertEquals("", CatalogPresentation.kind("shizuku"))
        for (kind in listOf("primary", "optional", "secondary")) assertEquals(kind, CatalogPresentation.kind(kind))
    }
    @Test fun languageNamesDoNotPretendToBeFunctionalCategories() {
        for (category in listOf("Kotlin", "HTML", "Batchfile")) {
            assertEquals("Uncategorized", CatalogPresentation.category(category, false))
            assertEquals("غير مصنّف", CatalogPresentation.category(category, true))
        }
        assertEquals("Network", CatalogPresentation.category("Network", false))
    }
    @Test fun pendingIsDifferentFromVerifiedButUnclassified() {
        assertEquals("unclassified", CatalogPresentation.badgeState("", ""))
        assertEquals("pending", CatalogPresentation.badgeState("", "unresolved"))
        assertEquals("primary", CatalogPresentation.badgeState("primary", "pending"))
        assertEquals("unclassified", CatalogPresentation.badgeState("", "verified"))
        assertEquals("optional", CatalogPresentation.badgeState("optional", "verified"))
    }
    @Test fun experimentalBelongsToUnknownDependencyWithoutClaimingVerifiedUse() {
        assertEquals(true, CatalogPresentation.matchesDependencyFilter("beta", "", "pending", "unclassified"))
        assertEquals(false, CatalogPresentation.matchesDependencyFilter("beta", "primary", "", "primary"))
        assertEquals(false, CatalogPresentation.matchesDependencyFilter("pending", "", "pending", "unclassified"))
        assertEquals(true, CatalogPresentation.matchesDependencyFilter("stable", "optional", "", "optional"))
        assertEquals(true, CatalogPresentation.matchesDependencyFilter("stable", "", "", "unclassified"))
    }

}
