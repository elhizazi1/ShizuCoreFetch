package xyz.siwane.shizucorefetch.data

internal object RatingInstallPolicy {
    /** Use exact catalog package IDs only. Downloaded files and app names aren't install evidence. */
    fun hasInstalledEdition(
        applicationPackage: String,
        editionPackages: Iterable<String>,
        isInstalled: (String) -> Boolean
    ): Boolean = (sequenceOf(applicationPackage) + editionPackages.asSequence())
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinct()
        .any(isInstalled)
}
