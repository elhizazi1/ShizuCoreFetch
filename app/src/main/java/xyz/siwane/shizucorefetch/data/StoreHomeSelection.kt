package xyz.siwane.shizucorefetch.data

/** The two home presentations never show the same application twice. Selection preserves input ranking. */
object StoreHomeSelection {
    /** Only call for the already-verified section. Preserve order within both groups. */
    internal fun <T> prioritizeVerifiedPublisher(
        items: List<T>, betaOnly: (T) -> Boolean = { false }, owner: (T) -> String
    ): List<T> {
        val (publisher, rest) = items.partition { owner(it).equals("elhizazi1", ignoreCase = true) }
        val (verifiedBetaOnly, otherVerified) = rest.partition(betaOnly)
        return publisher + verifiedBetaOnly + otherVerified
    }

    /** Verified stable cards already represent their project; only beta-only projects need another shelf slot. */
    internal fun <T> verifiedShelf(
        stable: List<T>, beta: List<T>, identity: (T) -> Pair<String, String>
    ): List<T> {
        val stableIds = stable.mapTo(hashSetOf(), identity)
        return stable + beta.filterNot { identity(it) in stableIds }.distinctBy(identity)
    }

    fun <T> split(items: List<T>, id: (T) -> String, preferred: (T) -> Boolean, classicLimit: Int = 3): Pair<List<T>, List<T>> {
        val unique = items.distinctBy(id)
        val preferredItems = unique.filter(preferred).take(classicLimit.coerceAtLeast(0))
        val classic = if (preferredItems.isNotEmpty()) preferredItems else unique.take(classicLimit.coerceAtLeast(0))
        val selected = classic.map(id).toSet()
        return classic to unique.filter { id(it) !in selected }
    }
}
