package xyz.siwane.shizucorefetch.data

/**
 * "Installed Apps" must list each installed package once. The catalog can hold several
 * entries for the same package (a stable release plus a beta or unconfirmed entry); all of
 * them resolve to the installed app, so keep the most trustworthy one. A package that is
 * already listed under "Updates" is left out, so it never shows in both sections.
 */
object LibraryInstalledPolicy {
    private fun rank(kind: String): Int = when (kind) {
        "", "stable", "verified", "provider" -> 0
        "pending" -> 2
        "beta" -> 3
        else -> 1 // unconfirmed and anything new
    }

    fun <T> unique(
        apps: List<T>,
        isInstalled: (T) -> Boolean,
        packageName: (T) -> String,
        id: (T) -> String,
        kind: (T) -> String,
        listedInUpdates: List<T> = emptyList()
    ): List<T> {
        fun key(app: T) = packageName(app).trim().lowercase().ifEmpty { id(app) }
        val updating = listedInUpdates.mapTo(HashSet()) { key(it) }
        return apps.filter(isInstalled)
            .groupBy { key(it) }
            .filterKeys { it !in updating }
            .values
            .map { group -> group.minByOrNull { rank(kind(it)) }!! }
    }
}
