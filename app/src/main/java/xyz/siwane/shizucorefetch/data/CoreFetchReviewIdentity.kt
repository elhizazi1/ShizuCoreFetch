package xyz.siwane.shizucorefetch.data

import java.util.Locale

/** Exact aliases for historical central review threads, not install/package identities. */
internal object CoreFetchReviewIdentity {
    private val legacyKeys = mapOf("xyz.siwane.drawix.pro" to "xyz.siwane.drawixpro")
    private val issueSuffix = Regex(""" \[([^\[\]]+)]$""")

    fun keys(packageName: String): List<String> {
        val canonical = packageName.lowercase(Locale.ROOT)
        return listOfNotNull(canonical, legacyKeys[canonical])
    }

    fun matches(title: String, keys: List<String>): Boolean {
        val pkg = issueSuffix.find(title.trim())?.groupValues?.get(1) ?: return false
        return pkg.lowercase(Locale.ROOT) in keys
    }
}
