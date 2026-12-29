package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryInstalledPolicyTest {
    private data class Entry(val id: String, val pkg: String, val kind: String, val installed: Boolean = true)

    private fun unique(vararg entries: Entry) = LibraryInstalledPolicy.unique(
        entries.toList(), { it.installed }, { it.pkg }, { it.id }, { it.kind }
    ).map { it.id }

    @Test fun keepsTheStableEntryWhenABetaEntryHasTheSamePackage() {
        assertEquals(listOf("stable"), unique(Entry("beta", "dev.tweaker", "beta"), Entry("stable", "dev.tweaker", "stable")))
    }

    @Test fun listsEachInstalledPackageOnceAndSkipsNotInstalled() {
        assertEquals(
            listOf("a", "b"),
            unique(Entry("a", "p.a", "stable"), Entry("b", "p.b", "unconfirmed"), Entry("c", "p.c", "stable", installed = false),
                Entry("a2", "P.A", "pending"))
        )
    }

    @Test fun skipsPackagesAlreadyListedInUpdates() {
        val stable = Entry("stable", "dev.tweaker", "stable")
        val ids = LibraryInstalledPolicy.unique(
            listOf(stable, Entry("beta", "dev.tweaker", "beta"), Entry("other", "p.b", "stable")),
            { it.installed }, { it.pkg }, { it.id }, { it.kind }, listedInUpdates = listOf(stable)
        ).map { it.id }
        assertEquals(listOf("other"), ids)
    }

    @Test fun entriesWithoutAPackageAreKeptApart() {
        assertEquals(listOf("x", "y"), unique(Entry("x", "", "stable"), Entry("y", " ", "stable")))
    }
}
