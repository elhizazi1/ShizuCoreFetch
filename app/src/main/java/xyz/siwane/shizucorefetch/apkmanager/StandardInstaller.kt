package xyz.siwane.shizucorefetch.apkmanager

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object StandardInstaller {
    internal val pending = ConcurrentHashMap<Int, CompletableDeferred<Boolean>>()
    /** آخر رسالة فشل أبلغ عنها النظام لكل جلسة (للتشخيص). */
    internal val failureMessages = ConcurrentHashMap<Int, String>()

    suspend fun install(context: Context, file: File, packageName: String): Boolean = withContext(Dispatchers.IO) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(packageName)
            setSize(file.length())
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
        }
        val id = installer.createSession(params)
        val result = CompletableDeferred<Boolean>()
        pending[id] = result
        try {
            installer.openSession(id).use { session ->
                session.openWrite("base.apk", 0, file.length()).use { output ->
                    file.inputStream().use { it.copyTo(output) }
                    session.fsync(output)
                }
                val callback = Intent(context, InstallResultReceiver::class.java).putExtra("corefetch_session", id)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                session.commit(PendingIntent.getBroadcast(context, id, callback, flags).intentSender)
            }
            withTimeout(15 * 60 * 1000L) { result.await() } && ApkFileManager.isPackageInstalled(context, packageName)
        } finally {
            pending.remove(id)
            runCatching { installer.abandonSession(id) }
        }
    }

    internal fun complete(id: Int, success: Boolean) { pending[id]?.complete(success) }
}

class InstallResultReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("corefetch_session", -1)
        if (id < 0) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmation = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (confirmation == null) StandardInstaller.complete(id, false)
                else try { context.startActivity(confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                catch (_: Exception) { StandardInstaller.complete(id, false) }
            }
            PackageInstaller.STATUS_SUCCESS -> StandardInstaller.complete(id, true)
            else -> {
                val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
                val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                StandardInstaller.failureMessages[id] = "status=$status $message".trim()
                StandardInstaller.complete(id, false)
            }
        }
    }
}
