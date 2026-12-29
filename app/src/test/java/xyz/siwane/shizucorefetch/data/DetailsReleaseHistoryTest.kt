package xyz.siwane.shizucorefetch.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class DetailsReleaseHistoryTest {
    private val phone = CatalogReleaseChoice(
        id = "phone", source = "github", packageName = "org.example.player",
        device = "phone", channel = "stable",
        apkUrl = "https://github.com/example/player/releases/download/v2.0/player-phone-2.0.apk"
    )
    private val tv = phone.copy(id = "tv", device = "tv", packageName = "org.example.player.tv",
        apkUrl = "https://github.com/example/player/releases/download/v2.0/player-tv-2.0.apk")
    private fun asset(name: String, tag: String, owner: String = "example", state: String = "uploaded") =
        JSONObject().put("name", name).put("size", 10000).put("state", state)
            .put("browser_download_url", "https://github.com/$owner/player/releases/download/$tag/$name")
            .put("digest", "sha256:" + "a".repeat(64))
    private fun release(tag: String, vararg assets: JSONObject, beta: Boolean = false, draft: Boolean = false) =
        JSONObject().put("tag_name", tag).put("prerelease", beta).put("draft", draft)
            .put("body", "Changes of $tag").put("assets", JSONArray(assets.toList()))

    @Test fun exactEarlierApkCanBeSavedButNeverCopiesATvAssetOntoPhone() {
        val rows = DetailsReleaseHistory.decode(JSONArray(listOf(
            release("v1.0", asset("player-tv-1.0.apk", "v1.0"), asset("player-phone-1.0.apk", "v1.0")),
            release("v0.9", asset("player-tv-0.9.apk", "v0.9"))
        )), "example", "player", phone)
        assertTrue(rows.first().release.apkUrl.endsWith("player-phone-1.0.apk"))
        assertEquals("a".repeat(64), rows.first().sha256)
        assertTrue(DetailsReleaseHistory.eligibleDownload("example","player", rows.first(), phone))
        assertEquals("", rows.last().release.apkUrl)
        assertEquals("Changes of v0.9", rows.last().release.releaseNotes)
        assertFalse(DetailsReleaseHistory.eligibleDownload("example", "player", rows.first(), tv))
    }

    @Test fun foreignWrongTagDraftDebugAndBetaNeverGetAStableDownload() {
        val input = JSONArray(listOf(
            release("v1.9", asset("player-phone-1.9.apk", "v1.9", "other")),
            release("v1.8", asset("player-phone-1.8.apk", "v1.7")),
            release("v1.7", asset("player-phone-1.7-debug.apk", "v1.7")),
            release("v1.6", asset("player-phone-1.6.apk", "v1.6", state = "new")),
            release("v2.1", asset("player-phone-2.1.apk", "v2.1"), beta = true),
            release("v2.2", asset("player-phone-2.2.apk", "v2.2"), draft = true)
        ))
        val rows = DetailsReleaseHistory.decode(input, "example", "player", phone)
        assertEquals(4, rows.size)
        assertTrue(rows.all { it.release.apkUrl.isEmpty() })
        val beta = DetailsReleaseHistory.decode(input, "example", "player", phone.copy(channel = "beta"))
        assertTrue(beta.first { it.release.versionTag == "v2.1" }.experimental)
        assertFalse(beta.any { it.release.versionTag == "v2.2" })
    }

    @Test fun noGuessWhenTwoHistoryFilesLookLikeTheSameEdition() {
        val r = release("v1.0", asset("player-phone-1.0.apk", "v1.0"),
            asset("player-phone-1.0.1.apk", "v1.0"))
        assertEquals("", DetailsReleaseHistory.decode(JSONArray(listOf(r)), "example","player",phone).single().release.apkUrl)
    }

    @Test fun legacyNotesAreRetainedWithoutUnvalidatedLinksAndCurrentNotesAppearOnce() {
        val current = DetailsReleaseHistory.Row(ReleaseInfo(versionTag = "2.0"))
        val remote = DetailsReleaseHistory.Row(ReleaseInfo(versionTag = "v2.0", releaseNotes = "Current notes"))
        val old = (1..5).map { ReleaseInfo(versionTag = "v1.$it", releaseNotes = "Old notes $it",
            apkUrl = "https://not-example.invalid/file.apk", apkSize = 120) }
        val result = DetailsReleaseHistory.merge(current, listOf(remote), old)
        assertEquals(6, result.size)
        assertEquals("Current notes", result.first().release.releaseNotes)
        assertEquals("2.0", result.first().release.versionTag)
        assertEquals(4, result.take(DetailsReleaseHistory.PREVIEW_COUNT).size)
        assertTrue(result.drop(1).all { it.release.apkUrl.isEmpty() })
    }

    @Test fun newestPublishedIsFirstEvenWhenCatalogStillPointsToThePreviousVersion() {
        val current = DetailsReleaseHistory.Row(ReleaseInfo(
            versionTag = "2.4.0", releasedAt = "2026-12-08T10:00:00Z", apkUrl = phone.apkUrl, apkSize = 4321
        ))
        val github = DetailsReleaseHistory.decode(JSONArray(listOf(
            release("v2.4.0").put("published_at", "2026-11-28T10:00:00Z"),
            release("v2.5.0").put("published_at", "2026-12-07T10:00:00Z")
                .put("created_at", "2026-10-30T10:00:00Z")
        )), "example", "player", phone)
        val rows = DetailsReleaseHistory.merge(current, github, emptyList())
        assertEquals(listOf("v2.5.0", "2.4.0"), rows.map { it.release.versionTag })
        assertEquals(rows.first(), DetailsReleaseHistory.latestPublished(rows))
        assertFalse(DetailsReleaseHistory.catalogRow(rows.first(), current))
        assertTrue(DetailsReleaseHistory.catalogRow(rows.last(), current))
        assertEquals(phone.apkUrl, rows.last().release.apkUrl)
        assertEquals("Changes of v2.4.0", rows.last().release.releaseNotes)
        assertEquals("2026-11-28T10:00:00Z", rows.last().release.releasedAt)
    }

    @Test fun comparesPublicationInstantsAcrossOffsetsAndKeepsInvalidDatesLast() {
        fun row(tag: String, publishedAt: String) =
            DetailsReleaseHistory.Row(ReleaseInfo(versionTag = tag, releasedAt = publishedAt))
        val bad = row("v1000", "2026-02-30T00:00:00Z")
        val remote = listOf(
            bad, row("v3", "2026-12-08T01:02:03.002+02:00"),
            row("v1", "2026-12-07T23:02:03.003Z"), row("legacy", "2026-12-07")
        )
        val rows = DetailsReleaseHistory.merge(null, remote, emptyList())
        assertEquals(listOf("v1", "v3", "legacy", "v1000"), rows.map { it.release.versionTag })
        assertNull(DetailsReleaseHistory.latestPublished(listOf(bad)))
    }

    @Test fun editionsHiddenForSingleLinksAndHistoryDoesNotBorrowAnotherSourceOrPackage() {
        val play = phone.copy(id="play",source="google_play",apkUrl="",playUrl="https://play.google.com/store/apps/details?id=org.example.player")
        assertTrue(DetailsReleaseHistory.visibleEditions(listOf(phone,phone.copy(id="duplicate"))).isEmpty())
        assertEquals(listOf(phone,tv,play), DetailsReleaseHistory.visibleEditions(listOf(phone,tv,play)))
        assertNull(DetailsReleaseHistory.anchor("example","player",phone.packageName,play,listOf(phone,play)))
        assertNull(DetailsReleaseHistory.anchor("example","player",phone.packageName,tv,listOf(phone,tv)))
        assertEquals(phone,DetailsReleaseHistory.anchor("example","player",phone.packageName,phone,listOf(phone,tv)))
    }
    @Test fun fallsBackToExactLegacyApkDuringGitHubFailure() {
        val legacy = ReleaseInfo(versionTag = "v1.0", apkUrl =
            "https://github.com/example/player/releases/download/v1.0/player-phone-1.0.apk",
            apkSize = 1000, releaseNotes = "Earlier notes")
        val metadata = AppFullMetadata(packageName = phone.packageName, previousReleases = listOf(legacy))
        val rows = DetailsReleaseHistory.legacyRows("example", "player", phone.packageName, phone, metadata, false)
        assertEquals(legacy.apkUrl, rows.single().release.apkUrl)
        val apiNotes = DetailsReleaseHistory.Row(legacy.copy(apkUrl = "", releaseNotes = "GitHub notes"))
        val merged = DetailsReleaseHistory.merge(null, listOf(apiNotes), emptyList(), rows)
        assertEquals(legacy.apkUrl, merged.single().release.apkUrl)
        assertEquals("GitHub notes", merged.single().release.releaseNotes)
        assertTrue(DetailsReleaseHistory.legacyRows("example","player",tv.packageName,tv,metadata,false).isEmpty())
        val otherEdition = metadata.copy(previousReleases=listOf(legacy.copy(apkUrl=legacy.apkUrl.replace("-phone-", "-tv-"))))
        assertEquals("", DetailsReleaseHistory.legacyRows("example","player",phone.packageName,phone,otherEdition,false).single().release.apkUrl)
    }

    @Test fun ignoresLibraryOnlyReleasesInAppHistory() {
        val assets = release("ocr-lib-17", asset("ocr-arm64.so.gz", "ocr-lib-17"))
        assertTrue(DetailsReleaseHistory.decode(JSONArray(listOf(assets)), "example", "player", phone).isEmpty())
    }
}
