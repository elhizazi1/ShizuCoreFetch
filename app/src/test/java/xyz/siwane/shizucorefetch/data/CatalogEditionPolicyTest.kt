package xyz.siwane.shizucorefetch.data

import org.junit.Assert.*
import org.junit.Test

class CatalogEditionPolicyTest {
    private val abis = listOf("arm64-v8a", "armeabi-v7a")
    private fun apk(name: String, pkg: String = "org.example.app", source: String = "github",
                    device: String = "unknown") = CatalogReleaseChoice(
        id = "$pkg/$source/$name", packageName = pkg, source = source, device = device, channel = "stable",
        apkUrl = "https://github.com/example/app/releases/download/v2/$name"
    )

    @Test fun phoneAndTvChooseDifferentAssetsWithoutRemovingEither() {
        val tv = apk("release-tv.apk", "org.example.app.tv")
        val phone = apk("release-arm64-v8a.apk", device = "phone")
        val options = listOf(tv, phone)
        assertEquals(phone, CatalogEditionPolicy.select(options, false, abis)?.choice)
        assertEquals(tv, CatalogEditionPolicy.select(options, true, abis)?.choice)
        assertFalse(CatalogEditionPolicy.select(listOf(tv), false, abis)!!.sourceConfirmed)
    }

    @Test fun updateKeepsTheInstalledSource() {
        val github = apk("release.apk")
        val fdroid = apk("org.example.app_6.apk", source = "fdroid")
        val options = listOf(github, fdroid)
        assertEquals(fdroid, CatalogEditionPolicy.select(options, false, abis, mapOf("org.example.app" to "fdroid"))?.choice)
        assertFalse(CatalogEditionPolicy.select(options, false, abis, mapOf("org.example.app" to ""))!!.sourceConfirmed)
        assertFalse(CatalogEditionPolicy.select(options, false, abis, mapOf("org.example.app" to "google_play"))!!.sourceConfirmed)
    }

    @Test fun incompatibleAbiCannotBecomeDirectInstall() {
        assertFalse(CatalogEditionPolicy.compatible(apk("release-x86_64.apk"), false, abis))
        assertTrue(CatalogEditionPolicy.compatible(apk("release-arm64-v8a.apk"), false, abis))
        assertFalse(CatalogEditionPolicy.compatible(apk("release-universal.apk"), true, abis))
    }
}
