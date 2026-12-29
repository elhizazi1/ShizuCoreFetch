package xyz.siwane.shizucorefetch.apkmanager

import java.io.File
import java.io.IOException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ApkDownloadStorageTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun installUsesItsOwnFileWithoutRequiringAPublicRename() {
        val cache = File(temp.root, "cache")
        var written: File? = null
        val first = stageApk(cache, null, {}) { staged ->
            written = staged
            staged.writeText("first")
        }
        val second = stageApk(cache, null, {}) { it.writeText("second") }
        assertEquals(written, first)
        assertEquals(cache, first.parentFile)
        assertNotEquals(first, second)
        assertEquals("first", first.readText())
        assertEquals("second", second.readText())
    }

    @Test fun libraryPublishesOnlyAfterVerification() {
        val library = File(temp.root, "library")
        val name = "Shizako-release.apk"
        val expected = File(library, name)
        val file = stageApk(library, name, { assertTrue(expected.isFile) }) { staged ->
            assertFalse(expected.exists())
            staged.writeText("verified")
            assertFalse(expected.exists())
        }
        assertEquals(expected, file)
        assertEquals("verified", file.readText())
        assertTrue(File(library, ".incoming").listFiles()!!.isEmpty())
    }

    @Test fun invalidDownloadPreservesPreviousLibraryFileAndRemovesPartial() {
        val library = temp.newFolder("saved")
        val original = File(library, "existing.apk").apply { writeText("previous") }
        assertThrows(IllegalArgumentException::class.java) {
            stageApk(library, original.name, { fail("unexpected success") }) {
                it.writeText("wrong package")
                throw IllegalArgumentException("APK package does not match catalog")
            }
        }
        assertEquals("previous", original.readText())
        assertTrue(File(library, ".incoming").listFiles()!!.isEmpty())
    }

    @Test fun interruptedInstallerDownloadLeavesNoPartial() {
        val cache = temp.newFolder("cache")
        assertThrows(IOException::class.java) {
            stageApk(cache, null, { fail("unexpected success") }) {
                it.writeText("partial")
                throw IOException("Connection closed")
            }
        }
        assertTrue(cache.listFiles()!!.isEmpty())
    }
}
