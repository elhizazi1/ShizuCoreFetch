package xyz.siwane.shizucorefetch.apkmanager

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.PackageInfo
import androidx.core.content.pm.PackageInfoCompat
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import java.io.File

/** بيانات حقيقية لملف APK واحد على القرص */
data class ApkFileInfo(
    val file: File,
    val fileName: String,
    val sizeDisplay: String,
    val packageName: String?,
    val appLabel: String?,
    val versionName: String?,
    val isInstalled: Boolean,
    val publicUri: Uri? = null,
    val modifiedAtMs: Long = file.lastModified(),
    val versionCode: Long? = null,
    val installedVersionName: String? = null,
    val installedVersionCode: Long? = null
) {
    val key: String get() = publicUri?.toString() ?: file.absolutePath
}

object ApkFileManager {

    private fun libraryDirectory(context: Context): File = File(context.filesDir, "apk-library")

    @Suppress("DEPRECATION")
    fun legacyDownloadDir(): File =
        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "ShizuCoreFetch")

    fun listApkFiles(context: Context): List<ApkFileInfo> {
        val files = listOf(libraryDirectory(context), legacyDownloadDir()).flatMap { dir ->
            try {
                dir.listFiles { f -> f.isFile && f.extension.equals("apk", ignoreCase = true) }.orEmpty().toList()
            } catch (_: SecurityException) {
                emptyList()
            }
        }
        val pm = context.packageManager

        val indexed = PublicApkDownloads.list(context)
        val indexedNames = indexed.mapTo(hashSetOf()) { it.fileName }
        return (indexed + files.filterNot { file ->
            file.parentFile == legacyDownloadDir() && file.name in indexedNames
        }.map { file ->
            val packageInfo = try {
                pm.getPackageArchiveInfo(file.absolutePath, 0)
            } catch (_: Exception) {
                null
            }
            val packageName = packageInfo?.packageName
            val appLabel = packageInfo?.applicationInfo?.let {
                try {
                    it.sourceDir = file.absolutePath
                    it.publicSourceDir = file.absolutePath
                    pm.getApplicationLabel(it).toString()
                } catch (_: Exception) {
                    null
                }
            }
            val versionName = packageInfo?.versionName
            val installed = packageName?.let { installedPackageInfo(context, it) }

            ApkFileInfo(file, file.name, formatFileSize(file.length()), packageName, appLabel, versionName,
                installed != null, versionCode = versionCode(packageInfo), installedVersionName = installed?.versionName,
                installedVersionCode = versionCode(installed))
        }).sortedByDescending { it.modifiedAtMs }
    }

    internal fun versionCode(info: PackageInfo?): Long? =
        info?.let(PackageInfoCompat::getLongVersionCode)?.takeIf { it > 0 }

    internal fun installedPackageInfo(context: Context, packageName: String): PackageInfo? =
        runCatching { context.packageManager.getPackageInfo(packageName, 0) }.getOrNull()

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    /**
     * نتيجة تفصيلية للتثبيت/الحذف الصامت عبر Shizuku — ماشي Boolean بسيط، حتى نقدر
     * نشوف بالضبط شنو وقع لما يفشل (بلا هاد التفاصيل، مستحيل نفرقو بين "شيزوكو ماعندوش
     * صلاحية"، "pm مالقيناهش" (مشكلة PATH فوضع Root)، أو رسالة خطأ حقيقية من pm نفسو
     * زي INSTALL_FAILED_TEST_ONLY أو INSTALL_FAILED_VERIFICATION_FAILURE).
     */
    sealed class SilentOpResult {
        data object Success : SilentOpResult()
        data class Failure(val reason: String) : SilentOpResult()
    }

    fun buildInstallIntent(context: Context, file: File): Intent {
        return installIntent(contentUri(context, file))
    }

    private fun contentUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun contentUri(context: Context, apk: ApkFileInfo): Uri = apk.publicUri ?: contentUri(context, apk.file)

    fun buildInstallIntent(context: Context, apk: ApkFileInfo): Intent = installIntent(contentUri(context, apk))

    private fun installIntent(uri: Uri): Intent =
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    private fun runShizukuProcess(command: String): Process? {
        return try {
            val method = rikka.shizuku.Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * يستهلك stream معين (stdout أو stderr) بالكامل فـ thread منفصل ويجمع محتواه.
     *
     * السبب الحقيقي وراء نجاح التثبيت الصامت عند تفعيل شيزوكو عبر Root وفشله عبر
     * شيزوكو اللاسلكي (Wireless adb / Wireless debugging): عملية `pm install` البعيدة
     * (المُنشأة عبر Shizuku.newProcess) تكتب سطور تشخيصية على stdout/stderr أثناء
     * التثبيت الصامت (streaming install)، وخصوصًا عبر جلسة adb (shell) اللي عادة كتكون
     * أكثر إسهابًا فالإخراج من جلسة root المباشرة. الكود القديم كان كيكتب ملف الـ APK
     * كاملاً لـ stdin أولاً (input.copyTo(output)) ثم يستدعي process.waitFor() بلا ما
     * يقرا خط واحد من stdout/stderr. لما يمتلئ buffer الأنبوب (pipe buffer، عادة 64KB
     * على لينكس) لأي واحد من الاثنين، العملية البعيدة كتوقف (block) عند الكتابة، وبيناتنا
     * نحنا واقفين (blocked) كنكتبو باقي الـ APK لـ stdin → deadlock تام بين الطرفين، وهو
     * تفسير تقني حقيقي (pipe buffer deadlock)، ماشي تخمين. الحل الصحيح والمعروف مع
     * java.lang.Process: استهلاك كل الـ streams الثلاثة (stdin/stdout/stderr) بالتوازي،
     * فـ threads منفصلة، بلا انتظار.
     */
    private fun drainStreamAsync(stream: java.io.InputStream, sink: StringBuilder): Thread {
        val thread = Thread {
            try {
                stream.bufferedReader().use { reader ->
                    val buffer = CharArray(4096)
                    while (true) {
                        val read = reader.read(buffer)
                        if (read == -1) break
                        synchronized(sink) { sink.append(buffer, 0, read) }
                    }
                }
            } catch (_: Throwable) {
                // انقطاع الأنبوب (broken pipe) عند إنهاء العملية أمر متوقع، ماشي خطأ حقيقي
            }
        }
        thread.isDaemon = true
        thread.start()
        return thread
    }

    // pm بالمسار الكامل، ماشي بالاسم المجرد: لما شيزوكو كيخدم فوضع Root (خصوصًا عبر
    // su من Magisk/KernelSU)، الـ process الجديد ممكن يتصنع بـ PATH ناقصة (بيئة su
    // مجردة، ماشي بيئة adb shell الكاملة)، فالاسم المجرد "pm" ممكن يعطي "not found"
    // رغم أن الصلاحية موجودة فعليًا. المسار الكامل كيخدم فكل الحالات الثلاث (Root،
    // ADB سلكي، ADB لاسلكي) لأنو ماكيعتمدش على PATH نهائيًا.
    private const val PM_BIN = "/system/bin/pm"

    private val INSTALLER_PACKAGE_REGEX = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
    fun isValidInstallerPackage(value: String): Boolean = value.length <= 255 && INSTALLER_PACKAGE_REGEX.matches(value)

    private const val VERIFIER_ADB_SETTING = "verifier_verify_adb_installs"

    private fun runShellCapture(command: String): String? {
        return try {
            val process = runShizukuProcess(command) ?: return null
            val out = StringBuilder()
            val t = drainStreamAsync(process.inputStream, out)
            process.outputStream.close()
            process.waitFor()
            t.join(3000)
            synchronized(out) { out.toString().trim() }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * يعطّل مؤقتاً "التحقق من تثبيتات ADB" (verifier_verify_adb_installs=0) حتى لا يرفض Play Protect
     * التثبيت عبر Shizuku. يرجع القيمة السابقة ("null" = غير معيّنة) لتُعاد بعد التثبيت، أو null إن فشل.
     */
    suspend fun disableAdbVerification(): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val previous = runShellCapture("/system/bin/settings get global $VERIFIER_ADB_SETTING") ?: return@withContext null
        val safe = if (previous.matches(Regex("\\d+")) ) previous else "null"
        runShellCapture("/system/bin/settings put global $VERIFIER_ADB_SETTING 0") ?: return@withContext null
        safe
    }

    /** يعيد القيمة الأصلية التي رجعتها [disableAdbVerification]. */
    suspend fun restoreAdbVerification(previous: String?) {
        if (previous == null) return
        kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable + kotlinx.coroutines.Dispatchers.IO) {
            if (previous == "null") runShellCapture("/system/bin/settings delete global $VERIFIER_ADB_SETTING")
            else runShellCapture("/system/bin/settings put global $VERIFIER_ADB_SETTING $previous")
        }
    }

    /**
     * يقرأ من logcat (عبر Shizuku) آخر أسطر متعلقة بالتحقق من الحزم، ليظهر السبب الحقيقي للرفض
     * (من رفض الحزمة: Play Protect أم مُتحقِّق الشركة المصنّعة أم النظام). يرجع نصاً فارغاً عند أي فشل.
     */
    fun verificationDiagnostics(): String {
        return try {
            val process = runShizukuProcess(
                "/system/bin/logcat -d -t 600 2>/dev/null | /system/bin/grep -i -E 'verif|install not allowed|packageinstaller|vmdl' | /system/bin/tail -n 8"
            ) ?: return ""
            val out = StringBuilder()
            val t = drainStreamAsync(process.inputStream, out)
            process.outputStream.close()
            process.waitFor()
            t.join(3000)
            synchronized(out) { out.toString().trim().lines().joinToString("\n") { it.take(220) } }
        } catch (_: Throwable) {
            ""
        }
    }

    suspend fun installSilentlyViaShizuku(context: Context, file: File, attributeToCoreFetch: Boolean, installerOverride: String = ""): SilentOpResult = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (!rikka.shizuku.Shizuku.pingBinder()) {
            return@withContext SilentOpResult.Failure("Shizuku binder not connected")
        }
        if (rikka.shizuku.Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            return@withContext SilentOpResult.Failure("Shizuku permission not granted")
        }
        // uid Shizuku الحالي (0 = root، 2000 = shell عبر ADB سلكي أو لاسلكي — نفس
        // الصلاحية بالضبط فالحالتين). كنرفقوه مع أي خطأ باش يبان بالضبط أي وضع فشل.
        val uid = try { rikka.shizuku.Shizuku.getUid() } catch (_: Throwable) { -1 }

        try {
            val attribution = if (attributeToCoreFetch) {
                val installerPackage = installerOverride.trim().ifBlank { context.applicationContext.packageName }
                require(isValidInstallerPackage(installerPackage)) { "Invalid installer package" }
                " -i $installerPackage"
            } else ""
            val process = runShizukuProcess("$PM_BIN install -r$attribution -S ${file.length()}")
                ?: return@withContext SilentOpResult.Failure("تعذّر إنشاء عملية Shizuku (uid=$uid)")

            val stdout = StringBuilder()
            val stderr = StringBuilder()
            // لازم نبدأو استهلاك stdout و stderr *قبل* ما نكتبو stdin، حتى لا يمتلئ
            // الـ buffer ديالهم أثناء عملية الكتابة الطويلة (ملف APK قد يكون كبير)
            val stdoutThread = drainStreamAsync(process.inputStream, stdout)
            val stderrThread = drainStreamAsync(process.errorStream, stderr)

            try {
                file.inputStream().use { input ->
                    process.outputStream.use { output ->
                        input.copyTo(output)
                    }
                }
            } catch (_: java.io.IOException) {
                // إذا سكّر pm جلسة التثبيت (session) بشكل مبكر بسبب فشل حقيقي (مثلاً صلاحية
                // مرفوضة)، ممكن stdin يتسكر قبل ما نكمّلو الكتابة (broken pipe). هادشي ماشي
                // بالضرورة فشل صامت للعملية كاملة، فكنكملو للـ exit code الحقيقي بدل ما
                // نرجعو false مباشرة بلا تحقق.
            }

            val exitCode = process.waitFor()
            stdoutThread.join(5000)
            stderrThread.join(5000)

            // بعض إصدارات pm عبر adb shell كترجع exit code غير صفري فبعض الحالات رغم
            // نجاح التثبيت فعليًا (رسالة "Success" مكتوبة فـ stdout) — كنتحققو من الاثنين
            // معًا بدل الاعتماد على exit code وحدها فقط.
            val combinedOutput = (synchronized(stdout) { stdout.toString() } + synchronized(stderr) { stderr.toString() }).trim()
            if (exitCode == 0 && combinedOutput.lineSequence().any { it.trim() == "Success" }) {
                SilentOpResult.Success
            } else {
                val hint = if (combinedOutput.contains("VERIFICATION_FAILURE")) {
                    "\n⚠ رفض مُتحقِّق الحزم (Play Protect). جرّب تفعيل «تجاوز تحقق Play Protect» في Hub." +
                        verificationDiagnostics().let { if (it.isBlank()) "" else "\nlogcat:\n$it" }
                } else ""
                SilentOpResult.Failure(
                    "pm install فشل (uid=$uid, exit=$exitCode${if (attributeToCoreFetch) ", installer=${installerOverride.trim().ifBlank { context.applicationContext.packageName }}" else ", بلا تسجيل مثبّت"}): ${combinedOutput.ifBlank { "بلا أي إخراج" }}" + hint
                )
            }
        } catch (e: Throwable) {
            SilentOpResult.Failure("${e.javaClass.simpleName}: ${e.message} (uid=$uid)")
        }
    }

    suspend fun uninstallSilentlyViaShizuku(context: Context, packageName: String): SilentOpResult = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (!rikka.shizuku.Shizuku.pingBinder()) {
            return@withContext SilentOpResult.Failure("Shizuku binder not connected")
        }
        if (rikka.shizuku.Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            return@withContext SilentOpResult.Failure("Shizuku permission not granted")
        }
        val uid = try { rikka.shizuku.Shizuku.getUid() } catch (_: Throwable) { -1 }

        try {
            require(isSafeInstalledTarget(context, packageName)) { "Unsafe uninstall target" }
            val process = runShizukuProcess("$PM_BIN uninstall --user current '$packageName'")
                ?: return@withContext SilentOpResult.Failure("تعذّر إنشاء عملية Shizuku (uid=$uid)")

            val stdout = StringBuilder()
            val stderr = StringBuilder()
            val stdoutThread = drainStreamAsync(process.inputStream, stdout)
            val stderrThread = drainStreamAsync(process.errorStream, stderr)

            val exitCode = process.waitFor()
            stdoutThread.join(5000)
            stderrThread.join(5000)

            val combinedOutput = (synchronized(stdout) { stdout.toString() } + synchronized(stderr) { stderr.toString() }).trim()
            if (exitCode == 0 && combinedOutput.lineSequence().any { it.trim() == "Success" }) {
                SilentOpResult.Success
            } else {
                SilentOpResult.Failure("pm uninstall فشل (uid=$uid, exit=$exitCode): ${combinedOutput.ifBlank { "بلا أي إخراج" }}")
            }
        } catch (e: Throwable) {
            SilentOpResult.Failure("${e.javaClass.simpleName}: ${e.message} (uid=$uid)")
        }
    }

    @Suppress("DEPRECATION")
    fun verifyCatalogSigners(context: Context, apk: File, expected: List<String>) {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val pm = context.packageManager
        val signers = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            pm.getPackageArchiveInfo(apk.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)?.signingInfo?.apkContentsSigners
        } else pm.getPackageArchiveInfo(apk.absolutePath, PackageManager.GET_SIGNATURES)?.signatures
        val actual = signers.orEmpty().map { sig ->
            digest.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
        require(actual.isNotEmpty() && actual == expected.map { it.lowercase() }.toSet()) {
            "APK signature does not match the catalog"
        }
    }

    @Suppress("DEPRECATION")
    fun verifyUpdateSignature(context: Context, file: File, packageName: String) {
        val pm = context.packageManager
        val installed = try { pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES) }
            catch (_: PackageManager.NameNotFoundException) { return }
        val archive = pm.getPackageArchiveInfo(file.absolutePath, PackageManager.GET_SIGNATURES)
            ?: error("Invalid APK signature")
        val old = installed.signatures?.map { it.toCharsString() }?.toSet().orEmpty()
        val incoming = archive.signatures?.map { it.toCharsString() }?.toSet().orEmpty()
        require(old.isNotEmpty() && old == incoming) { "APK signing certificate differs from installed app" }
        val flags = installed.applicationInfo?.flags ?: error("Missing application information")
        require(flags and (android.content.pm.ApplicationInfo.FLAG_SYSTEM or android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0) { "System package update blocked" }
    }

    fun isSafeInstalledTarget(context: Context, packageName: String): Boolean {
        if (packageName == context.packageName || !packageName.matches(Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+"))) return false
        return try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            val protectedFlags = android.content.pm.ApplicationInfo.FLAG_SYSTEM or android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
            info.packageName == packageName && (info.flags and protectedFlags) == 0
        } catch (_: Exception) { false }
    }

    fun buildUninstallIntent(context: Context, packageName: String): Intent {
        require(isSafeInstalledTarget(context, packageName)) { "Unsafe uninstall target" }
        return Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildLaunchIntent(context: Context, packageName: String): Intent? {
        return context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun deleteApk(context: Context, apk: ApkFileInfo): Boolean = try {
        val uri = apk.publicUri
        if (uri != null) PublicApkDownloads.delete(context, uri) else apk.file.delete()
    } catch (_: Exception) {
        false
    }

    suspend fun downloadApk(
        context: Context,
        url: String,
        validate: (File) -> Unit = {},
        maxBytes: Long = Long.MAX_VALUE,
        downloadNetwork: android.net.Network? = null,
        shouldContinue: () -> Boolean = { true },
        onProgress: (Float) -> Unit = {}
    ): File = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        stageApk(File(context.cacheDir, "apk-installs"), null, { onProgress(1f) }) { staged ->
            val request = okhttp3.Request.Builder().url(url).get().build()
            check(shouldContinue()) { "Automatic update paused" }
            val baseClient = xyz.siwane.shizucorefetch.network.NetworkModule.plainOkHttpClient
            val client = if (downloadNetwork == null) baseClient else baseClient.newBuilder()
                .socketFactory(downloadNetwork.socketFactory)
                .dns(object : okhttp3.Dns {
                    override fun lookup(hostname: String): List<java.net.InetAddress> =
                        downloadNetwork.getAllByName(hostname).toList()
                })
                .connectionPool(okhttp3.ConnectionPool())
                .followSslRedirects(false)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw Exception("فشل تحميل الملف (HTTP ${response.code}).")
                val body = response.body ?: throw Exception("استجابة تحميل فارغة.")
                val totalBytes = body.contentLength().takeIf { it > 0 } ?: -1L
                require(totalBytes <= maxBytes) { "APK exceeds expected file size" }
                var readBytes = 0L
                var nextGuardAt = 0L
                body.byteStream().use { input ->
                    staged.outputStream().use { output ->
                        val buffer = ByteArray(8 * 1024)
                        while (true) {
                            if (downloadNetwork != null) {
                                val now = android.os.SystemClock.elapsedRealtime()
                                if (now >= nextGuardAt) {
                                    check(shouldContinue()) { "Automatic update paused" }
                                    nextGuardAt = now + 500
                                }
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            require(read <= maxBytes - readBytes) { "APK exceeds expected file size" }
                            output.write(buffer, 0, read)
                            readBytes += read
                            if (totalBytes > 0) onProgress((readBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            check(shouldContinue()) { "Automatic update paused" }
            validate(staged)
        }
    }

    private const val PACKAGE_NAME_MAP_PREFS = "verified_package_names_v2"

    fun rememberPackageName(context: Context, appId: String, packageName: String) {
        if (appId.isBlank() || packageName.isBlank()) return
        context.getSharedPreferences(PACKAGE_NAME_MAP_PREFS, Context.MODE_PRIVATE)
            .edit().putString(appId, packageName).apply()
    }

    fun getKnownPackageName(context: Context, appId: String): String? {
        if (appId.isBlank()) return null
        return context.getSharedPreferences(PACKAGE_NAME_MAP_PREFS, Context.MODE_PRIVATE)
            .getString(appId, null)
    }

    internal fun formatFileSize(bytes: Long): String {
        val kb = bytes / 1024.0
        return if (kb >= 1024) String.format("%.1f MB", kb / 1024.0) else String.format("%.0f KB", kb)
    }
}
