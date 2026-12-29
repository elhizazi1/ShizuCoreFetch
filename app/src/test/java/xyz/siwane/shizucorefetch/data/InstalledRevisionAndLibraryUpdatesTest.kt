package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InstalledRevisionAndLibraryUpdatesTest {
    private val revision = InstalledRevisionCache.Revision(1, 2, 3, "3", "github", false, "ar")

    @Test fun reuseUnchangedRevisionButInvalidateForUpdateSourceAndSigner() {
        val cache = InstalledRevisionCache<Int>()
        var loads = 0
        fun read(value: InstalledRevisionCache.Revision) = cache.read("app.test", value) { ++loads }
        assertEquals(1, read(revision))
        assertEquals(1, read(revision))
        val update = revision.copy(lastUpdateAt = 10, versionCode = 4)
        assertEquals(2, read(update))
        assertEquals(3, read(update.copy(savedSource = "fdroid")))
        assertEquals(4, read(update.copy(inspectSigner = true)))
    }

    @Test fun forgettingRemovedPackagesPreventsStaleReuseOnReinstall() {
        val cache = InstalledRevisionCache<String>()
        assertEquals("old", cache.read("app.test", revision) { "old" })
        cache.retainPackages(setOf("app.other"))
        assertEquals("new", cache.read("app.test", revision) { "new" })
    }

    @Test fun badgeHidesZeroAndCapsAfter99() {
        assertNull(LibraryUpdatePolicy.badgeText(0))
        assertEquals("1", LibraryUpdatePolicy.badgeText(1))
        assertEquals("99", LibraryUpdatePolicy.badgeText(99))
        assertEquals("99+", LibraryUpdatePolicy.badgeText(100))
    }

    @Test fun countOnlyDistinctRealAvailableUpdates() {
        val apps = listOf("github", "fdroid", "pending", "installed", "busy", "hidden", "second", "unknown")
        val states = mapOf(
            "github" to InstallUiState.Update,
            "fdroid" to InstallUiState.Update,
            "pending" to InstallUiState.Install,
            "installed" to InstallUiState.Open,
            "busy" to InstallUiState.Downloading(0.5f),
            "hidden" to InstallUiState.Update,
            "second" to InstallUiState.Update
        )
        val selected = LibraryUpdatePolicy.uniqueAvailable(apps, states, setOf("hidden"), { it }) { id ->
            if (id == "github" || id == "fdroid") "app.duplicate" else "app.$id"
        }
        assertEquals(listOf("github", "second"), selected)
        assertEquals("2", LibraryUpdatePolicy.badgeText(selected.size))
    }
}
