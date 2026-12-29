package xyz.siwane.shizucorefetch.apkmanager

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.IBinder
import android.os.IInterface
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File

/**
 * تثبيت عبر جلسة PackageInstaller بصلاحية Shizuku (يُفترض root) مع تمرير اسم المثبّت المطلوب
 * (مثلاً com.android.vending) كمُبادِر ومثبّت معاً، فلا يظهر "(عبر Shell)" في تفاصيل التطبيق.
 * بخلاف `pm install` الذي يضع com.android.shell دائماً كمُبادِر.
 *
 * يعتمد على واجهات النظام المخفية عبر reflection. إن رفض النظام الاسم (غير root مثلاً) يُرجَع
 * فشل واضح ويعود المستدعي إلى `pm install`.
 */
object ShizukuSessionInstaller {
    private const val TAG = "ShizukuSessionInstaller"

    data class Outcome(val success: Boolean, val reason: String?, val installer: String)

    suspend fun install(context: Context, file: File, packageName: String, installer: String, markAsAdb: Boolean = false): Outcome =
        withContext(Dispatchers.IO) {
            try {
                val uid = rikka.shizuku.Shizuku.getUid()
                val (ok, reason) = attempt(context, file, packageName, installer, markAsAdb)
                if (ok) Outcome(true, null, installer)
                else Outcome(
                    false,
                    "session(uid=$uid, installer=$installer): $reason" +
                        if (reason.contains("VERIFICATION_FAILURE")) ApkFileManager.verificationDiagnostics().let { if (it.isBlank()) "" else "\nlogcat:\n$it" } else "",
                    ""
                )
            } catch (e: Throwable) {
                val root = (e as? java.lang.reflect.InvocationTargetException)?.targetException ?: e
                Log.w(TAG, "session install failed", root)
                Outcome(false, "session: ${root.javaClass.simpleName}: ${root.message}", "")
            }
        }

    private suspend fun attempt(context: Context, file: File, packageName: String, installerName: String, markAsAdb: Boolean): Pair<Boolean, String> {
        bypassHiddenApis()
        val iInstaller = wrappedInstaller()
        val installer = newPackageInstaller(iInstaller, installerName)

        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(packageName)
            setSize(file.length())
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            if (Build.VERSION.SDK_INT >= 34) setInstallerPackageName(installerName)
        }
        // تثبيت ADB (INSTALL_FROM_ADB = 0x20) كي يسري إعداد verifier_verify_adb_installs على هذه الجلسة
        if (markAsAdb) {
            runCatching {
                val field = PackageInstaller.SessionParams::class.java.getDeclaredField("installFlags")
                field.isAccessible = true
                field.setInt(params, field.getInt(params) or 0x20)
            }
        }

        val id = installer.createSession(params)
        val result = CompletableDeferred<Boolean>()
        StandardInstaller.pending[id] = result
        StandardInstaller.failureMessages.remove(id)
        try {
            openWrappedSession(iInstaller, id).use { session ->
                session.openWrite("base.apk", 0, file.length()).use { output ->
                    file.inputStream().use { it.copyTo(output) }
                    session.fsync(output)
                }
                val callback = Intent(context, InstallResultReceiver::class.java).putExtra("corefetch_session", id)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                session.commit(PendingIntent.getBroadcast(context, id, callback, flags).intentSender)
            }
            val ok = withTimeout(15 * 60 * 1000L) { result.await() }
            return if (ok && ApkFileManager.isPackageInstalled(context, packageName)) {
                true to ""
            } else {
                false to (StandardInstaller.failureMessages[id] ?: "session finished without success")
            }
        } finally {
            StandardInstaller.pending.remove(id)
            StandardInstaller.failureMessages.remove(id)
            runCatching { installer.abandonSession(id) }
        }
    }

    // ---- hidden API plumbing (reflection) ----

    private fun bypassHiddenApis() {
        if (Build.VERSION.SDK_INT < 28) return
        try {
            org.lsposed.hiddenapibypass.HiddenApiBypass.addHiddenApiExemptions("L")
        } catch (t: Throwable) {
            Log.w(TAG, "Hidden API bypass failed: ${t.message}")
        }
    }

    /** يلفّ Binder بغلاف Shizuku حتى تُنفَّذ الاستدعاءات بهوية خدمة Shizuku. */
    private fun wrap(binder: IBinder): IBinder =
        Class.forName("rikka.shizuku.ShizukuBinderWrapper")
            .getConstructor(IBinder::class.java).newInstance(binder) as IBinder

    private fun wrappedInstaller(): Any {
        val pmBinder = Class.forName("rikka.shizuku.SystemServiceHelper")
            .getMethod("getSystemService", String::class.java).invoke(null, "package") as IBinder
        val iPm = Class.forName("android.content.pm.IPackageManager\$Stub")
            .getMethod("asInterface", IBinder::class.java)
            .invoke(null, wrap(pmBinder))
        val rawInstaller = Class.forName("android.content.pm.IPackageManager")
            .getMethod("getPackageInstaller")
            .invoke(iPm) as IInterface
        return Class.forName("android.content.pm.IPackageInstaller\$Stub")
            .getMethod("asInterface", IBinder::class.java)
            .invoke(null, wrap(rawInstaller.asBinder()))!!
    }

    private fun newPackageInstaller(iInstaller: Any, callingPackage: String): PackageInstaller {
        val iClass = Class.forName("android.content.pm.IPackageInstaller")
        val userId = android.os.Process.myUserHandle().hashCode()
        val ctor = PackageInstaller::class.java.declaredConstructors
            .first { it.parameterTypes.firstOrNull() == iClass }
        ctor.isAccessible = true
        val args: Array<Any?> = when (ctor.parameterTypes.size) {
            4 -> arrayOf(iInstaller, callingPackage, null, userId)
            3 -> arrayOf(iInstaller, callingPackage, userId)
            else -> error("Unsupported PackageInstaller constructor (${ctor.parameterTypes.size} params)")
        }
        return ctor.newInstance(*args) as PackageInstaller
    }

    private fun openWrappedSession(iInstaller: Any, id: Int): PackageInstaller.Session {
        val rawSession = Class.forName("android.content.pm.IPackageInstaller")
            .getMethod("openSession", Int::class.javaPrimitiveType)
            .invoke(iInstaller, id) as IInterface
        val sessionClass = Class.forName("android.content.pm.IPackageInstallerSession")
        val iSession = Class.forName("android.content.pm.IPackageInstallerSession\$Stub")
            .getMethod("asInterface", IBinder::class.java)
            .invoke(null, wrap(rawSession.asBinder()))
        val ctor = PackageInstaller.Session::class.java.getDeclaredConstructor(sessionClass)
        ctor.isAccessible = true
        return ctor.newInstance(iSession)
    }
}
