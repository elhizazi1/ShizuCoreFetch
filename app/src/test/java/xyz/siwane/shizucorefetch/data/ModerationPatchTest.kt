package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModerationPatchTest {
    @Test fun stableSlashKeyCanBeListedAndUnbannedWithoutBreakingLegacyIds() {
        val key = AppBanKeys.document("Dev/App")
        assertEquals("cf1~6465762f617070", key)
        assertEquals("dev/app", AppBanKeys.listingId(key, "Dev/App"))
        assertEquals(key, AppBanKeys.listingId(key, "Other/App"))
        assertEquals("dev_app", AppBanKeys.document("Dev_App"))
        assertEquals("dev_app", AppBanKeys.listingId("dev_app", null))
    }

    @Test fun adsRequireAValidHttpsPlacement() {
        val approved = """{"ads":[{"position":"top","image_url":"https://example.org/banner.png","target_url":"https://example.org/"}]}"""
        assertEquals("top", CoreFetchAds.parse(approved).single().position)
        assertTrue(CoreFetchAds.parse(approved.replace("https://example.org/\"", "javascript:bad\"")).isEmpty())
        assertTrue(CoreFetchAds.parse("""{"error":"unavailable"}""").isEmpty())
    }
}
