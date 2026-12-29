package xyz.siwane.shizucorefetch.data

/** Resolves installed identity by exact package and updates by ordered version. */
object InstallStateResolver {

    fun resolve(
        appName: String,
        declaredPackageName: String,
        rememberedPackageName: String?,
        versionTag: String,
        installedByPackage: Map<String, InstalledAppInfo>,
        installedByName: Map<String, InstalledAppInfo>,
        remoteVersionCode: Long = 0L,
        remoteVersionName: String = ""
    ): ResolvedInstallStatus {
        val declared = declaredPackageName.trim()
        val remembered = rememberedPackageName.orEmpty().trim()
        val identity = declared.ifBlank { remembered }
        val finalMatch = installedByPackage[identity]?.takeIf { identity.isNotBlank() && it.packageName == identity }
            ?: return ResolvedInstallStatus(InstallUiState.Install, null, null, "none")
        val installedVersion = finalMatch.versionName
        val needsUpdate = if (remoteVersionCode > 0L && finalMatch.versionCode > 0L) {
            remoteVersionCode > finalMatch.versionCode
        } else {
            isNewerVersion(remoteVersionName.ifBlank { versionTag }, installedVersion)
        }
        val matchedBy = "package"

        return ResolvedInstallStatus(
            state = if (needsUpdate) InstallUiState.Update else InstallUiState.Open,
            matchedPackageName = finalMatch.packageName,
            installedVersionName = installedVersion,
            matchedBy = matchedBy
        )
    }
    // Unknown or ambiguous tags must not advertise an update.
    internal fun isNewerVersion(remote: String, installed: String?): Boolean {
        val pattern = Regex("""(?i)^v?(\d+(?:\.\d+)*)(?:\+([0-9a-z.-]+))?$""")
        fun parse(value: String?): List<String>? = pattern.matchEntire(value.orEmpty().trim())
            ?.groupValues?.get(1)?.split('.')?.map { it.trimStart('0').ifEmpty { "0" } }
        val available = parse(remote) ?: return false
        val current = parse(installed) ?: return false
        for (i in 0 until maxOf(available.size, current.size)) {
            val a = available.getOrElse(i) { "0" }
            val b = current.getOrElse(i) { "0" }
            val order = if (a.length != b.length) a.length.compareTo(b.length) else a.compareTo(b)
            if (order != 0) return order > 0
        }
        return false
    }
}
