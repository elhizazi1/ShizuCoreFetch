package xyz.siwane.shizucorefetch.data

import org.junit.Assert.*
import org.junit.Test

class InstallStateResolverTest {
    private val wrong = InstalledAppInfo("com.android.sharedstoragebackup", "DSHA", "1.2", 1)
    private val right = InstalledAppInfo("com.dsh.client", "DSHA", "1.2", 1)
    @Test fun nameCannotSelectWrongPackage() {
        val result = InstallStateResolver.resolve("DSHA", right.packageName, wrong.packageName, "1.2", mapOf(wrong.packageName to wrong), mapOf("dsha" to wrong))
        assertNull(result.matchedPackageName)
        assertEquals(InstallUiState.Install, result.state)
    }
    @Test fun noIdentityCannotMatchName() {
        assertNull(InstallStateResolver.resolve("DSHA", "", null, "1.2", mapOf(wrong.packageName to wrong), mapOf("dsha" to wrong)).matchedPackageName)
    }
    @Test fun versionSubstringIsNotEquality() {
        val result = InstallStateResolver.resolve("DSHA", right.packageName, null, "1.20", mapOf(right.packageName to right), emptyMap())
        assertEquals(InstallUiState.Update, result.state)
    }
    @Test fun thorAndVersionOrdering() {
        val cases = listOf(
            Triple("v1.98.0", "1.98.1", false),
            Triple("v1.98.1", "1.98.1", false),
            Triple("v1.98.2", "1.98.1", true),
            Triple("1.98", "1.98.0", false),
            Triple("1.10", "1.9", true),
            Triple("1.2", "1.20", false),
            Triple("latest", "1.2", false),
            Triple("2.0-beta", "1.2", false),
            Triple("1.2+build.5", "1.2+build.4", false)
        )
        for ((remote, installed, expected) in cases) {
            val thor = InstalledAppInfo("com.valhalla.thor", "Thor", installed, 1981)
            val result = InstallStateResolver.resolve("Thor", thor.packageName, null, remote, mapOf(thor.packageName to thor), emptyMap())
            assertEquals("$remote / $installed", if (expected) InstallUiState.Update else InstallUiState.Open, result.state)
        }
    }

    @Test fun apkVersionCodeWinsOverDecoratedTag() {
        val installed = InstalledAppInfo("me.external.app", "Different label", "3.0-beta", 120)
        val packages = mapOf(installed.packageName to installed)
        assertEquals(InstallUiState.Update, InstallStateResolver.resolve("RepositoryName", installed.packageName, null,
            "release-android", packages, emptyMap(), remoteVersionCode = 121).state)
        assertEquals(InstallUiState.Open, InstallStateResolver.resolve("RepositoryName", installed.packageName, null,
            "v999.0", packages, emptyMap(), remoteVersionCode = 120).state)
        assertEquals(InstallUiState.Open, InstallStateResolver.resolve("RepositoryName", installed.packageName, null,
            "v999.0", packages, emptyMap(), remoteVersionCode = 119).state)
    }
    @Test fun apkVersionNameRepairsNonVersionReleaseTag() {
        val installed = InstalledAppInfo("me.external.app", "External app", "1.0", 1)
        assertEquals(InstallUiState.Update, InstallStateResolver.resolve("RepositoryName", installed.packageName, null,
            "android-build", mapOf(installed.packageName to installed), emptyMap(), remoteVersionName = "1.1").state)
    }
}
