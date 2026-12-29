package xyz.siwane.shizucorefetch.apkmanager

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xyz.siwane.shizucorefetch.R
import xyz.siwane.shizucorefetch.data.InstallUiState
import xyz.siwane.shizucorefetch.notifications.NotificationHelper

/**
 * محرك تحميل وتثبيت موحّد ومستقل تمامًا عن أي شاشة أو Composable.
 *
 * ليش كان التحميل كيتوقف قبل عند مغادرة الشاشة أو الخروج من التطبيق؟ لأن كل
 * شاشة (StoreScreen وAppDetailsScreen) كانت كتدير `coroutineScope.launch` بـ
 * `rememberCoroutineScope()` الخاص بيها، وهاد الـ scope كيتلغى (cancel)
 * تلقائيًا من طرف Compose لما الـ Composable يخرج من composition (تنقل
 * لشاشة أخرى، أو إغلاق التطبيق). العملية كانت مربوطة بعمر الشاشة، ماشي
 * بعمر عملية التحميل الحقيقية.
 *
 * الحل هنا: العمليات كلها كتخدم على coroutine scope واحد، معرّف مرة وحدة هنا
 * (SupervisorJob) وكيعيش طول ما تعيش العملية (process) نفسها — بلا ارتباط
 * بأي Activity/Composable. الحالة (operations) هي مصدر الحقيقة الوحيد لأي
 * عملية جارية، وكل الشاشات كتقرا منها مباشرة (عبر MainViewModel.installStates)
 * عوض ما يكون عند كل واحدة نسخة خاصة بها.
 *
 * [DownloadForegroundService] كيربط مع هاد المدير باش يخلي العملية (process)
 * حية بأولوية عالية أثناء التحميل، حتى إذا التطبيق مبعّد للخلفية بالكامل.
 */
object DownloadInstallManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _operations = MutableStateFlow<Map<String, InstallUiState>>(emptyMap())
    /** appId -> الحالة الحية (Downloading/Installing) فقط. تطبيق ماعندوش عملية جارية غايب من هاد الخريطة نهائيًا. */
    val operations: StateFlow<Map<String, InstallUiState>> = _operations.asStateFlow()

    sealed class InstallEvent {
        /** operation: "install" أو "uninstall" — باش المستمع (ViewModel) يعرف أي رسالة توست يعرض عند النجاح. */
        data class Finished(val appId: String, val success: Boolean, val errorMessage: String?, val operation: String = "install") : InstallEvent()
    }

    private val _events = MutableSharedFlow<InstallEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<InstallEvent> = _events

    @Synchronized
    private fun reserve(appId: String): Boolean {
        if (isBusy(appId)) return false
        setState(appId, InstallUiState.Installing)
        return true
    }

    private fun setState(appId: String, state: InstallUiState?) {
        _operations.update { old -> old.toMutableMap().apply { if (state == null) remove(appId) else put(appId, state) } }
    }

    fun isBusy(appId: String): Boolean = _operations.value.containsKey(appId)

    /** رسالة قصيرة مفهومة للمستخدم؛ التفاصيل التقنية تبقى في Logcat وفي [saveDiagnostics]. */
    private fun friendlyInstallError(context: Context, reason: String?, bypassVerifier: Boolean): String {
        if (reason.isNullOrBlank()) return context.getString(R.string.install_requires_shizuku)
        return when {
            reason.contains("VERIFICATION_FAILURE") -> context.getString(
                if (bypassVerifier) R.string.install_blocked_play_protect_bypassed
                else R.string.install_blocked_play_protect
            )
            else -> {
                val code = Regex("INSTALL_[A-Z_]+").find(reason)?.value
                    ?: reason.lineSequence().firstOrNull().orEmpty().take(60)
                context.getString(R.string.install_failed_with_code, code)
            }
        }
    }

    /** يحفظ آخر تفاصيل تقنية للفشل (للتشخيص فقط، لا تُعرض في الواجهة). */
    private fun saveDiagnostics(context: Context, appId: String, reason: String) {
        runCatching {
            context.getSharedPreferences("corefetch_diagnostics", Context.MODE_PRIVATE)
                .edit()
                .putString("last_install_error", "$appId\n${reason.take(4000)}")
                .apply()
        }
    }

    /**
     * يبدأ عملية تحميل + تثبيت كاملة لتطبيق. آمنة الاستدعاء من أي مكان (شاشة
     * المتجر، شاشة التفاصيل، المكتبة) — إذا كانت هناك عملية جارية بالفعل لنفس
     * appId، الاستدعاء الثاني كيتجاهل بلا ما يكرر التحميل.
     */
    fun startInstall(
        context: Context,
        appId: String,
        appName: String,
        repoName: String,
        apkUrl: String,
        versionTag: String,
        isShizukuGranted: Boolean,
        isSilentInstallEnabled: Boolean,
        expectedPackageName: String,
        downloadOnly: Boolean = false,
        catalogSource: String = "",
        catalogSigners: List<String> = emptyList(),
        archiveSize: Long = 0,
        archiveSha256: String = "",
        allowSystemInstaller: Boolean = true,
        attributeToCoreFetch: Boolean = false,
        installerOverride: String = "",
        bypassVerifier: Boolean = false,
        automaticVersionCode: Long = 0L,
        downloadNetwork: android.net.Network? = null,
        shouldContinue: () -> Boolean = { true }
    ) {
        if (appId.isBlank() || isBusy(appId)) return
        if (!downloadOnly && !allowSystemInstaller && (!isShizukuGranted || !isSilentInstallEnabled)) {
            _events.tryEmit(InstallEvent.Finished(appId, false, context.getString(R.string.install_requires_shizuku)))
            return
        }
        if (apkUrl.isBlank()) {
            _events.tryEmit(InstallEvent.Finished(appId, false, null))
            return
        }

        if (!reserve(appId)) return
        val appContext = context.applicationContext
        val notificationId = appId.hashCode()

        DownloadForegroundService.notifyOperationStarted(appContext)

        scope.launch {
            var privateFile: java.io.File? = null
            var stage = "download"
            try {
                setState(appId, InstallUiState.Downloading(0f))
                val suffix = if (downloadOnly) "-" + java.security.MessageDigest.getInstance("SHA-256")
                    .digest(apkUrl.toByteArray()).take(6).joinToString("") { "%02x".format(it) } else ""
                val assetName = if (downloadOnly) java.net.URI(apkUrl).path.orEmpty()
                    .substringAfterLast('/').dropLast(4).take(100) else ""
                val baseName = assetName.ifBlank { "$repoName-${versionTag.ifBlank { "latest" }}" }
                val fileName = "$baseName$suffix.apk"
                if (downloadOnly) {
                    val file = ApkFileManager.downloadApk(appContext, apkUrl, maxBytes = archiveSize.takeIf { it > 0 } ?: Long.MAX_VALUE, validate = { incoming ->
                        stage = "validate"
                        if (archiveSize > 0) require(incoming.length() == archiveSize) { "APK size does not match release" }
                        if (archiveSha256.isNotBlank()) {
                            val digest = java.security.MessageDigest.getInstance("SHA-256")
                            incoming.inputStream().use { stream ->
                                val buffer = ByteArray(32 * 1024)
                                while (true) {
                                    val count = stream.read(buffer)
                                    if (count < 0) break
                                    digest.update(buffer, 0, count)
                                }
                            }
                            require(digest.digest().joinToString("") { "%02x".format(it) } == archiveSha256) {
                                "APK checksum does not match release"
                            }
                        }
                        val parsed = appContext.packageManager.getPackageArchiveInfo(incoming.absolutePath, 0)?.packageName
                        require(!parsed.isNullOrBlank()) { "Invalid APK" }
                        require(expectedPackageName.isBlank() || parsed == expectedPackageName) { "APK package does not match catalog" }
                        if (catalogSigners.isNotEmpty()) ApkFileManager.verifyCatalogSigners(appContext, incoming, catalogSigners)
                    }) { progress ->
                        setState(appId, InstallUiState.Downloading(progress))
                        NotificationHelper.showDownloadProgress(appContext, notificationId, appName, (progress * 100).toInt())
                    }
                    privateFile = file
                    stage = "save"
                    withContext(Dispatchers.IO) { PublicApkDownloads.save(appContext, file, fileName) }
                    NotificationHelper.showStatusNotification(
                        appContext, notificationId, appName, appContext.getString(R.string.catalog_saved_to_library), true
                    )
                    _events.tryEmit(InstallEvent.Finished(appId, true, null, operation = "download"))
                    return@launch
                }
                val file = ApkFileManager.downloadApk(
                    appContext, apkUrl,
                    maxBytes = if (automaticVersionCode > 0L) archiveSize else Long.MAX_VALUE,
                    downloadNetwork = downloadNetwork,
                    shouldContinue = shouldContinue
                ) { progress ->
                    setState(appId, InstallUiState.Downloading(progress))
                    NotificationHelper.showDownloadProgress(appContext, notificationId, appName, (progress * 100).toInt())
                }

                privateFile = file
                stage = "validate"
                if (automaticVersionCode > 0L) {
                    require(file.length() == archiveSize) { "APK size does not match release" }
                    require(expectedPackageName.isNotBlank() && catalogSigners.isNotEmpty()) { "Missing APK identity" }
                }
                setState(appId, InstallUiState.Installing)
                NotificationHelper.showDownloadProgress(appContext, notificationId, appName, 100)

                val parsedPkg = withContext(Dispatchers.IO) {
                    appContext.packageManager.getPackageArchiveInfo(file.absolutePath, 0)?.packageName
                }
                require(!parsedPkg.isNullOrBlank()) { "Invalid APK" }
                val expected = expectedPackageName.ifBlank { ApkFileManager.getKnownPackageName(appContext, appId).orEmpty() }
                require(expected.isBlank() || parsedPkg == expected) { "APK package does not match catalog" }
                require(parsedPkg != appContext.packageName || expected == appContext.packageName) { "Unexpected self update" }
                if (ApkFileManager.isPackageInstalled(appContext, parsedPkg) && expected.isBlank()) {
                    error("Cannot update an existing package without verified identity")
                }

                if (catalogSigners.isNotEmpty()) {
                    ApkFileManager.verifyCatalogSigners(appContext, file, catalogSigners)
                }
                ApkFileManager.verifyUpdateSignature(appContext, file, parsedPkg)
                if (automaticVersionCode > 0L) {
                    // Recheck against Android just before installation, not the earlier list snapshot.
                    require(ApkFileManager.isSafeInstalledTarget(appContext, parsedPkg)) { "Package is no longer eligible" }
                    val pm = appContext.packageManager
                    val installed = pm.getPackageInfo(parsedPkg, 0)
                    val archive = pm.getPackageArchiveInfo(file.absolutePath, 0) ?: error("Invalid APK")
                    fun version(info: android.content.pm.PackageInfo): Long =
                        if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode
                        else @Suppress("DEPRECATION") info.versionCode.toLong()
                    require(version(archive) == automaticVersionCode && version(installed) < automaticVersionCode) {
                        "APK version does not match an available upgrade"
                    }
                }
                if (automaticVersionCode == 0L) {
                    stage = "save"
                    withContext(Dispatchers.IO) { PublicApkDownloads.save(appContext, file, fileName) }
                }
                stage = "install"
                check(shouldContinue()) { "Automatic update paused" }
                var installedSilently = false
                var silentFailureReason: String? = null
                // The installer name we actually asked pm to record (empty if none / system dialog path).
                var appliedInstaller = ""
                // تعطيل مؤقت لتحقق Play Protect على تثبيتات ADB (اختياري)، ثم إعادة القيمة الأصلية دائماً
                val previousVerifier = if (bypassVerifier && isShizukuGranted && isSilentInstallEnabled) ApkFileManager.disableAdbVerification() else null
                try {
                    if (!installedSilently && attributeToCoreFetch && isShizukuGranted && isSilentInstallEnabled) {
                        // جلسة PackageInstaller مباشرة باسم المثبّت المختار كمُبادِر (بلا "عبر Shell")
                        val claim = installerOverride.trim().ifBlank { appContext.packageName }
                        val outcome = ShizukuSessionInstaller.install(appContext, file, parsedPkg, claim, markAsAdb = bypassVerifier)
                        if (outcome.success) {
                            installedSilently = true
                            appliedInstaller = outcome.installer
                        } else {
                            silentFailureReason = outcome.reason
                            android.util.Log.w("DownloadInstallManager", "Shizuku session install failed for $appId: ${outcome.reason}")
                        }
                    }
                    if (!installedSilently && isShizukuGranted && isSilentInstallEnabled) {
                        when (val result = ApkFileManager.installSilentlyViaShizuku(appContext, file, attributeToCoreFetch, installerOverride)) {
                            is ApkFileManager.SilentOpResult.Success -> {
                                installedSilently = true
                                if (attributeToCoreFetch) {
                                    appliedInstaller = installerOverride.trim().ifBlank { appContext.packageName }
                                }
                            }
                            is ApkFileManager.SilentOpResult.Failure ->
                                silentFailureReason = listOfNotNull(silentFailureReason, result.reason).joinToString("\n")
                        }
                    }
                } finally {
                    ApkFileManager.restoreAdbVerification(previousVerifier)
                }

                if (installedSilently) {
                    check(ApkFileManager.isPackageInstalled(appContext, parsedPkg)) { "Installation not confirmed" }
                    ApkFileManager.rememberPackageName(appContext, appId, parsedPkg)
                    NotificationHelper.showStatusNotification(
                        appContext, notificationId, appName,
                        appContext.getString(R.string.toast_installed), true
                    )
                } else {
                    // التفاصيل التقنية الكاملة: Logcat + حفظ للتشخيص (لا تُعرض للمستخدم)
                    if (silentFailureReason != null) {
                        android.util.Log.w("DownloadInstallManager", "Silent install failed for $appId: $silentFailureReason")
                        saveDiagnostics(appContext, appId, silentFailureReason)
                    }
                    if (!allowSystemInstaller) {
                        error(friendlyInstallError(appContext, silentFailureReason, bypassVerifier))
                    }
                    val confirmed = StandardInstaller.install(appContext, file, parsedPkg)
                    if (!confirmed) {
                        _events.tryEmit(InstallEvent.Finished(appId, false, null))
                        NotificationHelper.cancelNotification(appContext, notificationId)
                        return@launch
                    }
                    if (confirmed) {
                        ApkFileManager.rememberPackageName(appContext, appId, parsedPkg)
                        installedSilently = true
                    }
                    NotificationHelper.cancelNotification(appContext, notificationId)
                }
                if (installedSilently && catalogSource.isNotBlank()) {
                    // Remember the installer name we chose, so the scanner can tell it apart from a
                    // real Play Store / F-Droid install and keep the catalog source we installed from.
                    appContext.getSharedPreferences("corefetch_catalog_installs", Context.MODE_PRIVATE)
                        .edit()
                        .putString(parsedPkg, catalogSource)
                        .putString(parsedPkg + "#installer", appliedInstaller)
                        .apply()
                }
                _events.tryEmit(InstallEvent.Finished(appId, installedSilently, null))
            } catch (e: Exception) {
                if (stage == "save") {
                    android.util.Log.e("CoreFetchApk", "APK public save failed for $appId", e)
                } else {
                    android.util.Log.w("CoreFetchApk", "APK $stage failed for $appId: ${e.javaClass.simpleName}")
                }
                val errorMsg = if (stage == "save") appContext.getString(R.string.apk_public_save_failed)
                    else e.message ?: appContext.getString(R.string.store_error_generic)
                NotificationHelper.showStatusNotification(appContext, notificationId, appName, errorMsg, false)
                _events.tryEmit(InstallEvent.Finished(appId, false, errorMsg))
            } finally {
                privateFile?.delete()
                setState(appId, null)
                DownloadForegroundService.notifyOperationFinished(appContext)
            }
        }
    }

    fun startUninstall(context: Context, appId: String, packageName: String, isShizukuGranted: Boolean) {
        if (packageName.isBlank() || !reserve(appId)) return
        val appContext = context.applicationContext
        scope.launch {
            try {
                require(ApkFileManager.isSafeInstalledTarget(appContext, packageName)) { "Unsafe uninstall target" }
                var success = false
                if (isShizukuGranted) {
                    val result = ApkFileManager.uninstallSilentlyViaShizuku(appContext, packageName)
                    if (result is ApkFileManager.SilentOpResult.Success) {
                        success = !ApkFileManager.isPackageInstalled(appContext, packageName)
                    } else if (result is ApkFileManager.SilentOpResult.Failure) {
                        android.util.Log.w("DownloadInstallManager", "Silent uninstall failed for $appId: ${result.reason}")
                    }
                }
                if (!success) {
                    appContext.startActivity(ApkFileManager.buildUninstallIntent(appContext, packageName))
                }
                _events.tryEmit(InstallEvent.Finished(appId, success, null, operation = "uninstall"))
            } catch (e: Exception) {
                _events.tryEmit(InstallEvent.Finished(appId, false, e.message, operation = "uninstall"))
            } finally {
                setState(appId, null)
            }
        }
    }
}
