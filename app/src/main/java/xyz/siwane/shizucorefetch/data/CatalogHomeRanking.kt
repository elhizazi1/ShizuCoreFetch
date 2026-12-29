package xyz.siwane.shizucorefetch.data

internal object CatalogHomeRanking {
    fun <T> latestStable(items: List<T>, stable: (T) -> Boolean, releaseTimestamp: (T) -> Long): List<T> =
        items.filter { stable(it) && releaseTimestamp(it) > 0L }.sortedByDescending(releaseTimestamp)

    /** Zero reported activity is real; missing data is not an inferred zero. */
    fun <T> byReportedCount(items: List<T>, count: (T) -> Int?): List<T> =
        items.map { it to count(it) }.sortedWith(
            compareByDescending<Pair<T, Int?>> { it.second != null }.thenByDescending { it.second }
        ).map { it.first }
}
