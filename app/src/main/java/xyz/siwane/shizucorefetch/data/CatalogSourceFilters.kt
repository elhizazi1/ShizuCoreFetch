package xyz.siwane.shizucorefetch.data

import java.net.URI
import java.util.Locale

/** Sources are a separate facet; a project repository is not a download source. */
internal object CatalogSourceFilters {
    val stores = listOf("github", "fdroid", "google_play", "izzy", "gitlab")

    fun listingSource(url: String): String {
        val uri = runCatching { URI(url) }.getOrNull() ?: return ""
        if (uri.scheme != "https" || uri.rawUserInfo != null || uri.port != -1 || uri.rawFragment != null) return ""
        val path = uri.path.orEmpty()
        return when (uri.host?.lowercase(Locale.ROOT)) {
            "github.com" -> "github".takeIf { Regex("/[A-Za-z0-9-]+/[A-Za-z0-9_.-]+/releases(?:/tag/.+)?/?").matches(path) }
            "f-droid.org" -> "fdroid".takeIf { path.startsWith("/packages/") }
            "apt.izzysoft.de" -> "izzy".takeIf { path.startsWith("/fdroid/index/apk/") }
            "gitlab.com" -> "gitlab".takeIf { path.contains("/-/releases/") && !path.contains("..") }
            "play.google.com" -> "google_play".takeIf { path == "/store/apps/details" }
            else -> null
        }.orEmpty()
    }

    /** Same evidence drives filter membership and the source badges. No repository-only guesses. */
    fun sources(
        choices: List<CatalogReleaseChoice>,
        listingSource: String,
        primaryApkUrl: String = "",
        preferredSource: String = ""
    ): List<String> {
        val usable = choices.filter { it.source in stores && (it.apkUrl.isNotBlank() || it.playUrl.isNotBlank()) }
        if (usable.isEmpty()) return listOf(listingSource).filter { it in stores }
        val distinct = usable.map { it.source }.distinct()
        val primary = usable.firstOrNull { primaryApkUrl.isNotBlank() && it.apkUrl == primaryApkUrl }?.source
        val ordered = listOfNotNull(preferredSource.takeIf { it in distinct }, primary) + distinct
        return ordered.distinct()
    }

    fun matches(
        sourceType: String,
        choices: List<CatalogReleaseChoice>,
        listingSource: String,
        selectedStore: String,
        openSourceOnly: Boolean
    ): Boolean {
        if (openSourceOnly && sourceType != "open_source") return false
        return selectedStore.isEmpty() || selectedStore in sources(choices, listingSource)
    }
}
