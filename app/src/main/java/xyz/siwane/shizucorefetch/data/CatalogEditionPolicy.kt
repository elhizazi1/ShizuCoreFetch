package xyz.siwane.shizucorefetch.data

object CatalogEditionPolicy {
    data class Selection(val choice: CatalogReleaseChoice, val sourceConfirmed: Boolean)
    private val tvMarker = Regex("(?:^|[._-])(?:tv|androidtv|leanback)(?=[._-]|$)", RegexOption.IGNORE_CASE)
    private val phoneMarker = Regex("(?:^|[._-])(?:phone|mobile|handheld)(?=[._-]|$)", RegexOption.IGNORE_CASE)
    private val abiMarkers = linkedMapOf(
        "arm64-v8a" to "arm64[-_.]?v8a|aarch64|arm64",
        "armeabi-v7a" to "armeabi[-_.]?v7a|armv7a|armv7",
        "x86_64" to "x86[-_.]64|amd64",
        "x86" to "x86|i[3-6]86"
    )

    fun device(choice: CatalogReleaseChoice): String {
        val name = choice.apkUrl.substringBefore('?').substringAfterLast('/')
        return when {
            tvMarker.containsMatchIn(choice.packageName) || tvMarker.containsMatchIn(name) -> "tv"
            phoneMarker.containsMatchIn(choice.packageName) || phoneMarker.containsMatchIn(name) -> "phone"
            choice.device == "mobile" -> "phone"
            else -> choice.device
        }
    }

    private fun abiRank(url: String, supported: List<String>): Int {
        val name = url.substringBefore('?').substringAfterLast('/')
        if (Regex("(?:^|[._-])(?:universal|all[-_.]?abi)(?=[._-]|$)", RegexOption.IGNORE_CASE).containsMatchIn(name)) return 0
        val abi = abiMarkers.entries.firstOrNull { (_, pattern) ->
            Regex("(?:^|[._-])(?:$pattern)(?=[._-]|$)", RegexOption.IGNORE_CASE).containsMatchIn(name)
        }?.key ?: return supported.size + 1
        return supported.indexOf(abi).takeIf { it >= 0 }?.plus(1) ?: Int.MAX_VALUE
    }

    fun compatible(choice: CatalogReleaseChoice, androidTv: Boolean, abis: List<String>): Boolean {
        if (choice.apkUrl.isBlank() || abiRank(choice.apkUrl, abis) == Int.MAX_VALUE) return false
        val device = device(choice)
        return if (androidTv) device in setOf("tv", "universal") else device != "tv"
    }

    fun select(
        choices: List<CatalogReleaseChoice>, androidTv: Boolean, abis: List<String>,
        installedSources: Map<String, String> = emptyMap()
    ): Selection? {
        val matching = choices.filter { compatible(it, androidTv, abis) }
        val candidate = matching.sortedWith(
            compareBy<CatalogReleaseChoice> { if (it.packageName in installedSources) 0 else 1 }
                .thenBy { if (it.channel == "stable") 0 else 1 }
                .thenBy { if (device(it) == if (androidTv) "tv" else "phone") 0 else 1 }
                .thenBy { abiRank(it.apkUrl, abis) }
        ).firstOrNull() ?: return choices.firstOrNull { it.apkUrl.isNotBlank() }?.let { Selection(it, false) }

        if (candidate.packageName !in installedSources) return Selection(candidate, true)
        val known = installedSources[candidate.packageName].orEmpty()
        val samePackage = matching.filter { it.packageName == candidate.packageName && it.channel == candidate.channel }
        if (known.isNotBlank()) {
            val matchingSource = samePackage.filter { it.source == known }.minByOrNull { abiRank(it.apkUrl, abis) }
            return matchingSource?.let { Selection(it, true) } ?: Selection(candidate, false)
        }
        // No reliable installer information: do not silently pick among several distributions.
        val sources = choices.filter { it.packageName == candidate.packageName && it.channel == candidate.channel }
            .map { it.source }.filter { it.isNotBlank() }.distinct()
        return Selection(candidate, sources.size == 1)
    }
}
