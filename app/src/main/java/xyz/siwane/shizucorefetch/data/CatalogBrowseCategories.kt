package xyz.siwane.shizucorefetch.data

import java.util.Locale

/** Functional browse categories mirror the web filter, not Shizuku verification or APK trust. */
internal object CatalogBrowseCategories {
    private val buckets = linkedMapOf(
        "adb" to Regex("""\badb\b|terminal|\bshell\b|logcat|termux|console|command"""),
        "system" to Regex("""freez|debloat|\bdisable|uninstall|app manager|permission|\broot\b|tweak|tuner|system|package"""),
        "custom" to Regex("""theme|launcher|\bicons?\b|\bfont|wallpaper|customi|material|dark mode|gesture|navigation|status ?bar|overlay|\bui\b"""),
        "net" to Regex("""\bdns\b|\bvpn\b|wi-?fi|network|proxy|firewall|hotspot|bluetooth|tether|internet"""),
        "media" to Regex("""audio|music|sound|equalizer|video|camera|screen ?record|screenshot|player|media|volume|haptic"""),
        "game" to Regex("""\bgame|controller|gamepad|keymap|remap|macro|auto ?click|clicker|touch|keyboard"""),
        "files" to Regex("""\bfiles?\b|storage|backup|\bsync|transfer|explorer"""),
        "inst" to Regex("""install|\bstore\b|updater|obtainium|sideload"""),
        "power" to Regex("""battery|\bpower|doze|performance|boost|refresh rate|display|brightness""")
    )
    val order = buckets.keys.toList() + "misc"

    /** Each section lists its members once and preserves the caller's ranking and the web topic order. */
    fun <T> sections(items: List<T>, id: (T) -> String, tags: (T) -> Set<String>): List<Pair<String, List<T>>> {
        val byCategory = HashMap<String, MutableList<T>>()
        for (app in items.distinctBy(id)) {
            for (key in tags(app)) byCategory.getOrPut(key) { mutableListOf() }.add(app)
        }
        return order.mapNotNull { key -> byCategory[key]?.let { key to it } }
    }

    fun classify(vararg fields: String): Set<String> {
        val terms = fields.joinToString(" ") { it.take(1_024) }.lowercase(Locale.ROOT)
        return buckets.filterValues { it.containsMatchIn(terms) }.keys.toSet().ifEmpty { setOf("misc") }
    }
}
