package xyz.siwane.shizucorefetch.data

import java.net.URI

internal object CoreFetchAppLink {
    private val packageId = Regex("[A-Za-z][A-Za-z0-9_]*(?:[.][A-Za-z][A-Za-z0-9_]*)+")
    fun shareUrl(packageName: String): String? = packageName.trim()
        .takeIf { it.length <= 255 && packageId.matches(it) }
        ?.let { "https://corefetch.siwane.xyz/details?id=$it" }

    fun destination(raw: String): String? {
        if (raw.length > 512) return null
        val url = try { URI(raw) } catch (_: java.net.URISyntaxException) { return null }
        if (url.scheme != "https" || url.rawAuthority != "corefetch.siwane.xyz" ||
            url.rawPath != "/app/open" || url.rawFragment != null) return null
        val query = url.rawQuery ?: return null
        if (!query.startsWith("id=")) return null
        return query.substring(3).takeIf { it.length <= 255 && packageId.matches(it) }
    }
}
