package xyz.siwane.shizucorefetch.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/** A live package snapshot; PackageManager queries run off the UI thread. */
object InstalledAppsScanner {
    private val metadata = InstalledRevisionCache<InstalledAppInfo>()

    @Synchronized
    fun scan(context: Context, providerPackages: Set<String>): Map<String, InstalledAppInfo>? {
        val pm = context.packageManager
        // The manifest declares QUERY_ALL_PACKAGES. One bulk query returns current-user installs.
        // Do not query every absent catalog entry individually or request Android manifest metadata.
        val packages = runCatching { pm.getInstalledPackages(0) }.getOrNull() ?: return null
        metadata.retainPackages(packages.mapTo(HashSet()) { it.packageName })
        val results = HashMap<String, InstalledAppInfo>(packages.size)
        val sourcePrefs = context.getSharedPreferences("corefetch_catalog_installs", Context.MODE_PRIVATE)
        val localeTag = context.resources.configuration.locales.toLanguageTags()
        for (pkg in packages) {
            val packageName = pkg.packageName
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkg.longVersionCode
                else @Suppress("DEPRECATION") pkg.versionCode.toLong()
            val rememberedSource = sourcePrefs.getString(packageName, "").orEmpty()
            val appliedInstaller = sourcePrefs.getString("$packageName#installer", "").orEmpty()
            val needsSigner = packageName in providerPackages
            val revision = InstalledRevisionCache.Revision(
                pkg.firstInstallTime, pkg.lastUpdateTime, versionCode, pkg.versionName,
                "$rememberedSource|$appliedInstaller", needsSigner, localeTag
            )
            val info = metadata.read(packageName, revision) {
                val label = pkg.applicationInfo?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() }
                    ?: packageName
                InstalledAppInfo(
                    packageName = packageName,
                    label = label,
                    versionName = pkg.versionName,
                    versionCode = versionCode,
                    catalogSource = installedSource(pm, packageName, rememberedSource, appliedInstaller)
                )
            }
            // Provider identity remains live. A temporary failure to read the signer
            // must not be cached as a permanent mismatch for that package revision.
            results[packageName] = if (needsSigner) info.copy(currentSignerSha256 = currentSigners(pm, packageName)) else info
        }
        return results
    }

    fun normalizeName(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^\\p{L}\\p{Nd}]"), "")

    @Suppress("DEPRECATION")
    internal fun currentSigners(pm: PackageManager, packageName: String): Set<String> = runCatching {
        val signers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo?.apkContentsSigners
        } else {
            pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES).signatures
        }
        val sha256 = MessageDigest.getInstance("SHA-256")
        val hex = "0123456789abcdef"
        signers.orEmpty().mapTo(mutableSetOf()) { signature ->
            buildString(64) {
                for (byte in sha256.digest(signature.toByteArray())) {
                    val value = byte.toInt() and 0xff
                    append(hex[value ushr 4])
                    append(hex[value and 0x0f])
                }
            }
        }
    }.getOrDefault(emptySet())

    private fun installedSource(pm: PackageManager, packageName: String, rememberedSource: String, appliedInstaller: String): String {
        val installer = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) pm.getInstallSourceInfo(packageName).installingPackageName
            else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()
        // The installer name was set by CoreFetch itself (manual override): it is not evidence of a
        // real Play Store / F-Droid install, so keep the catalog source this app was installed from.
        if (installer != null && installer == appliedInstaller && rememberedSource.isNotBlank()) return rememberedSource
        return when (installer) {
            "com.android.vending" -> "google_play"
            "org.fdroid.fdroid", "org.fdroid.basic" -> "fdroid"
            else -> rememberedSource
        }
    }
}
