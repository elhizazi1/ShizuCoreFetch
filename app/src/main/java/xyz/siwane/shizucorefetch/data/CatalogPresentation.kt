package xyz.siwane.shizucorefetch.data

/** Presentation is shared by badge labels, colors, filters and counts. A legacy boolean is not a dependence proof. */
object CatalogPresentation {
    private val languages = setOf("kotlin", "java", "c", "c++", "c#", "dart", "javascript", "typescript", "python", "html", "css", "shell", "batchfile", "rust", "go", "swift", "objective-c", "vue", "svelte")
    fun kind(value: String): String = value.trim().lowercase().takeIf { it in setOf("primary", "optional", "secondary") }.orEmpty()
    fun badgeState(declaredKind: String, verification: String): String {
        val status = verification.trim().lowercase()
        if (status in setOf("rejected", "not_used", "ineligible")) return "pending"
        val explicit = kind(declaredKind)
        if (explicit.isNotBlank()) return explicit
        return if (status in setOf("pending", "unresolved", "no_evidence")) "pending" else "unclassified"
    }
    /** Beta is a build channel, not a verified Shizuku dependency. */
    fun matchesDependencyFilter(section: String, declaredKind: String, verification: String, filter: String): Boolean =
        when (section) {
            "beta" -> filter == "unclassified"
            "provider", "pending" -> false
            else -> badgeState(declaredKind, verification) == filter
        }
    fun category(value: String, arabic: Boolean): String {
        val trimmed = value.trim()
        return if (trimmed.isBlank() || trimmed.lowercase() in languages || trimmed == "Uncategorized") {
            if (arabic) "غير مصنّف" else "Uncategorized"
        } else trimmed
    }
}
