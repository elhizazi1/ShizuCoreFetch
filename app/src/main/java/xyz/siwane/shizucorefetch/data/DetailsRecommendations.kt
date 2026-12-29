package xyz.siwane.shizucorefetch.data

import java.util.Locale
import kotlin.random.Random

/** Gives functional matches first, with a repeatable shuffle for one details-screen visit. */
internal object DetailsRecommendations {
    private const val LIMIT = 6
    private val general = setOf("misc", "other", "uncategorized", "utility", "utilities", "tools", "أدوات", "أخرى", "未分类", "工具")
    private val genericTopics = setOf("android", "android-app", "app", "apk", "shizuku", "shizucorefetch",
        "shizu-store", "shizustore", "root", "kotlin", "java", "jetpack-compose", "open-source", "foss")
    private val knownModes = setOf("primary", "mandatory", "required", "optional", "secondary")

    data class App(
        val id: String,
        val packageName: String = "",
        val repository: String = "",
        val categories: Set<String> = emptySet(),
        val topics: List<String> = emptyList(),
        val mode: String = "",
        val section: String = "stable"
    )

    fun select(current: App, catalog: List<App>, excludedIds: Set<String>, seed: Long): List<String> {
        val currentPackage = current.packageName.normalized()
        val currentRepo = current.repository.normalized()
        val categories = current.categories.normalized() - general
        val topics = current.topics.normalized() - (genericTopics + general)
        val mode = current.mode.normalized()
        val random = Random(seed)
        val buckets = catalog.asSequence()
            .filter { it.section == "stable" && it.id.isNotBlank() && it.id != current.id && it.id !in excludedIds }
            .filterNot {
                val candidatePackage = it.packageName.normalized()
                (currentPackage.isNotEmpty() && candidatePackage == currentPackage) ||
                    (currentRepo.isNotEmpty() && it.repository.normalized() == currentRepo &&
                        (currentPackage.isEmpty() || candidatePackage.isEmpty()))
            }
            .sortedBy { it.id }
            .distinctBy { it.id }
            .groupBy { candidate ->
                when {
                    topics.any { it in candidate.topics.normalized() } -> 3
                    categories.any { it in candidate.categories.normalized() } -> 2
                    mode in knownModes && candidate.mode.normalized() == mode -> 1
                    else -> 0
                }
            }
        val seenPackages = mutableSetOf<String>()
        val seenPackageLessRepos = mutableSetOf<String>()
        return (3 downTo 0).asSequence()
            .flatMap { rank -> buckets[rank].orEmpty().shuffled(random).asSequence() }
            .filter { candidate ->
                val pkg = candidate.packageName.normalized()
                val repo = candidate.repository.normalized()
                if (pkg.isNotEmpty()) seenPackages.add(pkg)
                else repo.isEmpty() || seenPackageLessRepos.add(repo)
            }
            .take(LIMIT)
            .map { it.id }
            .toList()
    }

    private fun String.normalized() = trim().lowercase(Locale.ROOT)
    private fun Iterable<String>.normalized() = map { it.normalized() }.filter(String::isNotEmpty).toSet()
}
