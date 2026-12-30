package xyz.siwane.shizucorefetch.data

import org.json.JSONObject

/**
 * A static, maintainer-approved blocklist delivered with the catalog. FOSS never falls back
 * to an invented empty blocklist when the policy is absent or malformed.
 */
internal object FossCatalogPolicy {
    private val idFormat = Regex("[A-Za-z0-9_.:#~/+-]{1,600}")
    fun blockedAppIds(root: JSONObject): Set<String> {
        val policy = root.optJSONObject("moderation")
            ?: error("CoreFetch catalog moderation policy unavailable")
        require(policy.optInt("schemaVersion") == 1) { "Unknown moderation policy" }
        val entries = policy.optJSONArray("blockedAppIds") ?: error("Missing moderation list")
        require(entries.length() <= 20_000) { "Moderation list too large" }
        return (0 until entries.length()).map { i ->
            val id = entries.getString(i)
            require(idFormat.matches(id) && id == AppBanKeys.normalize(id)) { "Invalid moderation entry" }
            id
        }.toSet()
    }

    fun filter(rows: List<StoreAppDto>, blocked: Set<String>): List<StoreAppDto> =
        if (blocked.isEmpty()) rows else rows.filterNot { AppBanKeys.normalize(it.id) in blocked }
}
