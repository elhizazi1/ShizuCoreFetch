package xyz.siwane.shizucorefetch.data

import org.junit.Assert.*
import org.junit.Test

class CatalogSourceActionTest {
    private val thorRelease = "https://gitlab.com/thor-app/Thor/-/releases/v1.99.2"
    private val thorApk = "https://gitlab.com/api/v4/projects/85475293/packages/generic/thor/v1.99.2/foss-release.apk"
    private val pkg = "com.example.app"

    @Test fun thorUsesItsActualGitLabProjectAndDeveloperProfile() {
        val fixture = """
          {"schemaVersion":1,"apps":[{"package":"com.valhalla.thor","name":"Thor","repository":"",
           "distribution":"gitlab","releaseUrl":"$thorRelease","releaseTag":"v1.99.2",
           "publisherMetadataMatched":true,"developerProfile":{"name":"Trinadh Thatakula"},
           "apk":{"download":"$thorApk","size":5580137}}]}
        """.trimIndent()
        val app = CoreFetchCatalog.decode(fixture,null).apps.single()
        assertEquals("Trinadh Thatakula", app.catalogDeveloperProfile?.name)
        assertEquals("", app.repository)
        assertEquals(thorRelease, app.catalogSourceUrl)
        val destination = CatalogSourceAction.resolve(null, app.releaseChoices, app.catalogListingSource,
            app.catalogSourceUrl, app.apkUrl, app.packageName, "", "", app.downloadUrl)
        assertEquals(CatalogSourceAction.Destination("gitlab","https://gitlab.com/thor-app/Thor"),destination)
        assertEquals("gitlab:thor-app", CatalogSourceAction.developerKey("", "", app.catalogSourceUrl, app.downloadUrl))
    }

    @Test fun selectedEditionChangesIconAndDestinationWithoutChangingGitHubIdentity() {
        val gh = CatalogReleaseChoice(source="github", packageName=pkg, apkUrl="https://github.com/team/app/releases/download/v1/app.apk")
        val fd = CatalogReleaseChoice(source="fdroid", packageName=pkg, apkUrl="https://f-droid.org/repo/${pkg}_1.apk")
        val iz = CatalogReleaseChoice(source="izzy", packageName=pkg, apkUrl="https://apt.izzysoft.de/fdroid/repo/${pkg}_1.apk")
        val play = CatalogReleaseChoice(source="google_play", packageName=pkg, playUrl="https://play.google.com/store/apps/details?id=$pkg")
        val choices = listOf(gh,fd,iz,play)
        fun resolve(choice:CatalogReleaseChoice?) = CatalogSourceAction.resolve(choice,choices,"github",
            "https://github.com/team/app/releases/tag/v1",gh.apkUrl,pkg,"team","app")
        assertEquals(CatalogSourceAction.Destination("github","https://github.com/team/app"),resolve(null))
        assertEquals(CatalogSourceAction.Destination("fdroid","https://f-droid.org/packages/$pkg/"),resolve(fd))
        assertEquals(CatalogSourceAction.Destination("izzy","https://apt.izzysoft.de/fdroid/index/apk/$pkg"),resolve(iz))
        assertEquals(CatalogSourceAction.Destination("google_play",play.playUrl),resolve(play))
        assertEquals("github:team",CatalogSourceAction.developerKey("team","app","",""))
    }

    @Test fun noInventedRepositoryIfActualSourceMissing() {
        assertNull(CatalogSourceAction.resolve(null,emptyList(),"","", "",pkg,"",""))
        assertNull(CatalogSourceAction.developerKey("","","",""))
        val gl = CatalogReleaseChoice(source="gitlab",packageName=pkg,apkUrl=thorApk)
        assertNull(CatalogSourceAction.resolve(gl,listOf(gl),"github","https://github.com/team/app/releases/tag/v1",
            thorApk,pkg,"team","app"))
    }

    @Test fun cachedGitLabReleaseAndNestedGroupStillResolve() {
        val gl = CatalogReleaseChoice(source="gitlab",packageName=pkg,apkUrl=thorApk)
        assertEquals("https://gitlab.com/thor-app/Thor",
            CatalogSourceAction.resolve(gl,listOf(gl),"gitlab","",thorApk,pkg,"","",thorRelease)?.url)
        assertEquals("https://gitlab.com/team/subgroup/app",
            CatalogSourceAction.gitlabProject("https://gitlab.com/team/subgroup/app/-/releases/v1"))
        assertEquals("team/subgroup",
            CatalogSourceAction.gitlabNamespace("https://gitlab.com/team/subgroup/app/-/releases/v1"))
    }

    @Test fun rejectSpoofedOrUnrelatedUrls() {
        for (url in listOf("http://gitlab.com/team/app/-/releases/v1",
            "https://gitlab.com@evil.example/team/app/-/releases/v1",
            "https://gitlab.com/team/../app/-/releases/v1",
            "https://gitlab.com/team/%2Fapp/-/releases/v1",
            thorApk, "https://gitlab.com/users/sign_in")) assertNull(url,CatalogSourceAction.gitlabProject(url))
        val fake = CatalogReleaseChoice(source="google_play",packageName=pkg,
            playUrl="https://play.google.com/store/apps/details?id=com.other.app")
        assertNull(CatalogSourceAction.resolve(fake,listOf(fake),"google_play","", "",pkg,"",""))
    }
}
