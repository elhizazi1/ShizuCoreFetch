package xyz.siwane.shizucorefetch.apkmanager

import java.io.File
import java.io.IOException

/**
 * Installation uses a unique private cache file; its caller owns cleanup.
 * Download-only assets are published after validation, within one private directory tree.
 */
internal fun stageApk(
    directory: File,
    libraryName: String?,
    onReady: () -> Unit,
    downloadAndValidate: (File) -> Unit,
): File {
    val stagingDir = if (libraryName != null) File(directory, ".incoming") else directory
    if (!stagingDir.isDirectory && !stagingDir.mkdirs() && !stagingDir.isDirectory) {
        throw IOException("Could not open APK storage")
    }
    val staged = File.createTempFile("apk-", ".apk", stagingDir)
    var keepForInstaller = false
    try {
        downloadAndValidate(staged)
        require(staged.length() > 0) { "Empty APK file" }
        val file = if (libraryName == null) staged else {
            val safeName = libraryName.replace(Regex("[^A-Za-z0-9._-]"), "_").takeLast(200)
            require(safeName.length > 4 && safeName.endsWith(".apk", ignoreCase = true)) { "Invalid APK filename" }
            val target = File(directory, safeName)
            if (!staged.renameTo(target)) throw IOException("Could not save the downloaded APK")
            target
        }
        onReady()
        keepForInstaller = libraryName == null
        return file
    } finally {
        if (!keepForInstaller) staged.delete()
    }
}

/** Never publish a partial or unverified copy; if rollback also fails preserve both errors. */
internal inline fun <T> publishPendingApk(
    create: () -> T,
    write: (T) -> Unit,
    publish: (T) -> Unit,
    rollback: (T) -> Unit,
): T {
    val pending = create()
    try {
        write(pending)
        publish(pending)
        return pending
    } catch (failure: Exception) {
        try {
            rollback(pending)
        } catch (cleanup: Exception) {
            failure.addSuppressed(cleanup)
        }
        throw failure
    }
}
