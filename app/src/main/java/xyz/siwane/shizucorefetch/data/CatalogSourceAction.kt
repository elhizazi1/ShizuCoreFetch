package xyz.siwane.shizucorefetch.data

import java.net.URI

/** The source button follows the actual selected distribution, never a guessed GitHub URL. */
internal object CatalogSourceAction {
    data class Destination(val source: String, val url: String)

    private val packageId = Regex("[A-Za-z][A-Za-z0-9_]*(?:[.][A-Za-z0-9_]+)+")
    private val pathPart = Regex("[A-Za-z0-9_.-]+")
    private fun validPart(s: String) = pathPart.matches(s) && s !in listOf(".", "..")
    private fun safeUri(value: String): URI? = runCatching { URI(value) }.getOrNull()?.takeIf {
        it.scheme == "https" && it.host != null && it.rawUserInfo == null &&
            it.port in listOf(-1, 443) && it.rawFragment == null && it.rawPath == it.path &&
            !it.path.orEmpty().contains("//") && !value.contains('\\')
    }

    fun githubProject(owner: String, repo: String): String? = if (
        Regex("[A-Za-z0-9-]+").matches(owner) && validPart(repo)
    ) "https://github.com/$owner/$repo" else null

    /** A release link is enough to recover the public GitLab project, including nested groups. */
    fun gitlabProject(url: String): String? {
        val uri = safeUri(url) ?: return null
        if (uri.host != "gitlab.com" || uri.rawQuery != null) return null
        val path = uri.path.removePrefix("/").trimEnd('/')
        if (path.substringBefore('/') in setOf("api", "users", "groups", "explore", "dashboard", "help", "oauth")) return null
        val project = path.substringBefore("/-/")
        val parts = project.split('/')
        if (parts.size !in 2..12 || parts.any { !validPart(it) }) return null
        if (path != project && !path.startsWith("$project/-/releases/") && path != "$project/-/releases") return null
        return "https://gitlab.com/$project"
    }

    fun gitlabNamespace(url: String): String? =
        gitlabProject(url)?.removePrefix("https://gitlab.com/")?.substringBeforeLast('/')

    fun resolve(
        selected: CatalogReleaseChoice?,
        choices: List<CatalogReleaseChoice>,
        listingSource: String,
        listingUrl: String,
        primaryApkUrl: String,
        packageName: String,
        repoOwner: String,
        repoName: String,
        legacyUrl: String = ""
    ): Destination? {
        val edition = selected ?: choices.firstOrNull { primaryApkUrl.isNotBlank() && it.apkUrl == primaryApkUrl }
            ?: choices.firstOrNull { it.apkUrl.isNotBlank() || it.playUrl.isNotBlank() }
        val listed = CatalogSourceFilters.listingSource(listingUrl)
            .ifBlank { CatalogSourceFilters.listingSource(legacyUrl) }
        val source = edition?.source?.takeIf { it.isNotBlank() }
            ?: listed.ifBlank { listingSource.ifBlank {
                if (githubProject(repoOwner, repoName) == legacyUrl) "github" else ""
            } }
        val pkg = (edition?.packageName?.takeIf(String::isNotBlank) ?: packageName).takeIf(packageId::matches)
        val url = when (source) {
            "github" -> githubProject(repoOwner, repoName)
            "gitlab" -> gitlabProject(listingUrl) ?: gitlabProject(legacyUrl)
            "fdroid" -> pkg?.let { "https://f-droid.org/packages/$it/" }
            "izzy" -> pkg?.let { "https://apt.izzysoft.de/fdroid/index/apk/$it" }
            "google_play" -> pkg?.let {
                val canonical = "https://play.google.com/store/apps/details?id=$it"
                val declared = edition?.playUrl.orEmpty().ifBlank { listingUrl.ifBlank { legacyUrl } }
                canonical.takeIf { declared == canonical }
            }
            else -> null
        } ?: return null
        return Destination(source, url)
    }

    /** Only a declared repository owner can group projects; unknown owners must not match. */
    fun developerKey(repoOwner: String, repoName: String, listingUrl: String, legacyUrl: String): String? {
        val gitlab = gitlabNamespace(listingUrl) ?: gitlabNamespace(legacyUrl)
        if (gitlab != null) return "gitlab:$gitlab"
        return githubProject(repoOwner, repoName)?.let { "github:$repoOwner" }
    }
}
