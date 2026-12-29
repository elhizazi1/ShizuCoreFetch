package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FastlaneAndShareTest {
    @Test fun catalogDescriptionUsesTheSelectedLanguageAndFallsBackPerField() {
        val row = CoreFetchCatalog.decodeBase("""
            {"schemaVersion":1,"apps":[{"package":"org.example.app","name":"Example",
                "shortDescription":"Original summary","longDescription":"Original text",
                "fastlaneDescriptions":{
                    "ar":{"shortDescription":"ملخص","longDescription":"وصف"},
                    "ar_MA":{"shortDescription":"ملخص المغرب"},
                    "fr-FR":{"longDescription":"Description française"},
                    "zh-CN":{"longDescription":"简体"},
                    "zh-TW":{"longDescription":"繁體"}
                }
            }]}
        """.trimIndent()).apps.single()
        fun short(lang: String) = DetailsData.description(row.publisherDetails, row.fastlaneDescriptions, lang) { it.short_description }.ifBlank { row.description }
        fun long(lang: String) = DetailsData.description(row.publisherDetails, row.fastlaneDescriptions, lang) { it.detailed_description }.ifBlank { row.longDescription }
        assertEquals("ملخص المغرب", short("ar-MA"))
        assertEquals("وصف", long("ar-MA"))
        assertEquals("Description française", long("fr"))
        assertEquals("Original summary", short("fr"))
        assertEquals("Original text", long("ja"))
        assertEquals("简体", long("zh"))
        assertEquals("繁體", long("zh-Hant-HK"))
    }

    @Test fun explicitlyPublishedDescriptionsKeepPrecedence() {
        val fast = mapOf("ar" to StoreLocaleOverride(detailed_description = "Fastlane"))
        val own = mapOf("default" to StoreLocaleOverride(detailed_description = "Publisher"))
        assertEquals("Publisher", DetailsData.description(own, fast, "ar") { it.detailed_description })
        assertEquals("Fastlane", DetailsData.description(emptyMap(), fast, "ar") { it.detailed_description })
    }

    @Test fun shareUsesTheCanonicalWebPathWithoutChangingTheInboundAppLink() {
        assertEquals("https://corefetch.siwane.xyz/details?id=xyz.siwane.shizucorefetch",
            CoreFetchAppLink.shareUrl(" xyz.siwane.shizucorefetch "))
        assertEquals("org.example.tv", CoreFetchAppLink.destination("https://corefetch.siwane.xyz/app/open?id=org.example.tv"))
        assertNull(CoreFetchAppLink.shareUrl("org.example&evil=true"))
        assertNull(CoreFetchAppLink.shareUrl(""))
    }
}
