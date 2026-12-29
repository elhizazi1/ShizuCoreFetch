package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreFetchCatalogTest {
    private val stable = """
      {"schemaVersion":1,"generatedAt":"2026-12-05T12:28:23Z","apps":[
        {"package":"org.example.player","name":"Player","repository":"Example/Player","releaseTag":"v2.0","versionCode":"20",
         "shizukuRole":"mandatory","publisherMetadataMatched":true,
         "apk":{"download":"https://github.com/Example/Player/releases/download/v2.0/player.apk","size":2000},
         "otherDistributions":[{"distribution":"fdroid","versionName":"1.9","versionCode":19,
           "apk":{"download":"https://f-droid.org/repo/org.example.player_19.apk"}}],
         "googlePlay":{"package":"org.example.player.play","url":"https://play.google.com/store/apps/details?id=org.example.player.play"}},
        {"package":"org.example.player.tv","name":"Player TV","repository":"Example/Player","releaseTag":"v2.0",
         "shizukuRole":"optional","apk":{"download":"https://github.com/Example/Player/releases/download/v2.0/player-tv.apk"}},
        {"package":"org.example.other","name":"Other","repository":"Example/Player","releaseTag":"v2.0",
         "shizukuRole":"secondary","apk":{"download":"https://github.com/Example/Tampered/releases/download/v2.0/other.apk"}},
        {"package":"org.example.only","name":"Only","distribution":"google_play",
         "googlePlay":{"package":"org.example.only","url":"https://play.google.com/store/apps/details?id=org.example.only"}}
      ],"providers":[
        {"package":"org.example.fork","name":"Fork","repository":"Example/Fork","providerKind":"fork"},
        {"package":"org.example.shizuku","name":"Shizuku","repository":"Example/Shizuku","providerKind":"official"}
      ]}
    """.trimIndent()

    private fun companion(generation: String) = """
      <script type="application/json" id="cfPendingData">{"generatedAt":"$generation",
        "apps":[{"package":"org.example.pending","repository":"Example/Pending","pendingReview":true}],
        "betaApps":[{"package":"org.example.player","name":"Player beta","repository":"Example/Player","betaRelease":true,
         "releaseTag":"v3.0-beta1","apk":{"download":"https://github.com/Example/Player/releases/download/v3.0-beta1/player.apk"}}]
      }</script>
    """.trimIndent()

    @Test fun mergesEditionOnlyWithinTheSamePublisherPackageFamilyAndParsesReleaseChoices() {
        val apps = CoreFetchCatalog.decode(stable, null).apps
        val player = apps.first { it.packageName == "org.example.player" }
        assertEquals("example/player", player.id)
        assertEquals("primary", player.shizukuKind)
        assertEquals(20L, player.versionCode)
        assertTrue(player.hasJsonStore)
        assertEquals(setOf("github", "fdroid", "google_play"), player.releaseChoices.map { it.source }.toSet())
        assertEquals("tv", player.releaseChoices.first { it.packageName == "org.example.player.tv" }.device)
        assertEquals("org.example.player.play", player.releaseChoices.first { it.source == "google_play" }.packageName)
        assertFalse(apps.any { it.packageName == "org.example.player.tv" })
        assertEquals("example/player:org.example.other", apps.first { it.name == "Other" }.id)
        assertEquals("", apps.first { it.name == "Other" }.apkUrl)
        assertEquals("google_play", apps.first { it.name == "Only" }.releaseChoices.single().source)
        assertEquals(listOf("official", "fork"), apps.filter { it.sectionKind == "provider" }.map { it.providerKind })
    }

    @Test fun mergesHomeAndNoLicenseVariantsButNotPlugins() {
        val json = """
          {"schemaVersion":1,"generatedAt":"2026-12-05T12:28:23Z","apps":[
            {"package":"org.example.x","name":"X","repository":"Example/X","releaseTag":"v1",
             "apk":{"download":"https://github.com/Example/X/releases/download/v1/x.apk"}},
            {"package":"org.example.x.home","name":"X","repository":"Example/X","releaseTag":"v1",
             "apk":{"download":"https://github.com/Example/X/releases/download/v1/x-home.apk"}},
            {"package":"org.example.x.plugin","name":"X Plugin","repository":"Example/X","releaseTag":"v1",
             "apk":{"download":"https://github.com/Example/X/releases/download/v1/x-plugin.apk"}}
          ],"providers":[]}
        """.trimIndent()
        val apps = CoreFetchCatalog.decode(json, null).apps
        val x = apps.first { it.packageName == "org.example.x" }
        assertEquals(2, x.releaseChoices.size)
        assertFalse(apps.any { it.packageName == "org.example.x.home" })
        assertTrue(apps.any { it.packageName == "org.example.x.plugin" })
    }

    @Test fun mergesVariantWhenBasePackageItselfEndsWithAnEditionWord() {
        val json = """
          {"schemaVersion":1,"generatedAt":"2026-12-05T12:28:23Z","apps":[
            {"package":"agency.carpe.tv","name":"Carpe TV","repository":"Agency/Carpe","releaseTag":"v1",
             "apk":{"download":"https://github.com/Agency/Carpe/releases/download/v1/carpe-tv.apk"}},
            {"package":"agency.carpe.tv.home","name":"Carpe TV","repository":"Agency/Carpe","releaseTag":"v1",
             "apk":{"download":"https://github.com/Agency/Carpe/releases/download/v1/carpe-tv-home.apk"}}
          ],"providers":[]}
        """.trimIndent()
        val apps = CoreFetchCatalog.decode(json, null).apps
        assertEquals(1, apps.count { it.name == "Carpe TV" })
        assertEquals("agency.carpe.tv", apps.first { it.name == "Carpe TV" }.packageName)
        assertEquals(2, apps.first { it.name == "Carpe TV" }.releaseChoices.size)
    }

    @Test fun addsPendingAndBetaOnlyFromMatchingPublicGeneration() {
        val snapshot = CoreFetchCatalog.decode(stable, companion("2026-12-05T12:28:23Z"))
        val apps = snapshot.apps
        assertTrue(snapshot.hasSupplement)
        assertEquals("pending", apps.first { it.packageName == "org.example.pending" }.sectionKind)
        val beta = apps.first { it.sectionKind == "beta" }
        assertEquals("beta", beta.releaseChoices.single().channel)
        assertEquals("org.example.player", beta.packageName)
        assertEquals(apps.size, apps.map { it.id }.distinct().size)
        // A review list written after the catalog snapshot is not trusted.
        val mismatch = CoreFetchCatalog.decode(stable, companion("2026-12-06T12:28:23Z"))
        assertFalse(mismatch.hasSupplement)
        assertTrue(mismatch.apps.none { it.sectionKind in setOf("pending", "beta") })
    }

    @Test fun acceptsReviewListsOlderThanACatalogRefreshedByAFastReleaseBatch() {
        // Batches only rewrite catalog.json, so its time moves ahead of the review lists. Offsets and fractions are fine.
        val older = CoreFetchCatalog.decode(stable, companion("2026-12-04T12:28:23.580793+00:00"))
        assertTrue(older.hasSupplement)
        assertEquals("pending", older.apps.first { it.packageName == "org.example.pending" }.sectionKind)
        val sameInstant = CoreFetchCatalog.decode(stable, companion("2026-12-05T14:28:23+02:00"))
        assertTrue(sameInstant.hasSupplement)
        val garbage = CoreFetchCatalog.decode(stable, companion("not-a-time"))
        assertFalse(garbage.hasSupplement)
    }

    @Test fun groupsOnlyPulseModulesWithMatchingVerifiedSigningIdentity() {
        fun pulse(packageName: String, apkName: String, signature: String) = """
          {"name":"Pulse","package":"$packageName","repository":"xUmutKx/Pulse",
           "shizukuRole":"optional","releaseTag":"v2.1.2","apk":{"signatureStatus":"verified",
           "signerSha256Set":["$signature"],"download":"https://github.com/xUmutKx/Pulse/releases/download/v2.1.2/$apkName"}}
        """.trimIndent()
        val verified = "a".repeat(64)
        val rows = listOf(
            pulse("com.umutk.pulse", "Pulse-2.1.2-32bit.apk", verified),
            pulse("com.umutk.pulse.calendar", "Pulse-calendar-2.1.2.900.apk", verified),
            pulse("com.umutk.pulse.clock", "Pulse-clock-2.1.2.900.apk", "b".repeat(64))
        ).joinToString(",")
        val apps = CoreFetchCatalog.decode("""{"schemaVersion":1,"apps":[$rows]}""", null).apps
        assertEquals(2, apps.size)
        assertEquals(setOf("com.umutk.pulse", "com.umutk.pulse.calendar"), apps.first().releaseChoices.map { it.packageName }.toSet())
        assertEquals("com.umutk.pulse.clock", apps.last().releaseChoices.single().packageName)
    }

    @Test fun oldArrayAndUnknownSchemaAreNotAccepted() {
        assertThrows(Exception::class.java) { CoreFetchCatalog.decode("[]", null) }
        assertThrows(Exception::class.java) { CoreFetchCatalog.decode("""{"schemaVersion":2,"apps":[]}""", null) }
    }
    @Test fun retainsArtworkAlternativesAndOnlyReportedMetrics() {
        val json = org.json.JSONObject(stable)
        val player = json.getJSONArray("apps").getJSONObject(0)
        player.put("icon", "https://example.org/icon.svg")
        player.put("embeddedIcon", "data:image/webp;base64,UklGRaw=")
        player.put("githubStars", 0)
        player.getJSONObject("apk").put("download_count", 17)
        player.put("screenshots", org.json.JSONArray(listOf("https://example.org/screen.png", "http://example.org/insecure.png")))
        val rows = CoreFetchCatalog.decode(json.toString(), null).apps
        val card = rows.first { it.packageName == "org.example.player" }
        assertEquals("https://example.org/icon.svg", card.iconUrl)
        assertEquals("data:image/webp;base64,UklGRaw=", card.embeddedIconUrl)
        assertEquals(listOf("https://example.org/screen.png"), card.catalogScreenshots)
        assertTrue(card.starsReported)
        assertEquals(0, card.stars)
        assertTrue(card.downloadsReported)
        assertEquals(17, card.downloads)
        assertFalse(rows.first { it.name == "Only" }.starsReported)
    }

    @Test fun keepsDownloadCountsBoundToTheirExactEditionAndSource() {
        val json = org.json.JSONObject(stable)
        val player = json.getJSONArray("apps").getJSONObject(0)
        player.getJSONObject("apk").put("downloadCount", 0)
        player.put("variants", org.json.JSONArray().put(org.json.JSONObject(
            """{"download":"https://github.com/Example/Player/releases/download/v2.0/player-arm.apk","downloadCount":42}"""
        )))
        json.getJSONArray("apps").getJSONObject(1).getJSONObject("apk").put("downloadCount", 7)
        player.getJSONArray("otherDistributions").getJSONObject(0).getJSONObject("apk").put("downloadCount", 300)
        val rows = CoreFetchCatalog.decode(json.toString(), companion("2026-12-05T12:28:23Z")).apps
        val card = rows.first { it.id == "example/player" }
        assertEquals(3, rows.count { it.sectionKind == "stable" })
        assertEquals(1, rows.count { it.sectionKind == "stable" && it.hasJsonStore })
        assertTrue(card.downloadsReported)
        assertEquals(0, card.downloads)
        val byFile = card.releaseChoices.associateBy { it.label }
        assertEquals(0, byFile["player.apk"]?.apkDownloads)
        assertEquals(42, byFile["player-arm.apk"]?.apkDownloads)
        assertEquals(7, byFile["player-tv.apk"]?.apkDownloads)
        assertEquals(null, card.releaseChoices.first { it.source == "fdroid" }.apkDownloads)
        assertFalse(rows.first { it.sectionKind == "beta" }.downloadsReported)
    }

    @Test fun publisherProfileUsesVerifiedManifestFieldsOnly() {
        val catalog = org.json.JSONObject(stable)
        val rows = catalog.getJSONArray("apps")
        val profile = org.json.JSONObject("""{"name":"Publisher","banner_url":"https://example.org/dev.png",
          "portfolio":"file:///unsafe","website":"https://example.org","email":"hello@example.org",
          "socials":{"github":"https://github.com/publisher","x":"javascript:alert(1)"}}""")
        rows.getJSONObject(0).put("developerProfile", profile)
        rows.getJSONObject(3).put("developerProfile", profile)
        val apps = CoreFetchCatalog.decodeBase(catalog.toString()).apps
        val verified = apps.first { it.packageName == "org.example.player" }.catalogDeveloperProfile
        assertEquals("Publisher", verified?.name)
        assertEquals("https://example.org/dev.png", verified?.banner_url)
        assertEquals("", verified?.portfolio)
        assertEquals("hello@example.org", verified?.email)
        assertEquals(mapOf("github" to "https://github.com/publisher"), verified?.socials)
        assertEquals(null, apps.first { it.packageName == "org.example.only" }.catalogDeveloperProfile)
    }

    @Test fun sourceEvidenceNeverTurnsMissingSourceIntoClosedOrOpen() {
        assertEquals("open_source", DetailsData.sourceType("open_source"))
        assertEquals("source_available", DetailsData.sourceType("source_available", legacyOpen = true))
        assertEquals("no_source_found", DetailsData.sourceType("no_source_found"))
        assertEquals("source_unverified", DetailsData.sourceType("source_unverified", legacyOpen = true))
        assertEquals("source_unverified", DetailsData.sourceType(""))
        assertEquals("source_unverified", DetailsData.sourceType("github"))
        assertEquals("closed_source", DetailsData.sourceType("closed_source"))
    }

    @Test fun androidVersionsFollowOnlyTheExactEdition() {
        val catalog = org.json.JSONObject(stable)
        val rows = catalog.getJSONArray("apps")
        rows.getJSONObject(0).getJSONObject("apk").put("minSdkVersion", 24).put("targetSdkVersion", 37)
        rows.getJSONObject(1).getJSONObject("apk").put("minSdkVersion", 26).put("targetSdkVersion", 35)
        val card = CoreFetchCatalog.decode(catalog.toString(), null).apps.first { it.packageName == "org.example.player" }
        val phone = card.releaseChoices.first { it.apkUrl.endsWith("/player.apk") }
        val tv = card.releaseChoices.first { it.device == "tv" }
        assertEquals(24 to 37, phone.minSdkVersion to phone.targetSdkVersion)
        assertEquals(26 to 35, tv.minSdkVersion to tv.targetSdkVersion)
        for (source in listOf("fdroid", "google_play")) {
            val other = card.releaseChoices.first { it.source == source }
            assertEquals(0 to 0, other.minSdkVersion to other.targetSdkVersion)
        }
        assertEquals(0 to 0, DetailsData.sdkLevels(37, 24))
        assertEquals(0 to 0, DetailsData.sdkLevels("24", true))
        assertEquals("Android 7.0+", DetailsData.androidVersionLabel(24, minimum = true))
        assertEquals("Android 17", DetailsData.androidVersionLabel(37, minimum = false))
        assertEquals("API 38", DetailsData.androidVersionLabel(38, minimum = false))
    }

    @Test fun permissionsStayWithTheExactEditionAndDistinguishEmptyFromUnavailable() {
        val catalog = org.json.JSONObject(stable)
        val rows = catalog.getJSONArray("apps")
        val github = rows.getJSONObject(0).getJSONObject("apk")
        github.put("manifestPermissions", org.json.JSONArray("""[{"name":"android.permission.CAMERA","minSdk":23,"maxSdk":32}]"""))
        rows.getJSONObject(1).getJSONObject("apk").put("manifestPermissions", org.json.JSONArray())
        val card = CoreFetchCatalog.decode(catalog.toString(), null).apps.first { it.packageName == "org.example.player" }
        val choices = card.releaseChoices
        assertEquals(listOf(ManifestPermission("android.permission.CAMERA", 23, 32)),
            choices.first { it.apkUrl.endsWith("/player.apk") }.manifestPermissions)
        assertEquals(emptyList<ManifestPermission>(), choices.first { it.device == "tv" }.manifestPermissions)
        assertEquals(null, choices.first { it.source == "fdroid" }.manifestPermissions)
        assertEquals(null, choices.first { it.source == "google_play" }.manifestPermissions)
        github.put("manifestPermissions", org.json.JSONArray("""[{"name":"<script>"}]"""))
        val malformed = CoreFetchCatalog.decode(catalog.toString(), null).apps.first()
        assertEquals(null, malformed.releaseChoices.first { it.apkUrl.endsWith("/player.apk") }.manifestPermissions)
    }

    @Test fun debugReadsCatalogDetailsWithoutConsumingLegacyDescriptionOrHistory() {
        val catalog = org.json.JSONObject(stable)
        val rows = catalog.getJSONArray("apps")
        rows.getJSONObject(0).put("license", "GPL-3.0")
        rows.getJSONObject(2).put("longDescription", "Catalog fallback description")
        val decoded = CoreFetchCatalog.decode(catalog.toString(), null).apps
        val verified = decoded.first { it.packageName == "org.example.player" }
        val plain = decoded.first { it.packageName == "org.example.other" }
        val legacy = AppFullMetadata(longDescription = "Old description",
            previousReleases = listOf(ReleaseInfo(versionTag = "obsolete")),
            adsApproved = true, storeIssueNumber = 123)
        assertEquals(null, DetailsData.legacyDetails(catalogOnly = true, legacy = legacy))
        assertEquals(legacy, DetailsData.legacyDetails(catalogOnly = false, legacy = legacy))
        assertEquals("GPL-3.0", verified.catalogLicense)
        assertEquals("Catalog fallback description", plain.longDescription)
        assertTrue(plain.publisherDetails.isEmpty())
    }

    @Test fun publisherLocalesAreOptionalAndRestrictedToMatchedMetadata() {
        val catalog = org.json.JSONObject(stable)
        val rows = catalog.getJSONArray("apps")
        val details = org.json.JSONObject("""{"ar":{"detailed_description":"وصف محلي","banner_url":"https://example.org/ar.png"},
          "default":{"app_website":"https://example.org","icon_url":"file:///invalid"}}""")
        rows.getJSONObject(0).put("publisherDetails", details)
        rows.getJSONObject(3).put("publisherDetails", details)
        val decoded = CoreFetchCatalog.decode(catalog.toString(), null).apps
        val verified = decoded.first { it.packageName == "org.example.player" }
        assertEquals("وصف محلي", DetailsData.locale(verified.publisherDetails, "ar-MA")?.detailed_description)
        assertEquals("https://example.org", verified.publisherDetails["default"]?.app_website)
        assertEquals(null, verified.publisherDetails["default"]?.icon_url)
        assertTrue(decoded.first { it.packageName == "org.example.only" }.publisherDetails.isEmpty())
    }

    @Test fun readsGitLabRowsAndOnlyAcceptsGitLabHttpsApkLinks() {
        val json = """
          {"schemaVersion":1,"generatedAt":"2026-12-17T00:00:00Z","apps":[
            {"package":"live.example.gl","name":"GL","distribution":"gitlab","shizukuRole":"optional",
             "releaseUrl":"https://gitlab.com/example/gl/-/releases/v1",
             "apk":{"download":"https://gitlab.com/example/gl/-/jobs/1/artifacts/raw/app.apk","size":10}},
            {"package":"live.example.bad","name":"Bad","distribution":"gitlab","shizukuRole":"optional",
             "apk":{"download":"https://evil.example/example/gl/-/app.apk"}}
          ],"providers":[]}
        """.trimIndent()
        val apps = CoreFetchCatalog.decode(json, null).apps
        val gl = apps.first { it.packageName == "live.example.gl" }
        assertEquals("gitlab", gl.releaseChoices.single().source)
        assertEquals("https://gitlab.com/example/gl/-/jobs/1/artifacts/raw/app.apk", gl.apkUrl)
        assertEquals("gitlab", CatalogSourceFilters.listingSource("https://gitlab.com/example/gl/-/releases/v1"))
        assertEquals("", apps.first { it.packageName == "live.example.bad" }.apkUrl)
    }

    @Test fun addsUnconfirmedAppsAsPendingWithDownloadAndPrice() {
        val html = """
          <script type="application/json" id="cfPendingData">{"generatedAt":"2026-12-05T12:28:23Z",
            "unconfirmedApps":[
              {"package":"org.example.unc","name":"Unc","repository":"Example/Unc","releaseTag":"v1","detectedPrice":"iap",
               "apk":{"download":"https://github.com/Example/Unc/releases/download/v1/unc.apk","size":5}},
              {"package":"org.example.player","name":"Dup","repository":"Example/Player"}
            ]}</script>
        """.trimIndent()
        val apps = CoreFetchCatalog.decode(stable, html).apps
        val unc = apps.first { it.packageName == "org.example.unc" }
        assertEquals("pending", unc.sectionKind)
        assertEquals("https://github.com/Example/Unc/releases/download/v1/unc.apk", unc.apkUrl)
        assertEquals("iap", unc.catalogPrice)
        assertFalse(apps.any { it.packageName == "org.example.player" && it.sectionKind == "pending" })
    }

    @Test fun declaredPriceBeatsDetectedPrice() {
        val json = """
          {"schemaVersion":1,"generatedAt":"g","apps":[
            {"package":"org.example.a","name":"A","repository":"Example/A","shizukuRole":"optional","detectedPrice":"paid",
             "publisherDetails":{"default":{"price":"free"}}},
            {"package":"org.example.b","name":"B","repository":"Example/B","shizukuRole":"optional","detectedPrice":"bogus"}
          ],"providers":[]}
        """.trimIndent()
        val apps = CoreFetchCatalog.decode(json, null).apps
        assertEquals("free", apps.first { it.packageName == "org.example.a" }.catalogPrice)
        assertEquals("", apps.first { it.packageName == "org.example.b" }.catalogPrice)
    }
}
