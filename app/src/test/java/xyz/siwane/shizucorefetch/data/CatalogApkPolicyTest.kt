package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Test
import xyz.siwane.shizucorefetch.data.CatalogApkPolicy.Action

class CatalogApkPolicyTest {
    private fun action(
        role: String = "optional", status: String = "", pkg: String = "example.app",
        tag: String = "v2.5", file: String = "app.apk", tv: Boolean = false
    ) = CatalogApkPolicy.action(role, status, pkg, tag, "https://github.com/example/app/releases/download/v2.5/$file", tv)

    @Test fun stableClassifiedPhonePackagesInstall() {
        for (role in listOf("primary", "mandatory", "optional", "secondary")) assertEquals(Action.INSTALL, action(role))
    }

    @Test fun betaAndUnknownDependencyAreOnlyDownloaded() {
        assertEquals(Action.DOWNLOAD, action(role = "unclassified"))
        assertEquals(Action.DOWNLOAD, action(status = "pending"))
        assertEquals(Action.DOWNLOAD, action(tag = "v2.6-beta2"))
        assertEquals(Action.DOWNLOAD, action(file = "app-rc2.apk"))
        assertEquals(Action.DOWNLOAD, action(pkg = ""))
        assertEquals(Action.DOWNLOAD, action(tag = ""))
    }

    @Test fun formFactorMismatchCannotInstall() {
        assertEquals(Action.DOWNLOAD, action(file = "app-androidtv.apk"))
        assertEquals(Action.DOWNLOAD, action(pkg = "example.app.tv"))
        assertEquals(Action.INSTALL, action(file = "app-tv.apk", tv = true))
        assertEquals(Action.DOWNLOAD, action(file = "app-phone.apk", tv = true))
        assertEquals(Action.DOWNLOAD, action(file = "app.apk", tv = true))
    }

    @Test fun noApkOrRejectedArtifactGetsNoAction() {
        assertEquals(Action.NONE, action(file = "app.zip"))
        assertEquals(Action.NONE, action(status = "ineligible"))
        assertEquals(Action.NONE, action(file = "app-debug.apk"))
        assertEquals(Action.NONE, CatalogApkPolicy.action("optional", "", "example.app", "v2.5", "http://example.org/app.apk", false))
    }
}
