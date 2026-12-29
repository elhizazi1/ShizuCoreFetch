package xyz.siwane.shizucorefetch.data

/** Only reuse metadata if Android still reports the exact same installed revision. */
internal class InstalledRevisionCache<T> {
    data class Revision(
        val firstInstallAt: Long,
        val lastUpdateAt: Long,
        val versionCode: Long,
        val versionName: String?,
        val savedSource: String,
        val inspectSigner: Boolean,
        val localeTag: String
    )

    private data class Entry<T>(val revision: Revision, val value: T)
    private val entries = mutableMapOf<String, Entry<T>>()

    fun retainPackages(packages: Set<String>) {
        entries.keys.retainAll(packages)
    }

    fun read(packageName: String, revision: Revision, load: () -> T): T {
        val previous = entries[packageName]
        if (previous != null && previous.revision == revision) return previous.value
        return load().also { entries[packageName] = Entry(revision, it) }
    }
}
