package xyz.siwane.shizucorefetch.data

import kotlinx.coroutines.CancellationException

/** Coordinates the two public resources without making the optional page a UI prerequisite. */
internal suspend fun refreshCoreFetch(
    loadCatalog: suspend () -> String,
    loadCompanion: suspend () -> String?,
    cachedGeneration: String?,
    cachedApps: List<StoreAppDto>?,
    cachedSupplementReady: Boolean = false,
    onPrimaryReady: suspend () -> Unit = {},
    requireModeration: Boolean = false,
    emit: suspend (List<StoreAppDto>) -> Unit
): CoreFetchCatalog.Snapshot {
    val base = CoreFetchCatalog.decodeBase(loadCatalog(), requireModeration)
    require(base.apps.isNotEmpty()) { "The new CoreFetch catalog is empty." }
    val sameGeneration = base.generatedAt.isNotBlank() && cachedGeneration == base.generatedAt
    val initial = if (sameGeneration) {
        FossCatalogPolicy.filter((base.apps + cachedApps.orEmpty().filter { it.sectionKind in listOf("pending", "beta") }).distinctBy { it.id }, base.blockedAppIds)
    } else base.apps
    emit(initial)
    onPrimaryReady()
    if (sameGeneration && cachedSupplementReady) {
        return CoreFetchCatalog.Snapshot(base.generatedAt, initial, true)
    }
    // Start the optional request after publishing the primary catalog; on a slow
    // connection it cannot compete with the APK index for the first screen.
    val html = try {
        loadCompanion()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
    val merged = CoreFetchCatalog.mergeSupplement(base, html)
    return if (merged.hasSupplement) {
        if (merged.apps != initial) emit(merged.apps)
        merged
    } else CoreFetchCatalog.Snapshot(base.generatedAt, initial, false)
}
