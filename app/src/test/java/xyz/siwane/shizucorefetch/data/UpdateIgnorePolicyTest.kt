package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateIgnorePolicyTest {
    private val pkg = "com.example.app"
    private fun rule(code: Long = 15, name: String = "2.5.4", tag: String = "v2.5.4", all: Boolean = false) =
        requireNotNull(UpdateIgnorePolicy.rule(pkg, code, name, tag, all))
    private fun matches(saved: IgnoredUpdateRule, code: Long, name: String = "2.5.4", tag: String = "v2.5.4", packageName: String = pkg) =
        UpdateIgnorePolicy.matches(mapOf(saved.packageName to saved), packageName, code, name, tag)

    @Test fun oneVersionMatchesSameCodeAcrossCatalogSources() {
        val saved = rule()
        assertTrue(matches(saved, 15, "different display name", "release"))
        assertFalse(matches(saved, 16, "2.5.5", "v2.5.5"))
        assertFalse(matches(saved, 14))
        assertFalse(matches(saved, 15, packageName = "com.example.other"))
    }

    @Test fun allVersionsRemainIgnoredUntilResumed() {
        val saved = rule(all = true)
        assertTrue(matches(saved, 15))
        assertTrue(matches(saved, 16))
        assertTrue(matches(saved, 0, "", ""))
        assertFalse(UpdateIgnorePolicy.matches(emptyMap(), pkg, 15, "", ""))
    }

    @Test fun namesAndTagsAreFallbacksOnlyWhenCodeIsUnavailable() {
        val byName = rule(0)
        assertTrue(matches(byName, 0, tag = "different tag"))
        assertFalse(matches(byName, 0, "2.5.5", "v2.5.5"))
        val byTag = rule(0, "", "v2.5.4")
        assertTrue(matches(byTag, 0, "", "v2.5.4"))
        assertFalse(matches(byTag, 0, "", "v2.5.5"))
        assertNull(UpdateIgnorePolicy.rule(pkg, 0, "", "", false))
        assertNull(UpdateIgnorePolicy.rule("", 15, "2.5.4", "v2.5.4", true))
    }

    @Test fun rulesSurvivePersistenceAndCanBeRemoved() {
        val other = requireNotNull(UpdateIgnorePolicy.rule("com.example.other", 0, "", "", true))
        val saved = mapOf(pkg to rule(), other.packageName to other)
        assertEquals(saved, UpdateIgnorePolicy.decode(UpdateIgnorePolicy.encode(saved)))
        assertEquals(mapOf(other.packageName to other),
            UpdateIgnorePolicy.decode(UpdateIgnorePolicy.encode(saved - pkg)))
        assertTrue(UpdateIgnorePolicy.decode(setOf("", "bad", "\t*\t")).isEmpty())
    }

    @Test fun ignoredVersionDoesNotAppearInUpdateBadgeButNextReleaseDoes() {
        val saved = mapOf(pkg to rule())
        fun available(code: Long): List<String> {
            val state = UpdateIgnorePolicy.visibleState(InstallUiState.Update,
                UpdateIgnorePolicy.matches(saved, pkg, code, "", ""))
            return LibraryUpdatePolicy.uniqueAvailable(listOf(pkg), mapOf(pkg to state), emptySet(), { it }) { it }
        }
        assertTrue(available(15).isEmpty())
        assertEquals(listOf(pkg), available(16))
        assertNull(LibraryUpdatePolicy.badgeText(available(15).size))
        assertEquals("1", LibraryUpdatePolicy.badgeText(available(16).size))
    }

    @Test fun onlyAnUpdatePromptIsSuppressed() {
        assertEquals(InstallUiState.Open, UpdateIgnorePolicy.visibleState(InstallUiState.Update, true))
        assertEquals(InstallUiState.Update, UpdateIgnorePolicy.visibleState(InstallUiState.Update, false))
        assertEquals(InstallUiState.Install, UpdateIgnorePolicy.visibleState(InstallUiState.Install, true))
        assertEquals(InstallUiState.Downloading(0.5f), UpdateIgnorePolicy.visibleState(InstallUiState.Downloading(0.5f), true))
        assertEquals(InstallUiState.Installing, UpdateIgnorePolicy.visibleState(InstallUiState.Installing, true))
    }
}
