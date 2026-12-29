package xyz.siwane.shizucorefetch.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderInstallPolicyTest {
    private val shevery = "com.hamondev.shevery"
    private val official = "moe.shizuku.privileged.api"
    private val certA = "a".repeat(64)
    private val certB = "b".repeat(64)

    private fun choice(pkg: String = shevery, signer: String = certA, code: Long = 1102, channel: String = "stable") =
        CatalogReleaseChoice(packageName = pkg, source = "github", apkUrl = "https://github.com/example/app/releases/download/v1/app.apk",
            channel = channel, versionCode = code, signerSha256 = listOf(signer))
    private fun installed(pkg: String = shevery, signer: String = certA, code: Long = 1080) =
        InstalledAppInfo(pkg, "Provider", "v1", code, currentSignerSha256 = setOf(signer))

    @Test fun opensExactInstalledEditionAndOffersUpdateOnlyForNewerCodes() {
        val release = choice()
        assertEquals(InstallUiState.Update, ProviderInstallPolicy.state(shevery, release, installed(), true))
        for (c in listOf(0L, 1102L, 1120L)) {
            assertEquals(InstallUiState.Open, ProviderInstallPolicy.state(shevery, release, installed(code = c), true))
        }
        assertEquals(InstallUiState.Open, ProviderInstallPolicy.state(shevery, choice(code = 0), installed(), true))
        assertEquals(InstallUiState.Open, ProviderInstallPolicy.state(shevery, release, installed(), false))
    }

    @Test fun sharedPackageDoesNotCrossAttributeOfficialAndNext() {
        val system = installed(pkg = official, signer = certA)
        val original = choice(pkg = official, signer = certA)
        val next = choice(pkg = official, signer = certB, code = 2208)
        assertTrue(ProviderInstallPolicy.matchingPackage(official, original, system))
        assertFalse(ProviderInstallPolicy.matchingPackage(official, next, system))
        assertEquals(InstallUiState.Install, ProviderInstallPolicy.state(official, next, system, true))
        assertFalse(ProviderInstallPolicy.matchingPackage(official, original, installed(pkg = shevery)))
    }

    @Test fun unknownOrIncompleteSigningAndExperimentalChannelsNeverOfferUpdate() {
        assertEquals(InstallUiState.Install, ProviderInstallPolicy.state(shevery, choice(), null, true))
        assertEquals(InstallUiState.Install, ProviderInstallPolicy.state(shevery, choice(),
            installed().copy(currentSignerSha256 = emptySet()), true))
        assertEquals(InstallUiState.Install, ProviderInstallPolicy.state(shevery,
            choice().copy(signerSha256 = listOf(certA, certB)), installed(), true))
        assertEquals(InstallUiState.Open, ProviderInstallPolicy.state(shevery, choice(channel = "beta"), installed(), true))
        assertEquals(InstallUiState.Open, ProviderInstallPolicy.state(shevery,
            choice().copy(source = "fdroid"), installed(), true))
    }
}
