package xyz.siwane.shizucorefetch.data

import java.util.Locale

/** Shared package IDs do not identify a Shizuku implementation; its current signers do. */
internal object ProviderInstallPolicy {
    private val sha256 = Regex("[0-9a-f]{64}")

    private fun normalized(values: Collection<String>): Set<String> =
        values.map { it.lowercase(Locale.ROOT) }.toSet().takeIf { it.all(sha256::matches) }.orEmpty()

    fun matchingPackage(expectedPackage: String, choice: CatalogReleaseChoice?, installed: InstalledAppInfo?): Boolean {
        if (expectedPackage.isBlank() || choice == null || installed == null ||
            expectedPackage != choice.packageName || installed.packageName != expectedPackage) return false
        val catalog = normalized(choice.signerSha256)
        return catalog.isNotEmpty() && catalog == normalized(installed.currentSignerSha256)
    }

    fun state(
        expectedPackage: String,
        choice: CatalogReleaseChoice?,
        installed: InstalledAppInfo?,
        compatible: Boolean
    ): InstallUiState {
        if (!matchingPackage(expectedPackage, choice, installed) || choice == null || installed == null) {
            return InstallUiState.Install
        }
        return if (compatible && choice.channel == "stable" && choice.source == "github" &&
            choice.apkUrl.isNotBlank() && installed.versionCode > 0 && choice.versionCode > installed.versionCode)
            InstallUiState.Update else InstallUiState.Open
    }
}
