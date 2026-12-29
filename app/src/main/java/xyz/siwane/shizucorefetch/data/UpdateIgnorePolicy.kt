package xyz.siwane.shizucorefetch.data

/** Device-local update preferences, independent of catalog moderation. */
data class IgnoredUpdateRule(
    val packageName: String,
    val versionKey: String,
    val versionLabel: String
) {
    val allVersions: Boolean get() = versionKey == "*"
}

object UpdateIgnorePolicy {
    private fun clean(value: String) = value.replace('\t', ' ').trim()

    fun rule(packageName: String, versionCode: Long, versionName: String, versionTag: String,
             allVersions: Boolean): IgnoredUpdateRule? {
        if (packageName.isBlank() || packageName.any { it.isWhitespace() }) return null
        if (allVersions) return IgnoredUpdateRule(packageName, "*", "")
        val name = clean(versionName)
        val tag = clean(versionTag)
        val key = when {
            versionCode > 0 -> "code:$versionCode"
            name.isNotBlank() -> "name:$name"
            tag.isNotBlank() -> "tag:$tag"
            else -> return null
        }
        return IgnoredUpdateRule(packageName, key, name.ifBlank { tag.ifBlank { versionCode.toString() } })
    }

    fun matches(rules: Map<String, IgnoredUpdateRule>, packageName: String,
                versionCode: Long, versionName: String, versionTag: String): Boolean {
        val saved = rules[packageName] ?: return false
        return saved.allVersions ||
            rule(packageName, versionCode, versionName, versionTag, false)?.versionKey == saved.versionKey
    }

    fun visibleState(state: InstallUiState, ignored: Boolean): InstallUiState =
        if (ignored && state == InstallUiState.Update) InstallUiState.Open else state

    fun encode(rules: Map<String, IgnoredUpdateRule>): Set<String> =
        rules.values.map { "${it.packageName}\t${it.versionKey}\t${it.versionLabel}" }.toSet()

    fun decode(encoded: Set<String>): Map<String, IgnoredUpdateRule> = encoded.mapNotNull { entry ->
        val fields = entry.split('\t', limit = 3)
        if (fields.size != 3 || fields[0].isBlank() || fields[0].any { it.isWhitespace() } ||
            !(fields[1] == "*" || fields[1].startsWith("code:") ||
                fields[1].startsWith("name:") || fields[1].startsWith("tag:"))) null
        else IgnoredUpdateRule(fields[0], fields[1], fields[2])
    }.associateBy { it.packageName }
}
