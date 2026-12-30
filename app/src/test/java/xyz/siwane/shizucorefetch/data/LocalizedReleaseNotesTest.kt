package xyz.siwane.shizucorefetch.data

import org.junit.Assert.*
import org.junit.Test

class LocalizedReleaseNotesTest {
    private val pkg="xyz.siwane.shizucorefetch"
    private val apk="https://github.com/elhizazi1/ShizuCoreFetch/releases/download/v2.5.4/app-release-sign.apk"
    private val selected=CatalogReleaseChoice(packageName=pkg, source="github", apkUrl=apk,
        versionName="2.5.4", versionTag="v2.5.4", versionCode=15)
    private val original="Original release notes"
    private val ar=StoreLocaleOverride(changelog="ما الجديد",changelog_version_name="2.5.4",changelog_version_code=15)

    private fun notes(publisher: Map<String,StoreLocaleOverride>,lang:String="ar",edition:CatalogReleaseChoice?=selected) =
        DetailsData.releaseNotes(publisher,lang,pkg,"v2.5.4","2.5.4",15,"github",edition,original)

    @Test fun exactLocalizedNotesAndLanguageFallback() {
        assertEquals("ما الجديد",notes(mapOf("ar" to ar),"ar-MA"))
        assertEquals(original,notes(mapOf("ar" to ar),"fr"))
        assertEquals(original,notes(emptyMap()))
    }
    @Test fun staleOrUnboundTranslationsNeverShow() {
        assertEquals(original,notes(mapOf("ar" to ar.copy(changelog_version_code=14))))
        assertEquals(original,notes(mapOf("ar" to ar.copy(changelog_version_name="2.5.3"))))
        assertEquals(original,notes(mapOf("ar" to StoreLocaleOverride(changelog="Old unbound"))))
    }
    @Test fun differentPackageVersionOrDistributionCannotBorrowNotes() {
        for (edition in listOf(selected.copy(packageName="org.other.app"),selected.copy(versionTag="v2.5.3"),
            selected.copy(versionCode=14),selected.copy(versionName="2.5.3"),
            selected.copy(source="fdroid"),selected.copy(apkUrl=""))) {
            assertEquals("",notes(mapOf("ar" to ar),edition=edition))
        }
    }
    @Test fun pinnedCatalogParserProvidesVersionBoundNotes() {
        val raw="""
          {"schemaVersion":1,"apps":[{"package":"$pkg","name":"CoreFetch","repository":"elhizazi1/ShizuCoreFetch",
          "publisherMetadataMatched":true,"releaseTag":"v2.5.4","versionName":"2.5.4","versionCode":"15",
          "changelog":"$original","apk":{"download":"$apk","versionCode":15,"versionName":"2.5.4"},
          "publisherDetails":{"ar":{"changelog":"ما الجديد","changelog_version_name":"2.5.4","changelog_version_code":15}}}]}
        """.trimIndent()
        val decoded=CoreFetchCatalog.decode(raw,null).apps.single()
        assertEquals("ما الجديد",notes(decoded.publisherDetails,edition=decoded.releaseChoices.single()))
    }
    @Test fun defaultVerifiedNotesOnlyWhenOriginalMissing() {
        assertEquals("English", DetailsData.releaseNotes(mapOf("default" to ar.copy(changelog="English")),"fr",
            pkg,"v2.5.4","2.5.4",15,"github",selected,""))
    }
}
