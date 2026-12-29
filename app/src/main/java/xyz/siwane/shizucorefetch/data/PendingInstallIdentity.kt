package xyz.siwane.shizucorefetch.data

/**
 * An unconfirmed catalog entry matches an installed app by package name only, which is not enough: its APK can be
 * another app's build (a repo named "shaders" that hosts MT Manager). The entry counts as installed only when the
 * installed app's label also looks like the entry's own name or repository name.
 */
object PendingInstallIdentity {
    fun sameApp(installedLabel: String?, vararg entryNames: String): Boolean {
        val installed = InstalledAppsScanner.normalizeName(installedLabel.orEmpty())
        if (installed.length < 3) return false
        return entryNames.any { raw ->
            val name = InstalledAppsScanner.normalizeName(raw)
            if (name.length < 3) false
            else if (name == installed) true
            else {
                val shorter = minOf(name.length, installed.length)
                val longer = maxOf(name.length, installed.length)
                (name.contains(installed) || installed.contains(name)) && shorter * 2 >= longer
            }
        }
    }
}
