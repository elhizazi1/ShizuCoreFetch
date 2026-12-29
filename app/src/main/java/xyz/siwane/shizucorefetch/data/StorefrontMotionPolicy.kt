package xyz.siwane.shizucorefetch.data

import java.util.Locale
import kotlin.math.roundToInt

internal object StorefrontMotionPolicy {
    fun <T> featured(
        items: List<T>,
        name: (T) -> String,
        packageName: (T) -> String,
        repository: (T) -> String,
        banner: (T) -> String
    ): List<T> {
        val seenRepos = HashSet<String>()
        val seenPackages = HashSet<String>()
        val seenPublisherNames = HashSet<Pair<String, String>>()
        return items.asReversed().filter { item ->
            val repo = repository(item).trim().lowercase(Locale.ROOT).removeSuffix("/")
                .removePrefix("https://github.com/").removeSuffix(".git")
            val pkg = packageName(item).trim().lowercase(Locale.ROOT)
            val label = name(item).trim().lowercase(Locale.ROOT).filter(Char::isLetterOrDigit)
            if (pkg == "xyz.siwane.shizucorefetch" || label == "shizucorefetch" || repo == "elhizazi1/shizucorefetch") return@filter false
            val publisherAndName = (repo.substringBefore('/') to label).takeIf { it.first.isNotBlank() && label.isNotBlank() }
            if (banner(item).isBlank() || pkg in seenPackages || repo in seenRepos || publisherAndName in seenPublisherNames) return@filter false
            if (repo.isNotBlank()) seenRepos.add(repo)
            if (pkg.isNotBlank()) seenPackages.add(pkg)
            if (publisherAndName != null) seenPublisherNames.add(publisherAndName)
            true
        }.take(12)
    }

    fun providerRemainingMillis(progress: Float, dwellMillis: Int = 5_500): Int {
        val completed = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
        return ((1f - completed) * dwellMillis.coerceAtLeast(1)).roundToInt().coerceAtLeast(1)
    }

    fun nextProvider(index: Int, direction: Int, count: Int): Pair<Int, Int> {
        if (count <= 1) return 0 to 1
        val current = index.coerceIn(0, count - 1)
        val movement = when (current) {
            0 -> 1
            count - 1 -> -1
            else -> if (direction < 0) -1 else 1
        }
        return current + movement to movement
    }
}
