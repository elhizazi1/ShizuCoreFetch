package xyz.siwane.shizucorefetch.data

internal object LibraryUpdatePolicy {
    fun <T> uniqueAvailable(
        apps: Iterable<T>,
        states: Map<String, InstallUiState>,
        hiddenIds: Set<String>,
        id: (T) -> String,
        packageName: (T) -> String?
    ): List<T> = apps.asSequence()
        .filter { id(it) !in hiddenIds && states[id(it)] is InstallUiState.Update }
        .distinctBy { packageName(it)?.takeIf(String::isNotBlank)?.let { pkg -> "package:$pkg" } ?: "app:${id(it)}" }
        .toList()

    fun badgeText(count: Int): String? = when {
        count <= 0 -> null
        count > 99 -> "99+"
        else -> count.toString()
    }
}
