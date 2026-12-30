package xyz.siwane.shizucorefetch.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ManifestPermission(val name: String, val minSdk: Int = 0, val maxSdk: Int = 0)

internal object DetailsData {
    val permissionName = Regex("[A-Za-z_][A-Za-z0-9_]*(?:[.][A-Za-z0-9_]+){1,24}")
    val localeKey = Regex("(?:[A-Za-z]{2,3}(?:[-_][A-Za-z0-9]{2,8}){0,3}|default)")

    fun locale(entries: Map<String, StoreLocaleOverride>, language: String): StoreLocaleOverride? {
        fun norm(s: String) = s.trim().replace('_', '-').lowercase(java.util.Locale.ROOT)
        val key = norm(language)
        return entries.entries.firstOrNull { norm(it.key) == key }?.value
            ?: entries.entries.firstOrNull { norm(it.key) == key.substringBefore('-') }?.value
    }

    fun description(
        publisher: Map<String, StoreLocaleOverride>,
        fastlane: Map<String, StoreLocaleOverride>,
        language: String,
        field: (StoreLocaleOverride) -> String?
    ): String {
        fun norm(tag: String) = tag.trim().replace('_', '-').lowercase(java.util.Locale.ROOT)
        val requested = norm(language)
        val base = requested.substringBefore('-')
        fun select(values: Map<String, StoreLocaleOverride>): String? {
            if (values.isEmpty() || base.isBlank() || base == "default") return null
            val matches = values.entries.mapNotNull { (tag, value) ->
                field(value)?.takeIf(String::isNotBlank)?.let { norm(tag) to it }
            }.toMap()
            matches[requested]?.let { return it }
            if (base == "zh") {
                val traditional = requested.split('-').any { it in setOf("hant", "tw", "hk", "mo") }
                val preferred = if (traditional) listOf("zh-hant", "zh-tw", "zh-hk", "zh-mo")
                    else listOf("zh-hans", "zh-cn", "zh-sg")
                return preferred.firstNotNullOfOrNull { matches[it] } ?: matches[base]
            }
            return matches[base]
                ?: matches.keys.sorted().firstOrNull { it.startsWith("$base-") }?.let { matches[it] }
        }
        return text(select(publisher), publisher["default"]?.let(field), select(fastlane))
    }

    /** Localized notes are valid only for the exact base package/distribution/version, not a sibling edition. */
    fun releaseNotes(
        publisher: Map<String, StoreLocaleOverride>,
        language: String,
        basePackage: String,
        baseTag: String,
        baseVersionName: String,
        baseVersionCode: Long,
        baseSource: String,
        selected: CatalogReleaseChoice?,
        original: String
    ): String {
        fun normalized(value: String): String = value.trim().replace(Regex("^[vV](?=\\d)"), "")
        if (baseTag.isBlank() || basePackage.isBlank()) return ""
        if (selected != null &&
            (selected.packageName != basePackage || selected.apkUrl.isBlank() ||
                normalized(selected.versionTag.ifBlank { selected.versionName }) != normalized(baseTag) ||
                (baseSource.isNotBlank() && selected.source != baseSource) ||
                (baseVersionCode > 0 && selected.versionCode != baseVersionCode) ||
                (baseVersionName.isNotBlank() && normalized(selected.versionName) != normalized(baseVersionName)))) {
            return ""
        }
        fun matched(item: StoreLocaleOverride): String? =
            item.changelog?.takeIf {
                it.isNotBlank() && baseVersionCode > 0 &&
                    item.changelog_version_code == baseVersionCode && baseVersionName.isNotBlank() &&
                    normalized(item.changelog_version_name.orEmpty()) == normalized(baseVersionName)
            }
        val localized = description(publisher.filterKeys { it != "default" }, emptyMap(), language, ::matched)
        return text(localized, original, publisher["default"]?.let(::matched))
    }

    // Ads and review routing use the original response separately during migration.
    fun legacyDetails(catalogOnly: Boolean, legacy: AppFullMetadata?): AppFullMetadata? =
        if (catalogOnly) null else legacy

    fun sourceType(value: String, legacyOpen: Boolean = false): String = when (value) {
        "open_source", "source_available", "closed_source", "no_source_found", "source_unverified" -> value
        else -> if (legacyOpen) "open_source" else "source_unverified"
    }

    fun sdkLevels(min: Any?, target: Any?): Pair<Int, Int> {
        fun level(value: Any?) = when (value) {
            is Int -> value.takeIf { it in 1..65535 } ?: 0
            is Long -> value.takeIf { it in 1L..65535L }?.toInt() ?: 0
            else -> 0
        }
        val lo = level(min)
        val hi = level(target)
        return if (hi > 0 && lo > hi) 0 to 0 else lo to hi
    }

    fun androidVersionLabel(api: Int, minimum: Boolean): String {
        val version = when (api) {
            16 -> "4.1"; 17 -> "4.2"; 18 -> "4.3"; 19 -> "4.4"; 20 -> "4.4W"
            21 -> "5.0"; 22 -> "5.1"; 23 -> "6.0"; 24 -> "7.0"; 25 -> "7.1"
            26 -> "8.0"; 27 -> "8.1"; 28 -> "9"; 29 -> "10"; 30 -> "11"
            31 -> "12"; 32 -> "12L"; in 33..37 -> (api - 20).toString()
            else -> null
        }
        return (version?.let { "Android $it" } ?: "API $api") + if (minimum) "+" else ""
    }

    fun text(vararg values: String?): String = values.firstOrNull { !it.isNullOrBlank() }.orEmpty()
}
