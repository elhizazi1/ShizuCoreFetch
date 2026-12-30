package xyz.siwane.shizucorefetch.apkmanager

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.BaseColumns
import android.provider.MediaStore
import android.system.Os
import android.util.Log
import java.io.File
import java.io.IOException
import org.json.JSONObject

internal object PublicApkDownloads {
    const val FOLDER = "ShizuCoreFetch"
    private const val MIME = "application/vnd.android.package-archive"
    private const val TAG = "CoreFetchApk"
    private const val INDEX = "public_apk_labels_v1"
    private val relativePath get() = "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER/"

    fun save(context: Context, verifiedApk: File, requestedName: String) {
        val safeName = requestedName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trimStart('.').takeLast(180).trimStart('.')
        require(safeName.length > 4 && safeName.endsWith(".apk", ignoreCase = true)) { "Invalid APK filename" }
        if (Build.VERSION.SDK_INT >= 29) {
            val uri = saveThroughDownloads(context, verifiedApk, safeName)
            // Optional display metadata: failure here must not undo a successful public save.
            try {
                val pm = context.packageManager
                val info = pm.getPackageArchiveInfo(verifiedApk.absolutePath, 0)
                if (info != null) {
                    val json = JSONObject().put("package", info.packageName).put("version", info.versionName)
                    ApkFileManager.versionCode(info)?.let { json.put("versionCode", it) }
                    info.applicationInfo?.let {
                        it.sourceDir = verifiedApk.absolutePath
                        it.publicSourceDir = verifiedApk.absolutePath
                        json.put("label", pm.getApplicationLabel(it).toString())
                    }
                    context.getSharedPreferences(INDEX, Context.MODE_PRIVATE).edit().putString(uri.toString(), json.toString()).apply()
                }
            } catch (error: Exception) {
                Log.w(TAG, "Could not index public APK metadata", error)
            }
        } else {
            saveLegacy(verifiedApk, safeName)
        }
    }

    @android.annotation.TargetApi(29)
    private fun saveThroughDownloads(context: Context, apk: File, name: String): Uri {
        val resolver = context.contentResolver
        return publishPendingApk(
            create = {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, MIME)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                resolver.insert(MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values)
                    ?: throw IOException("MediaStore could not create an entry under $relativePath")
            },
            write = { uri ->
                val out = resolver.openOutputStream(uri, "w")
                    ?: throw IOException("MediaStore did not open the pending file")
                val expected = apk.length()
                val copied = out.use { target -> apk.inputStream().use { it.copyTo(target) } }
                if (expected <= 0 || copied != expected) throw IOException("Public APK size mismatch: wrote $copied of $expected bytes")
            },
            publish = { uri ->
                val released = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                if (resolver.update(uri, released, null, null) != 1) {
                    throw IOException("MediaStore could not publish the saved APK")
                }
            },
            rollback = { uri -> resolver.delete(uri, null, null) }
        )
    }

    @Synchronized
    private fun saveLegacy(apk: File, name: String) {
        val dir = ApkFileManager.legacyDownloadDir()
        if (!dir.isDirectory && !dir.mkdirs() && !dir.isDirectory) throw IOException("Could not create $relativePath")
        val temporary = File.createTempFile(".pending-", ".part", dir)
        try {
            val copied = temporary.outputStream().use { out -> apk.inputStream().use { it.copyTo(out) } }
            if (copied <= 0 || copied != apk.length()) throw IOException("Incomplete public APK copy")
            var target = File(dir, name)
            var suffix = 1
            while (target.exists()) target = File(dir, "${name.dropLast(4)} (${suffix++}).apk")
            Os.rename(temporary.absolutePath, target.absolutePath)
        } finally {
            temporary.delete()
        }
    }

    fun list(context: Context): List<ApkFileInfo> = if (Build.VERSION.SDK_INT >= 29) query(context) else emptyList()

    @android.annotation.TargetApi(29)
    private fun query(context: Context): List<ApkFileInfo> {
        val resolver = context.contentResolver
        val root = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val prefs = context.getSharedPreferences(INDEX, Context.MODE_PRIVATE)
        val display = MediaStore.MediaColumns.DISPLAY_NAME
        val size = MediaStore.MediaColumns.SIZE
        val date = MediaStore.MediaColumns.DATE_MODIFIED
        val path = MediaStore.MediaColumns.RELATIVE_PATH
        return try {
            resolver.query(root, arrayOf(BaseColumns._ID, display, size, date),
                "$path = ? AND ${MediaStore.MediaColumns.IS_PENDING} = 0", arrayOf(relativePath), null)?.use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val name = cursor.getString(1) ?: continue
                        if (!name.endsWith(".apk", true) || File(name).name != name) continue
                        val uri = ContentUris.withAppendedId(root, cursor.getLong(0))
                        val labels = prefs.getString(uri.toString(), null)?.let {
                            runCatching { JSONObject(it) }.getOrNull()
                        }
                        fun label(key: String) = labels?.optString(key)?.takeIf { it.isNotBlank() && it != "null" }
                        val file = File(ApkFileManager.legacyDownloadDir(), name)
                        val indexedCode = labels?.optLong("versionCode", 0L)?.takeIf { it > 0 }
                        val archive = if (indexedCode == null || label("package") == null) {
                            // Older saved APKs lack a numeric version index. Read that archive, not
                            // its filename or a catalog version. If inaccessible, leave code unknown.
                            val direct = if (file.canRead()) runCatching {
                                context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
                            }.getOrNull() else null
                            direct ?: runCatching {
                                resolver.openFileDescriptor(uri, "r")?.use { fd ->
                                    context.packageManager.getPackageArchiveInfo("/proc/self/fd/${fd.fd}", 0)
                                }
                            }.getOrNull()
                        } else null
                        val pkg = archive?.packageName ?: label("package")
                        val installed = pkg?.let { ApkFileManager.installedPackageInfo(context, it) }
                        val archiveCode = ApkFileManager.versionCode(archive) ?: indexedCode
                        add(ApkFileInfo(file, name, ApkFileManager.formatFileSize(cursor.getLong(2)),
                            pkg, label("label"), archive?.versionName ?: label("version"),
                            installed != null, uri, cursor.getLong(3) * 1000L,
                            versionCode = archiveCode, installedVersionName = installed?.versionName,
                            installedVersionCode = ApkFileManager.versionCode(installed)))
                    }
                }
            }.orEmpty()
        } catch (error: Exception) {
            Log.w(TAG, "Could not read public APK library", error)
            emptyList()
        }
    }

    fun delete(context: Context, uri: Uri): Boolean {
        if (context.contentResolver.delete(uri, null, null) != 1) return false
        context.getSharedPreferences(INDEX, Context.MODE_PRIVATE).edit().remove(uri.toString()).apply()
        return true
    }
}
