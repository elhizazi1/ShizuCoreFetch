package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RatingInstallPolicyTest {
    @Test fun directInstallFromAnySourceQualifies() {
        assertTrue(RatingInstallPolicy.hasInstalledEdition("com.app.main", emptyList()) { it == "com.app.main" })
    }

    @Test fun installedAlternateEditionQualifiesWhenPrimaryIsMissing() {
        assertTrue(RatingInstallPolicy.hasInstalledEdition("com.app.main", listOf("com.app.fdroid", "com.app.play")) {
            it == "com.app.play"
        })
    }

    @Test fun noInstalledMatchBlocksRating() {
        val installed = setOf("com.app.different", "com.app.main.fake")
        assertFalse(RatingInstallPolicy.hasInstalledEdition("com.app.main", listOf("com.app.alt"), installed::contains))
    }

    @Test fun unknownPackagesCannotPermitRating() {
        assertFalse(RatingInstallPolicy.hasInstalledEdition("", listOf("", "  ")) { error("Must not query blank package") })
    }

    @Test fun checksDistinctPackagesAgainstCurrentDeviceState() {
        val checks = mutableListOf<String>()
        val installed = mutableSetOf("com.app.alt")
        fun check(): Boolean = RatingInstallPolicy.hasInstalledEdition("com.app.main", listOf("com.app.main", "com.app.alt")) {
            checks += it
            it in installed
        }
        assertTrue(check())
        assertEquals(listOf("com.app.main", "com.app.alt"), checks)
        installed.clear()
        assertFalse(check())
    }
}
