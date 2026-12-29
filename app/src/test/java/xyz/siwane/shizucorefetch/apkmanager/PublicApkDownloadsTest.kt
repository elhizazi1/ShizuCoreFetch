package xyz.siwane.shizucorefetch.apkmanager

import java.io.IOException
import org.junit.Assert.*
import org.junit.Test

class PublicApkDownloadsTest {
    @Test fun copyFinishesBeforeTheApkBecomesVisible() {
        val actions = mutableListOf<String>()
        val item = publishPendingApk<String>(
            create = { actions += "create"; "download-item" },
            write = { actions += "copy:$it" },
            publish = { actions += "show:$it" },
            rollback = { actions += "remove:$it" }
        )
        assertEquals("download-item", item)
        assertEquals(listOf("create", "copy:download-item", "show:download-item"), actions)
    }

    @Test fun failedCopyRemovesThePendingItemWithoutPublishingIt() {
        val actions = mutableListOf<String>()
        val original = IOException("out of storage")
        val e = assertThrows(IOException::class.java) {
            publishPendingApk<String>(
                create = { "pending" },
                write = { throw original },
                publish = { actions += "visible" },
                rollback = { actions += "remove:$it" }
            )
        }
        assertSame(original, e)
        assertEquals(listOf("remove:pending"), actions)
    }

    @Test fun failureToPublishRetainsAndroidErrorAndRollsBack() {
        val original = SecurityException("commit denied")
        val cleanup = IOException("rollback error")
        val e = assertThrows(SecurityException::class.java) {
            publishPendingApk<String>(
                create = { "pending" },
                write = {},
                publish = { throw original },
                rollback = { throw cleanup }
            )
        }
        assertSame(original, e)
        assertSame(cleanup, e.suppressed.single())
    }
}
