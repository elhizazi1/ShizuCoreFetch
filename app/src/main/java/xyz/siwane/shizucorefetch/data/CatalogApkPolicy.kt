package xyz.siwane.shizucorefetch.data

import java.net.URI

/** UI labels and the installer dispatch must use the same decision. */
object CatalogApkPolicy {
    enum class Action { INSTALL, DOWNLOAD, NONE }
    private val stableTag = Regex("^(?:v|release[-_.]?)?[0-9]+(?:[._-][0-9]+)*(?:\\+[A-Za-z0-9.-]+)?$", RegexOption.IGNORE_CASE)
    private val prerelease = Regex("(?:^|[^a-z])(?:alpha|beta|rc|preview|nightly|canary|snapshot|experimental|dev)(?=[^a-z]|$)", RegexOption.IGNORE_CASE)
    private val tv = Regex("(?:^|[._-])(?:tv|androidtv|leanback)(?=[._-]|$)", RegexOption.IGNORE_CASE)
    private val phone = Regex("(?:^|[._-])(?:phone|mobile|handheld)(?=[._-]|$)", RegexOption.IGNORE_CASE)
    private val pkg = Regex("[A-Za-z_][A-Za-z0-9_]*(?:\\.[A-Za-z_][A-Za-z0-9_]*)+")

    fun action(role: String, verification: String, packageName: String, versionTag: String, url: String, androidTv: Boolean,
        trustedStable: Boolean = false, explicitDeviceCompatible: Boolean? = null
    ): Action {
        val uri = runCatching { URI(url) }.getOrNull() ?: return Action.NONE
        val asset = uri.path.orEmpty().substringAfterLast('/')
        if (!uri.scheme.equals("https", true) || uri.host.isNullOrBlank() || uri.userInfo != null ||
            !asset.endsWith(".apk", true)) return Action.NONE
        val compatible = explicitDeviceCompatible ?: (
            if (androidTv) tv.containsMatchIn(asset) || tv.containsMatchIn(packageName)
            else !tv.containsMatchIn(asset) && !tv.containsMatchIn(packageName)
        )
        val status = verification.trim().lowercase()
        if (status in setOf("rejected", "not_used", "ineligible")) return Action.NONE
        val testAsset = Regex("(?:^|[._-])(?:debug|unsigned|test-only)(?=[._-]|$)", RegexOption.IGNORE_CASE)
        if (testAsset.containsMatchIn(asset)) return Action.NONE
        val classified = role.trim().lowercase() in setOf("primary", "mandatory", "optional", "secondary")
        return if (compatible && !(androidTv && (phone.containsMatchIn(asset) || phone.containsMatchIn(packageName))) &&
            classified && status !in setOf("pending", "unresolved", "no_evidence", "unclassified", "unverified") &&
            pkg.matches(packageName) && (trustedStable || stableTag.matches(versionTag.trim())) &&
            !prerelease.containsMatchIn(asset) && !prerelease.containsMatchIn(versionTag)
        ) Action.INSTALL else Action.DOWNLOAD
    }
}
