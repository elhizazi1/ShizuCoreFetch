package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingInstallIdentityTest {
    @Test fun sameNameIsTheSameApp() {
        assertTrue(PendingInstallIdentity.sameApp("InstallerX Revived", "InstallerX Revived", "InstallerX-Revived"))
        assertTrue(PendingInstallIdentity.sameApp("InstallerX", "InstallerX-Revived"))
    }

    @Test fun apkOfAnotherAppIsNotTheSameApp() {
        assertFalse(PendingInstallIdentity.sameApp("MT Manager", "shaders", "shaders"))
        assertFalse(PendingInstallIdentity.sameApp("Shizuku", "Shizuku Android 17 Patch", "shizuku-android17-patch-notes"))
    }

    @Test fun missingLabelIsNotInstalled() {
        assertFalse(PendingInstallIdentity.sameApp(null, "Anything"))
        assertFalse(PendingInstallIdentity.sameApp("", "Anything"))
    }
}
