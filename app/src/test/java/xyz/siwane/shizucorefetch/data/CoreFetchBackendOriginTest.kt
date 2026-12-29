package xyz.siwane.shizucorefetch.data

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import xyz.siwane.shizucorefetch.BuildConfig
import xyz.siwane.shizucorefetch.auth.GitHubAuth

class CoreFetchBackendOriginTest {
    @Test fun catalogAndAuthenticationUseTheCustomDomainInProduction() {
        val catalog = CoreFetchCatalog.ENDPOINT.toHttpUrl()
        val supplement = CoreFetchCatalog.SUPPLEMENT.toHttpUrl()
        val oauth = GitHubAuth.BACKEND_TOKEN_EXCHANGE_URL.toHttpUrl()
        val firebase = GitHubAuth.FIREBASE_TOKEN_EXCHANGE_URL.toHttpUrl()
        assertEquals("/catalog.json", catalog.encodedPath)
        assertEquals("/", supplement.encodedPath)
        assertEquals("/api/auth/oauth", oauth.encodedPath)
        assertEquals("/api/auth/firebase-token", firebase.encodedPath)
        for (endpoint in listOf(catalog, supplement, oauth, firebase)) {
            assertEquals("https", endpoint.scheme)
            assertEquals(443, endpoint.port)
            if (BuildConfig.STAGING) {
                assertNotEquals("corefetch.siwane.xyz", endpoint.host)
                assertNotEquals("corefetch.siwane.workers.dev", endpoint.host)
            } else {
                assertEquals(java.net.URI(BuildConfig.COREFETCH_ORIGIN).host, endpoint.host)
            }
        }
        assertEquals("shizufetch://callback", GitHubAuth.REDIRECT_URI)
    }
}
