package xyz.siwane.shizucorefetch.viewmodel

import xyz.siwane.shizucorefetch.BuildConfig

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import xyz.siwane.shizucorefetch.data.CoreFetchCommentModeration
import xyz.siwane.shizucorefetch.data.CatalogApkPolicy
import xyz.siwane.shizucorefetch.data.ProviderInstallPolicy
import xyz.siwane.shizucorefetch.data.CatalogEditionPolicy
import xyz.siwane.shizucorefetch.data.DetailsReleaseHistory
import xyz.siwane.shizucorefetch.data.CatalogReleaseChoice
import xyz.siwane.shizucorefetch.data.CoreFetchGuestReviews
import xyz.siwane.shizucorefetch.data.CoreFetchReviewIdentity
import xyz.siwane.shizucorefetch.data.CoreFetchCatalog
import android.os.Build
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONObject
import xyz.siwane.shizucorefetch.apkmanager.ApkFileManager
import xyz.siwane.shizucorefetch.apkmanager.DownloadInstallManager
import xyz.siwane.shizucorefetch.auth.GitHubAuth
import xyz.siwane.shizucorefetch.data.AutoUpdateMode
import xyz.siwane.shizucorefetch.data.AutomaticUpdateNetwork
import xyz.siwane.shizucorefetch.data.AutomaticUpdatePolicy
import xyz.siwane.shizucorefetch.data.InstallStateResolver
import xyz.siwane.shizucorefetch.data.InstallUiState
import xyz.siwane.shizucorefetch.data.InstalledAppInfo
import xyz.siwane.shizucorefetch.data.InstalledAppsScanner
import xyz.siwane.shizucorefetch.data.LiveReleaseCheck
import xyz.siwane.shizucorefetch.data.LibraryUpdatePolicy
import xyz.siwane.shizucorefetch.data.IgnoredUpdateRule
import xyz.siwane.shizucorefetch.data.UpdateIgnorePolicy
import xyz.siwane.shizucorefetch.data.NetworkStatusMonitor
import xyz.siwane.shizucorefetch.data.AppRatingSummary
import xyz.siwane.shizucorefetch.data.BanInfo
import xyz.siwane.shizucorefetch.data.ModerationRepository
import xyz.siwane.shizucorefetch.data.RatingsRepository
import xyz.siwane.shizucorefetch.data.StoreAppDto
import xyz.siwane.shizucorefetch.data.StoreCacheManager
import xyz.siwane.shizucorefetch.data.StoreConfig
import xyz.siwane.shizucorefetch.data.TokenStore
import xyz.siwane.shizucorefetch.network.CreateCommentRequest
import xyz.siwane.shizucorefetch.network.CreateIssueRequest
import xyz.siwane.shizucorefetch.network.CreateReactionRequest
import xyz.siwane.shizucorefetch.network.GitHubComment
import xyz.siwane.shizucorefetch.network.GitHubReaction
import xyz.siwane.shizucorefetch.network.GitHubRepo
import xyz.siwane.shizucorefetch.network.NetworkModule
import xyz.siwane.shizucorefetch.network.bearer
import xyz.siwane.shizucorefetch.ui.screens.DummyApp
import xyz.siwane.shizucorefetch.ui.screens.toDummyApp
import xyz.siwane.shizucorefetch.R
import xyz.siwane.shizucorefetch.data.RatingInstallPolicy

sealed class AuthUiState {
    data object Idle : AuthUiState()
    data object Loading : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("ShizuSettings", Context.MODE_PRIVATE)
    private val _ignoredUpdates = MutableStateFlow(
        UpdateIgnorePolicy.decode(prefs.getStringSet("ignored_updates", emptySet()).orEmpty())
    )
    val ignoredUpdates: StateFlow<Map<String, IgnoredUpdateRule>> = _ignoredUpdates.asStateFlow()

    fun updateIgnoreRule(app: DummyApp, allVersions: Boolean): IgnoredUpdateRule? {
        val choice = selectEdition(app)?.choice
        return UpdateIgnorePolicy.rule(
            choice?.packageName?.takeIf(String::isNotBlank) ?: app.packageName,
            choice?.versionCode ?: 0L, choice?.versionName.orEmpty(),
            choice?.versionTag.orEmpty(), allVersions
        )
    }

    fun ignoreUpdate(rule: IgnoredUpdateRule) {
        val next = _ignoredUpdates.value + (rule.packageName to rule)
        prefs.edit().putStringSet("ignored_updates", UpdateIgnorePolicy.encode(next)).apply()
        _ignoredUpdates.value = next
    }

    fun resumeUpdates(packageName: String) {
        val next = _ignoredUpdates.value - packageName
        prefs.edit().putStringSet("ignored_updates", UpdateIgnorePolicy.encode(next)).apply()
        _ignoredUpdates.value = next
    }

    private fun isUpdateIgnored(app: DummyApp, choice: CatalogReleaseChoice?,
                                rules: Map<String, IgnoredUpdateRule> = _ignoredUpdates.value): Boolean =
        UpdateIgnorePolicy.matches(rules,
            choice?.packageName?.takeIf(String::isNotBlank) ?: app.packageName,
            choice?.versionCode ?: 0L, choice?.versionName.orEmpty(), choice?.versionTag.orEmpty())

    private val tokenStore = TokenStore(application)
    private val api = NetworkModule.githubApi

    // متغيرات الاختصارات (Shortcuts) الجديدة
    private val _shortcutAction = MutableStateFlow<String?>(null)
    val shortcutAction: StateFlow<String?> = _shortcutAction.asStateFlow()

    fun setShortcutAction(action: String?) {
        _shortcutAction.value = action
    }

    fun consumeShortcutAction() {
        _shortcutAction.value = null
    }

    private val _themeMode = MutableStateFlow(prefs.getString("theme_mode", "System") ?: "System")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _themeColorIndex = MutableStateFlow(prefs.getInt("theme_color", 2))
    val themeColorIndex: StateFlow<Int> = _themeColorIndex.asStateFlow()

    private val _isDynamicColor = MutableStateFlow(prefs.getBoolean("dynamic_color", false))
    val isDynamicColor: StateFlow<Boolean> = _isDynamicColor.asStateFlow()

    private val _useCustomColor = MutableStateFlow(prefs.getBoolean("use_custom_color", false))
    val useCustomColor: StateFlow<Boolean> = _useCustomColor.asStateFlow()

    private val _customHexColor = MutableStateFlow(prefs.getString("custom_hex_color", "#4A90E2") ?: "#4A90E2")
    val customHexColor: StateFlow<String> = _customHexColor.asStateFlow()

    private val _uiScale = MutableStateFlow(prefs.getFloat("ui_scale", 0.90f))
    val uiScale: StateFlow<Float> = _uiScale.asStateFlow()

    // إلا ماكانش عندنا تفضيل محفوظ (أول تشغيل للتطبيق)، كنجربو لغة النظام؛ إلا
    // ماكانتش مدعومة فالتطبيق، الإنجليزية هي اللغة الافتراضية (أول لغة فاللائحة).
    // كنسجلوها مباشرة فـ prefs باش تبقى ثابتة فالتشغيلات الجاية حتى لو تبدلات
    // لغة النظام من بعد، وباش شاشة الإعدادات تعرض الاختيار الصحيح فورًا.
    private fun resolveInitialLanguage(): String {
        val saved = prefs.getString("language", null)
        if (saved != null) return saved
        val systemLang = java.util.Locale.getDefault().language
        val resolved = if (xyz.siwane.shizucorefetch.ui.screens.supportedLanguages.any { it.first == systemLang }) systemLang else "en"
        prefs.edit().putString("language", resolved).apply()
        return resolved
    }

    private val _languageCode = MutableStateFlow(resolveInitialLanguage())
    val languageCode: StateFlow<String> = _languageCode.asStateFlow()

    private val _isGithubLoggedIn = MutableStateFlow(BuildConfig.COMMUNITY_ENABLED && tokenStore.hasToken())
    val isGithubLoggedIn: StateFlow<Boolean> = _isGithubLoggedIn.asStateFlow()

    private val _isTokenActive = MutableStateFlow(BuildConfig.COMMUNITY_ENABLED && tokenStore.hasToken())
    val isTokenActive: StateFlow<Boolean> = _isTokenActive.asStateFlow()

    private val _githubUsername = MutableStateFlow(prefs.getString("github_username", "") ?: "")
    val githubUsername: StateFlow<String> = _githubUsername.asStateFlow()

    private val _githubAvatarUrl = MutableStateFlow(prefs.getString("github_avatar_url", "") ?: "")
    val githubAvatarUrl: StateFlow<String> = _githubAvatarUrl.asStateFlow()

    private val _githubName = MutableStateFlow(prefs.getString("github_name", "") ?: "")
    val githubName: StateFlow<String> = _githubName.asStateFlow()

    private val _githubEmail = MutableStateFlow(prefs.getString("github_email", "") ?: "")
    val githubEmail: StateFlow<String> = _githubEmail.asStateFlow()

    private val _githubBio = MutableStateFlow(prefs.getString("github_bio", "") ?: "")
    val githubBio: StateFlow<String> = _githubBio.asStateFlow()

    private val _githubProfileUrl = MutableStateFlow(prefs.getString("github_profile_url", "") ?: "")
    val githubProfileUrl: StateFlow<String> = _githubProfileUrl.asStateFlow()

    private val _userRepos = MutableStateFlow<List<GitHubRepo>>(emptyList())
    val userRepos: StateFlow<List<GitHubRepo>> = _userRepos.asStateFlow()

    private val _githubFollowers = MutableStateFlow(prefs.getInt("github_followers", 0))
    val githubFollowers: StateFlow<Int> = _githubFollowers.asStateFlow()

    private val _githubFollowing = MutableStateFlow(prefs.getInt("github_following", 0))
    val githubFollowing: StateFlow<Int> = _githubFollowing.asStateFlow()

    private val _authUiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private var pendingState: String? = null

    data class RateLimitInfo(val limit: Int, val remaining: Int, val used: Int, val resetEpochSeconds: Long)

    private val _rateLimitInfo = MutableStateFlow<RateLimitInfo?>(null)
    val rateLimitInfo: StateFlow<RateLimitInfo?> = _rateLimitInfo.asStateFlow()

    private val _isLoadingRateLimit = MutableStateFlow(false)
    val isLoadingRateLimit: StateFlow<Boolean> = _isLoadingRateLimit.asStateFlow()

    fun refreshRateLimit() {
        _isLoadingRateLimit.value = true
        viewModelScope.launch {
            try {
                val token = tokenStore.getToken()
                val headers = if (!token.isNullOrBlank()) mapOf("Authorization" to bearer(token)) else emptyMap()
                val resp = withContext(Dispatchers.IO) { api.getRateLimit(headers) }
                if (resp.isSuccessful && resp.body() != null) {
                    val core = resp.body()!!.resources.core
                    _rateLimitInfo.value = RateLimitInfo(
                        limit = core.limit,
                        remaining = core.remaining,
                        used = core.used,
                        resetEpochSeconds = core.reset
                    )
                }
            } catch (_: Exception) {
            } finally {
                _isLoadingRateLimit.value = false
            }
        }
    }

    val workerEndpoint: StateFlow<String> = MutableStateFlow(CoreFetchCatalog.ENDPOINT).asStateFlow()

    sealed class WorkerStatus {
        data object Unknown : WorkerStatus()
        data object Checking : WorkerStatus()
        data class Online(val latencyMs: Long, val httpCode: Int) : WorkerStatus()
        data class Offline(val reason: String) : WorkerStatus()
    }

    private val _workerStatus = MutableStateFlow<WorkerStatus>(WorkerStatus.Unknown)
    val workerStatus: StateFlow<WorkerStatus> = _workerStatus.asStateFlow()

    fun testWorkerConnection() {
        if (_workerStatus.value is WorkerStatus.Checking) return
        _workerStatus.value = WorkerStatus.Checking
        viewModelScope.launch {
            val startTime = android.os.SystemClock.elapsedRealtime()
            try {
                val request = okhttp3.Request.Builder().url(CoreFetchCatalog.ENDPOINT).head().build()
                val code = withContext(Dispatchers.IO) {
                    xyz.siwane.shizucorefetch.network.NetworkModule.plainOkHttpClient.newCall(request).execute().use { response ->
                        response.code
                    }
                }
                _workerStatus.value = if (code in 200..299) {
                    WorkerStatus.Online(android.os.SystemClock.elapsedRealtime() - startTime, code)
                } else WorkerStatus.Offline("HTTP $code")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                val errorDetails = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                _workerStatus.value = WorkerStatus.Offline(getApplication<Application>().getString(R.string.worker_error_prefix, errorDetails))
            }
        }
    }

    fun checkForUpdates(onResult: (String, String?) -> Unit) {
        // FOSS upgrades are managed by its distribution channel, not GitHub releases.
        if (BuildConfig.FOSS_EDITION) return
        viewModelScope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    api.getLatestRelease("elhizazi1", "ShizuCoreFetch")
                }
                if (response.isSuccessful && response.body() != null) {
                    val latestTag = response.body()!!.tag_name
                    val url = "https://github.com/elhizazi1/ShizuCoreFetch/releases/tag/$latestTag"
                    val msgSuccess = getApplication<Application>().getString(R.string.update_available, latestTag)
                    onResult(msgSuccess, url)
                } else {
                    val msgHttpError = getApplication<Application>().getString(R.string.update_error_http, response.code())
                    onResult(msgHttpError, null)
                }
            } catch (e: Exception) {
                val msgConnError = getApplication<Application>().getString(R.string.update_error_connection)
                onResult(msgConnError, null)
            }
        }
    }

    val isShizukuRunning: StateFlow<Boolean> = xyz.siwane.shizucorefetch.shizuku.ShizukuManager.isRunning
    val isShizukuGranted: StateFlow<Boolean> = xyz.siwane.shizucorefetch.shizuku.ShizukuManager.isGranted
    val shizukuBinderVersion: StateFlow<Int> = xyz.siwane.shizucorefetch.shizuku.ShizukuManager.binderVersion


    val isSilentInstallEnabled: StateFlow<Boolean> = MutableStateFlow(true)
    private val _externalApkConsent = MutableStateFlow(!BuildConfig.FOSS_EDITION ||
        prefs.getBoolean("foss_external_apk_consent_v1", false))
    val externalApkConsent: StateFlow<Boolean> = _externalApkConsent.asStateFlow()
    private val _showExternalApkConsent = MutableStateFlow(false)
    val showExternalApkConsent: StateFlow<Boolean> = _showExternalApkConsent.asStateFlow()

    fun requestExternalApkConsent() {
        if (BuildConfig.FOSS_EDITION && !_externalApkConsent.value) _showExternalApkConsent.value = true
    }

    fun dismissExternalApkConsent() { _showExternalApkConsent.value = false }

    fun setExternalApkConsent(allowed: Boolean) {
        if (!BuildConfig.FOSS_EDITION) return
        prefs.edit().putBoolean("foss_external_apk_consent_v1", allowed).apply()
        _externalApkConsent.value = allowed
        _showExternalApkConsent.value = false
        if (!allowed) setAutoUpdateMode(AutoUpdateMode.OFF)
    }

    private val _autoUpdateMode = MutableStateFlow(
        if (BuildConfig.FOSS_EDITION && !_externalApkConsent.value) AutoUpdateMode.OFF
        else AutoUpdateMode.entries.firstOrNull { it.name == prefs.getString("auto_update_mode", null) } ?: AutoUpdateMode.OFF
    )
    val autoUpdateMode: StateFlow<AutoUpdateMode> = _autoUpdateMode.asStateFlow()
    private val _useCoreFetchInstallerName = MutableStateFlow(!BuildConfig.FOSS_EDITION && prefs.getBoolean("attribute_installs_to_corefetch", false))
    val useCoreFetchInstallerName: StateFlow<Boolean> = _useCoreFetchInstallerName.asStateFlow()
    private val _bypassVerifier = MutableStateFlow(!BuildConfig.FOSS_EDITION && prefs.getBoolean("bypass_adb_verifier", false))
    /** Temporarily disables Play Protect's check of ADB-style (Shizuku) installs, restoring it afterwards. */
    val bypassVerifier: StateFlow<Boolean> = _bypassVerifier.asStateFlow()
    private val _customInstallerPackage = MutableStateFlow(if (BuildConfig.FOSS_EDITION) "" else prefs.getString("custom_installer_package", "").orEmpty())
    /** Manual installer package passed to `pm install -i`. Empty = this app's own package. */
    val customInstallerPackage: StateFlow<String> = _customInstallerPackage.asStateFlow()
    private val autoUpdateForeground = MutableStateFlow(false)

    fun setAutomaticUpdatesForeground(visible: Boolean) {
        autoUpdateForeground.value = visible
    }

    fun setAutoUpdateMode(mode: AutoUpdateMode) {
        if (BuildConfig.FOSS_EDITION && mode != AutoUpdateMode.OFF && !_externalApkConsent.value) {
            requestExternalApkConsent()
            return
        }
        prefs.edit().putString("auto_update_mode", mode.name).apply()
        _autoUpdateMode.value = mode
    }

    /** Saves the manual installer package. Returns false (and saves nothing) if the value is invalid. */
    fun setCustomInstallerPackage(value: String): Boolean {
        if (BuildConfig.FOSS_EDITION) return false
        val clean = value.trim()
        if (clean.isNotEmpty() && !ApkFileManager.isValidInstallerPackage(clean)) return false
        prefs.edit().putString("custom_installer_package", clean).apply()
        _customInstallerPackage.value = clean
        return true
    }

    fun setBypassVerifier(value: Boolean) {
        if (BuildConfig.FOSS_EDITION) return
        prefs.edit().putBoolean("bypass_adb_verifier", value).apply()
        _bypassVerifier.value = value
    }

    fun setUseCoreFetchInstallerName(value: Boolean) {
        if (BuildConfig.FOSS_EDITION) return
        prefs.edit().putBoolean("attribute_installs_to_corefetch", value).apply()
        _useCoreFetchInstallerName.value = value
    }

    fun refreshShizukuState() {
        xyz.siwane.shizucorefetch.shizuku.ShizukuManager.refreshState()
    }

    fun requestShizukuPermission() {
        xyz.siwane.shizucorefetch.shizuku.ShizukuManager.requestPermission()
    }

    private val _bookmarkedApps = MutableStateFlow<Set<String>>(prefs.getStringSet("bookmarked_apps", emptySet()) ?: emptySet())
    val bookmarkedApps: StateFlow<Set<String>> = _bookmarkedApps.asStateFlow()

    private val storeCacheManager = StoreCacheManager(application)

    private val _allStoreApps = MutableStateFlow<List<DummyApp>>(emptyList())
    val allStoreApps: StateFlow<List<DummyApp>> = _allStoreApps.asStateFlow()

    private val _isLoadingStore = MutableStateFlow(true)
    val isLoadingStore: StateFlow<Boolean> = _isLoadingStore.asStateFlow()

    private val _storeLoadError = MutableStateFlow<String?>(null)
    val storeLoadError: StateFlow<String?> = _storeLoadError.asStateFlow()

    private val _storeSearchQuery = MutableStateFlow("")
    val storeSearchQuery: StateFlow<String> = _storeSearchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null) 
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _availableCategories = MutableStateFlow<List<String>>(emptyList())
    val availableCategories: StateFlow<List<String>> = _availableCategories.asStateFlow()

    private val _filteredStoreApps = MutableStateFlow<List<DummyApp>>(emptyList())
    val filteredStoreApps: StateFlow<List<DummyApp>> = _filteredStoreApps.asStateFlow()

    private val _featuredStoreApps = MutableStateFlow<List<DummyApp>>(emptyList())
    val featuredStoreApps: StateFlow<List<DummyApp>> = _featuredStoreApps.asStateFlow()

    // تطبيقات محظورة (Firestore، فورية) — كتخبى التطبيق من تصفح المتجر فقط
    // (StoreScreen)، بلا ما تمس _allStoreApps الخام اللي كتخدم منها المكتبة/
    // تتبع التثبيت، باش تطبيق محظور مثبت مسبقاً يبقى قابل للإدارة فالمكتبة.
    private val _bannedAppIds = MutableStateFlow<Set<String>>(emptySet())
    val bannedAppIds: StateFlow<Set<String>> = _bannedAppIds.asStateFlow()

    private var isObservingModeration = false

    /** يبدأ الاستماع الفوري لقائمة التطبيقات المحظورة. يُستدعى مرة وحدة عند بداية التطبيق. */
    fun startObservingModeration() {
        if (!BuildConfig.COMMUNITY_ENABLED) return
        if (isObservingModeration) return
        isObservingModeration = true
        viewModelScope.launch {
            moderationRepository.observeBannedApps().collect { banned ->
                _bannedAppIds.value = banned
                applyStoreFilters()
                recomputeFeaturedApps()
            }
        }
    }

    private fun recomputeFeaturedApps() {
        val visible = _allStoreApps.value.filterNot { _bannedAppIds.value.contains(it.appId) }
        _featuredStoreApps.value = visible
            .filter { it.featuredTier != null && it.hasStoreConfig && it.sectionKind == "stable" }
            .sortedWith(compareBy({ it.featuredTier }, { -it.starsCount }))
    }

    private var isFetchingStore = false
    private var lastStoreLoadAtMs = 0L
    private var storeCatalogJob: Job? = null
    private var storePrimaryResult: CompletableDeferred<Boolean>? = null
    private var storeLoadGeneration = 0L
    private var storePresentationGeneration = 0L
    private var visibleStoreRows: List<StoreAppDto> = emptyList()
    private var presentedStoreRows: List<StoreAppDto> = emptyList()
    private var presentedStoreLanguage: String? = null
    private var visibleStablePackages: Set<String> = emptySet()

    fun refreshStoreIfLoaded() {
        if (_allStoreApps.value.isNotEmpty()) loadStoreApps()
    }

    private data class StorePresentation(val apps: List<DummyApp>, val categories: List<String>, val stablePackages: Set<String>)

    private suspend fun showStoreSnapshot(dtoList: List<StoreAppDto>, resetReleaseOverrides: Boolean = false) {
        if (dtoList == presentedStoreRows && presentedStoreLanguage == _languageCode.value &&
            _allStoreApps.value.isNotEmpty()) {
            if (resetReleaseOverrides) _liveReleaseOverrides.value = emptyMap()
            _isLoadingStore.value = false
            return
        }
        visibleStoreRows = dtoList
        val presentationGeneration = ++storePresentationGeneration
        while (presentationGeneration == storePresentationGeneration) {
            // DTO/locale preparation can include several hundred entries; don't occupy
            // the UI thread before the first frame or as a background refresh arrives.
            val appLanguage = _languageCode.value
            val isArabic = appLanguage.substringBefore('-') == "ar"
            val presentation = withContext(Dispatchers.Default) {
                val context = getApplication<Application>()
                val providerLocale = android.content.res.Configuration(context.resources.configuration).apply {
                    setLocale(java.util.Locale.forLanguageTag(appLanguage))
                }
                val providerResources = context.createConfigurationContext(providerLocale).resources
                val apps = dtoList.map { dto ->
                    val item = dto.toDummyApp(languageIsArabic = isArabic, languageCode = appLanguage)
                    if (BuildConfig.FOSS_EDITION && item.sectionKind == "provider" && item.providerKind == "official" &&
                        item.packageName == "moe.shizuku.privileged.api" &&
                        item.repoOwner.equals("RikkaApps", true) && item.repoName.equals("Shizuku", true)) {
                        item.copy(desc = providerResources.getString(R.string.provider_official_shizuku_short),
                            longDescription = providerResources.getString(R.string.provider_official_shizuku_long))
                    } else item
                }
                val categoriesInUse = apps.asSequence().filter { it.sectionKind != "provider" }
                    .flatMap { it.browseCategories.asSequence() }.toSet()
                val categories = xyz.siwane.shizucorefetch.data.CatalogBrowseCategories.order.filter { it in categoriesInUse }
                val stablePackages = apps.asSequence()
                    .filter { it.sectionKind == "stable" || it.sectionKind == "provider" }
                    .flatMap { (listOf(it.packageName) + it.releaseChoices.map { choice -> choice.packageName }).asSequence() }
                    .filter(String::isNotBlank).toSet()
                StorePresentation(apps, categories, stablePackages)
            }
            if (presentationGeneration != storePresentationGeneration) return
            if (appLanguage != _languageCode.value) continue
            presentedStoreRows = dtoList
            presentedStoreLanguage = appLanguage
            if (resetReleaseOverrides) _liveReleaseOverrides.value = emptyMap()
            if (_allStoreApps.value != presentation.apps) {
                _allStoreApps.value = presentation.apps
                _availableCategories.value = presentation.categories
                recomputeFeaturedApps()
                applyStoreFilters()
            }
            // A version or companion HTML change doesn't trigger a device scan.
            if (visibleStablePackages != presentation.stablePackages) {
                visibleStablePackages = presentation.stablePackages
                refreshInstalledApps()
            }
            _isLoadingStore.value = false
            return
        }
    }

    fun loadStoreApps(force: Boolean = false, requireNetwork: Boolean = false, onFinished: () -> Unit = {}) {
        if (isFetchingStore) return
        if (!force && _allStoreApps.value.isNotEmpty() && System.currentTimeMillis() - lastStoreLoadAtMs < 5 * 60 * 1000L) {
            _isLoadingStore.value = false
            return
        }

        val generation = ++storeLoadGeneration
        isFetchingStore = true
        _isLoadingStore.value = _allStoreApps.value.isEmpty()
        _storeLoadError.value = null

        val primaryResult = CompletableDeferred<Boolean>()
        storePrimaryResult = primaryResult
        storeCatalogJob = viewModelScope.launch {
            try {
                val result = storeCacheManager.getStoreApps(
                    forceRefresh = force,
                    allowOfflineFallback = !requireNetwork,
                    revalidateCached = true,
                    onPrimaryReady = { primaryResult.complete(true) }
                ) { snapshot ->
                    withContext(Dispatchers.Main.immediate) {
                        if (generation == storeLoadGeneration) showStoreSnapshot(snapshot, resetReleaseOverrides = force)
                    }
                }
                result.onSuccess {
                    if (generation == storeLoadGeneration) lastStoreLoadAtMs = System.currentTimeMillis()
                }.onFailure { e ->
                    if (generation == storeLoadGeneration) _storeLoadError.value =
                        e.message ?: "تعذر الاتصال بالمتجر. تحقق من الإنترنت."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation == storeLoadGeneration) _storeLoadError.value =
                    e.message ?: "تعذر الاتصال بالمتجر. تحقق من الإنترنت."
            } finally {
                primaryResult.complete(false)
                if (generation == storeLoadGeneration) {
                    _isLoadingStore.value = false
                    isFetchingStore = false
                    onFinished()
                }
            }
        }.also { job -> job.invokeOnCompletion { primaryResult.complete(false) } }
    }

    /** A warm refresh awaits the actual network catalog, not the initial-loading flag or optional HTML. */
    suspend fun refreshStoreApps(): Boolean {
        val active = storePrimaryResult
        val primaryStillLoading = isFetchingStore && active != null && !active.isCompleted
        if (!primaryStillLoading) {
            // A supplement may still be loading after the primary succeeded.
            // Cancel that old generation so this gesture starts a real network refresh.
            if (isFetchingStore) {
                storeLoadGeneration++
                storeCatalogJob?.cancel()
                isFetchingStore = false
            }
            loadStoreApps(force = true, requireNetwork = true)
        }
        return storePrimaryResult?.await() ?: false
    }

    fun clearLocalCaches() {
        storeLoadGeneration++
        storePresentationGeneration++
        storeCatalogJob?.cancel()
        storePrimaryResult?.complete(false)
        storePrimaryResult = null
        isFetchingStore = false
        lastStoreLoadAtMs = 0
        storeCacheManager.invalidateMemory()
        visibleStoreRows = emptyList()
        presentedStoreRows = emptyList()
        presentedStoreLanguage = null
        visibleStablePackages = emptySet()
        _allStoreApps.value = emptyList()
        _availableCategories.value = emptyList()
        applyStoreFilters()
        recomputeFeaturedApps()
        _checkingLiveUpdateFor.value = emptySet()
        _isLoadingStore.value = false
    }

    fun updateStoreSearchQuery(query: String) {
        if (_storeSearchQuery.value == query) return
        _storeSearchQuery.value = query
        applyStoreFilters()
    }

    fun selectStoreCategory(category: String?) {
        _selectedCategory.value = category
        applyStoreFilters()
    }

    private fun applyStoreFilters() {
        var list = _allStoreApps.value.filterNot { _bannedAppIds.value.contains(it.appId) }
        val query = _storeSearchQuery.value.trim()
        if (query.isNotEmpty()) {
            list = list.filter {
                it.name.contains(query, ignoreCase = true) || it.desc.contains(query, ignoreCase = true)
            }
        }
        val category = _selectedCategory.value
        if (!category.isNullOrBlank()) {
            list = list.filter { category in it.browseCategories }
        }
        _filteredStoreApps.value = list
    }

    // ============================================================
    // حالة التثبيت الموحّدة (مصدر حقيقة وحيد لكل الشاشات)
    // ============================================================
    // فحص إجباري وكامل للتطبيقات المثبتة فعليًا على الجهاز (الاسم + اسم الحزمة
    // + الإصدار)، مباشرة من PackageManager. installStates كتدمج هاد الفحص مع
    // قائمة المتجر ومع العمليات الجارية حاليًا (DownloadInstallManager.operations)
    // لتعطي حالة واحدة نهائية لكل تطبيق، تقرا منها StoreScreen وAppDetailsScreen
    // وLibraryScreen بلا أي نسخة محلية مكررة.
    // VirusTotal results published by the CoreFetch Scanner. Optional: a failed download just leaves the map empty.
    private val _vtResults = MutableStateFlow<Map<String, xyz.siwane.shizucorefetch.data.VtResult>>(emptyMap())
    val vtResults: StateFlow<Map<String, xyz.siwane.shizucorefetch.data.VtResult>> = _vtResults.asStateFlow()
    private var vtLoadedAt = 0L

    fun loadVirusTotalResults() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (vtLoadedAt != 0L && now - vtLoadedAt < 6 * 60 * 60 * 1000L) return
        vtLoadedAt = now
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val request = okhttp3.Request.Builder().url(xyz.siwane.shizucorefetch.data.VirusTotalScan.ENDPOINT).build()
                    xyz.siwane.shizucorefetch.network.NetworkModule.plainOkHttpClient.newCall(request).execute().use { response ->
                        check(response.isSuccessful) { "HTTP ${response.code}" }
                        val source = (response.body ?: error("empty")).source()
                        check(!source.request(8L * 1024 * 1024)) { "too large" }
                        xyz.siwane.shizucorefetch.data.VirusTotalScan.parse(source.readUtf8())
                    }
                }.getOrNull()
            }
            if (parsed != null) _vtResults.value = parsed else vtLoadedAt = 0L
        }
    }

    private val _installedByPackage = MutableStateFlow<Map<String, InstalledAppInfo>>(emptyMap())

    // ============================================================
    // تحقق مباشر من GitHub لتطبيق واحد (زر "تحقق من التحديثات")
    // ============================================================
    private val _liveReleaseOverrides = MutableStateFlow<Map<String, LiveReleaseCheck>>(emptyMap())
    val liveReleaseOverrides: StateFlow<Map<String, LiveReleaseCheck>> = _liveReleaseOverrides.asStateFlow()
    private val _checkingLiveUpdateFor = MutableStateFlow<Set<String>>(emptySet())
    val checkingLiveUpdateFor: StateFlow<Set<String>> = _checkingLiveUpdateFor.asStateFlow()
    private val _liveUpdateCheckError = MutableStateFlow<Map<String, String>>(emptyMap())
    val liveUpdateCheckError: StateFlow<Map<String, String>> = _liveUpdateCheckError.asStateFlow()

    fun checkLiveUpdate(app: DummyApp) {
        if (isFetchingStore) return
        _checkingLiveUpdateFor.value = setOf(app.appId)
        _liveUpdateCheckError.value = emptyMap()
        loadStoreApps(force = true, requireNetwork = true, onFinished = {
            _checkingLiveUpdateFor.value = emptySet()
            val error = storeLoadError.value
            if (error != null) _liveUpdateCheckError.value = mapOf(app.appId to error)
            else _allStoreApps.value.firstOrNull { it.appId == app.appId }?.let { refreshed ->
                val selected = selectedCatalogEdition(refreshed)
                val version = selected?.let { it.versionTag.ifBlank { it.versionName } } ?: refreshed.versionTag
                _liveReleaseOverrides.value = mapOf(app.appId to LiveReleaseCheck(
                    versionTag = version, apkUrl = selected?.apkUrl.orEmpty(), apkSizeBytes = selected?.apkSize ?: 0,
                    releaseNotes = refreshed.releaseNotes, checkedAtMs = System.currentTimeMillis()
                ))
            }
        })
    }

    // A single worker coalesces resume, installer and catalog signals. No concurrent
    // scans or provisional "Update" from an obsolete disk snapshot.
    private val installedScanRequests = Channel<Unit>(Channel.CONFLATED)

    fun refreshInstalledApps() {
        installedScanRequests.trySend(Unit)
    }

    private fun observeInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            for (request in installedScanRequests) {
                val providerPackages = _allStoreApps.value.asSequence()
                    .filter { it.sectionKind == "provider" }
                    .map { it.packageName }.filter(String::isNotBlank).toSet()
                val installed = InstalledAppsScanner.scan(getApplication<Application>(), providerPackages)
                if (installed != null) _installedByPackage.value = installed
            }
        }
    }

    // Compare installed package IDs and compatible catalog editions only when the
    // live package snapshot or catalog changes, not on every download progress tick.
    private val deviceIsTv by lazy {
        getApplication<Application>().packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    }
    private val deviceAbis by lazy { Build.SUPPORTED_ABIS.toList() }

    private fun selectEdition(app: DummyApp, installed: Map<String, InstalledAppInfo> = _installedByPackage.value) =
        CatalogEditionPolicy.select(
            app.releaseChoices,
            deviceIsTv,
            deviceAbis,
            app.releaseChoices.mapNotNull { choice ->
                installed[choice.packageName]?.let { choice.packageName to it.catalogSource }
            }.toMap()
        )

    /** The package an entry is matched by; "Updates" and "Installed Apps" must use the same one. */
    fun libraryPackageOf(app: DummyApp): String =
        selectEdition(app)?.choice?.packageName?.takeIf(String::isNotBlank) ?: app.packageName

    private fun providerInstallState(
        app: DummyApp, choice: CatalogReleaseChoice?, installed: Map<String, InstalledAppInfo>
    ): InstallUiState = ProviderInstallPolicy.state(
        expectedPackage = app.packageName, choice = choice, installed = installed[app.packageName],
        compatible = choice != null && CatalogEditionPolicy.compatible(choice, deviceIsTv, deviceAbis) &&
            CatalogApkPolicy.action(app.shizukuKind, app.shizukuVerification, choice.packageName,
                choice.versionTag, choice.apkUrl, deviceIsTv) != CatalogApkPolicy.Action.NONE
    )

    private val restingInstallStates: StateFlow<Map<String, InstallUiState>> = combine(
        _allStoreApps, _installedByPackage
    ) { apps, byPkg ->
        val result = HashMap<String, InstallUiState>(apps.size)
        for (app in apps) {
            val edition = selectEdition(app, byPkg)
            val choice = edition?.choice
            val pkg = choice?.packageName ?: app.packageName
            result[app.appId] = when {
                app.sectionKind == "provider" -> providerInstallState(app, choice, byPkg)
                // An unconfirmed entry is not yet known to be that app: its APK can be another app's build (shaders
                // hosts MT Manager, a Shizuku patch repo hosts Shizuku). A matching package name is not enough there:
                // the installed app's label must also look like the entry's own name. Beta and verified entries keep
                // the package match.
                pkg !in byPkg -> InstallUiState.Install
                app.sectionKind == "pending" &&
                    !xyz.siwane.shizucorefetch.data.PendingInstallIdentity.sameApp(byPkg[pkg]?.label, app.name, app.repoName) ->
                    InstallUiState.Install
                edition?.sourceConfirmed != true || catalogApkAction(app, byPkg) != CatalogApkPolicy.Action.INSTALL -> InstallUiState.Open
                else -> InstallStateResolver.resolve(
                    appName = app.name, declaredPackageName = pkg, rememberedPackageName = null,
                    versionTag = choice?.versionTag.orEmpty(), installedByPackage = byPkg, installedByName = emptyMap(),
                    remoteVersionCode = choice?.versionCode ?: 0L, remoteVersionName = choice?.versionName.orEmpty()
                ).state
            }
        }
        result
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Keep the actual install state separate from update prompts. A skipped release
    // is still installed, but no longer prompts for an update in any catalog card.
    private val promptedInstallStates = combine(
        restingInstallStates, _allStoreApps, _installedByPackage, ignoredUpdates
    ) { resting, apps, installed, rules ->
        if (rules.isEmpty()) resting
        else {
            val result = resting.toMutableMap()
            for (app in apps) {
                val state = resting[app.appId] ?: continue
                if (state == InstallUiState.Update && isUpdateIgnored(app, selectEdition(app, installed)?.choice, rules)) {
                    result[app.appId] = UpdateIgnorePolicy.visibleState(state, true)
                }
            }
            result
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // "الحالة الظاهرة": دمج خفيف وسريع فوق الحالة المستقرة — العمليات الجارية
    // (تحميل/تثبيت) كتعلو فوق النتيجة المحسوبة بلا إعادة حساب المطابقة لكل
    // الـ121 تطبيق فكل مرة. الحالة الشائعة (ماكاينش تحميل جاري) كترجع resting
    // مباشرة بلا أي نسخ إضافي.
    val installStates: StateFlow<Map<String, InstallUiState>> = combine(
        promptedInstallStates, DownloadInstallManager.operations
    ) { resting, activeOps ->
        if (activeOps.isEmpty()) {
            resting
        } else {
            val merged = resting.toMutableMap()
            for ((appId, state) in activeOps) merged[appId] = state
            merged
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val libraryUpdates: StateFlow<List<DummyApp>> = combine(
        _allStoreApps, installStates, bannedAppIds, ignoredUpdates
    ) { apps, states, hiddenIds, rules ->
        val installed = _installedByPackage.value
        val visibleApps = if (rules.isEmpty()) apps
            else apps.filterNot { isUpdateIgnored(it, selectEdition(it, installed)?.choice, rules) }
        LibraryUpdatePolicy.uniqueAvailable(visibleApps, states, hiddenIds, id = DummyApp::appId) { app ->
            selectEdition(app, installed)?.choice?.packageName?.takeIf(String::isNotBlank) ?: app.packageName
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Install states without running downloads, so an app does not change entry while updating. */
    val settledInstallStates: StateFlow<Map<String, InstallUiState>> get() = restingInstallStates

    // React to results already present in the regular catalog. This adds no scheduled
    // catalog checks; only a visible activity can start a new foreground download.
    private fun observeAutomaticUpdates() {
        val context = getApplication<Application>()
        val readyMode = combine(autoUpdateForeground, autoUpdateMode, isShizukuRunning, isShizukuGranted) { visible, mode, running, granted ->
            if (visible && running && granted) mode else AutoUpdateMode.OFF
        }
        val idle = DownloadInstallManager.operations.map { it.isEmpty() }.distinctUntilChanged()
        viewModelScope.launch {
            val attempted = mutableSetOf<Triple<String, Long, android.net.Network>>()
            combine(libraryUpdates, readyMode, idle, AutomaticUpdateNetwork.changes(context)) { apps, mode, isIdle, _ ->
                if (isIdle && mode != AutoUpdateMode.OFF) apps to mode else null
            }.collect { result ->
                val (apps, mode) = result ?: return@collect
                val connection = AutomaticUpdateNetwork.connected(context) ?: return@collect
                val installedPackages = _installedByPackage.value
                for (entry in apps) {
                    val app = _allStoreApps.value.firstOrNull { it.appId == entry.appId } ?: continue
                    if (app.appId in bannedAppIds.value) continue
                    val selection = selectEdition(app, installedPackages) ?: continue
                    val choice = selection.choice
                    if (isUpdateIgnored(app, choice)) continue
                    val installed = installedPackages[choice.packageName] ?: continue
                    val knownSource = installed.catalogSource.isNotBlank() && installed.catalogSource == choice.source &&
                        choice.source in setOf("github", "fdroid", "izzy", "gitlab")
                    if (!AutomaticUpdatePolicy.eligible(
                            mode, connection.wifi, connection.mobile,
                            stable = app.sectionKind == "stable" && choice.channel == "stable",
                            confirmedSource = selection.sourceConfirmed && knownSource,
                            signerPinned = choice.signerSha256.isNotEmpty(),
                            sizeKnown = choice.apkSize > 0L,
                            installedVersion = installed.versionCode,
                            releasedVersion = choice.versionCode,
                            selfUpdate = choice.packageName == context.packageName
                        ) || catalogApkAction(app, installedPackages) != CatalogApkPolicy.Action.INSTALL) continue
                    val attempt = Triple(choice.packageName, choice.versionCode, connection.network)
                    if (attempt in attempted) continue
                    val permitted = {
                        val current = AutomaticUpdateNetwork.connected(context)
                        current != null && current.network == connection.network &&
                            autoUpdateForeground.value && isShizukuGranted.value && isShizukuRunning.value &&
                            autoUpdateMode.value.permits(current.wifi, current.mobile) &&
                            app.appId !in bannedAppIds.value && !isUpdateIgnored(app, choice)
                    }
                    if (!permitted() || DownloadInstallManager.operations.value.isNotEmpty()) break
                    attempted.add(attempt)
                    dispatchCatalogApk(app, choice, downloadOnly = false, archiveSize = choice.apkSize,
                        automaticVersionCode = choice.versionCode, downloadNetwork = connection.network,
                        shouldContinue = permitted)
                    break
                }
            }
        }
    }

    fun resolvedPackageNameFor(app: DummyApp): String? {
        val choice = selectedCatalogEdition(app)
        if (app.sectionKind == "provider") {
            val installed = _installedByPackage.value[app.packageName] ?: return null
            val signers = InstalledAppsScanner.currentSigners(getApplication<Application>().packageManager, app.packageName)
            if (!ProviderInstallPolicy.matchingPackage(app.packageName, choice, installed.copy(currentSignerSha256 = signers))) return null
        }
        val pkg = choice?.packageName ?: app.packageName
        return pkg.takeIf { it.isNotBlank() && ApkFileManager.isPackageInstalled(getApplication<Application>(), it) }
    }

    fun selectedCatalogEdition(app: DummyApp): CatalogReleaseChoice? = selectEdition(app)?.choice

    private fun catalogPlayChoice(app: DummyApp): CatalogReleaseChoice? {
        val options = app.releaseChoices.filter { it.playUrl.isNotBlank() }
        val selected = selectedCatalogEdition(app)
        return options.firstOrNull {
            (selected == null || selected.packageName == it.packageName) &&
                _installedByPackage.value[it.packageName]?.catalogSource == "google_play"
        } ?: if (selected == null) options.firstOrNull { it.packageName == app.packageName } ?: options.firstOrNull() else null
    }

    fun canOpenCatalogPlay(app: DummyApp): Boolean = catalogPlayChoice(app) != null

    fun openCatalogPlay(app: DummyApp, choice: CatalogReleaseChoice? = null): Boolean {
        val url = (choice ?: catalogPlayChoice(app))?.playUrl.orEmpty()
        val uri = Uri.parse(url)
        if (uri.scheme != "https" || uri.host != "play.google.com" || uri.path != "/store/apps/details" ||
            uri.getQueryParameter("id").isNullOrBlank()) return false
        return runCatching {
            getApplication<Application>().startActivity(
                Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.isSuccess
    }

    fun catalogApkAction(app: DummyApp): CatalogApkPolicy.Action = catalogApkAction(app, _installedByPackage.value)

    private fun catalogApkAction(app: DummyApp, installed: Map<String, InstalledAppInfo>): CatalogApkPolicy.Action {
        val selection = selectEdition(app, installed) ?: return CatalogApkPolicy.Action.NONE
        val choice = selection.choice
        // F-Droid manages upgrades to the FOSS package; don't offer a competing self-update.
        if (BuildConfig.FOSS_EDITION && choice.packageName == getApplication<Application>().packageName) {
            return CatalogApkPolicy.Action.NONE
        }
        if (app.sectionKind == "provider" && providerInstallState(app, choice, installed) == InstallUiState.Update) {
            return CatalogApkPolicy.Action.INSTALL
        }
        // "Unconfirmed" (dependency check failed or still waiting) is a stable release like any other: the app
        // recognises an installed copy and offers Install / Update / Open. Beta ("unclassified") stays download-only.
        val unconfirmed = app.sectionKind == "pending" && choice.channel == "pending"
        val action = CatalogApkPolicy.action(
            if (unconfirmed) "optional" else app.shizukuKind, if (unconfirmed) "verified" else app.shizukuVerification,
            choice.packageName, choice.versionTag, choice.apkUrl,
            deviceIsTv, trustedStable = unconfirmed || (choice.channel == "stable" && app.sectionKind == "stable"),
            explicitDeviceCompatible = CatalogEditionPolicy.compatible(choice, deviceIsTv, deviceAbis)
        )
        val trustedChannel = unconfirmed || (app.sectionKind == "stable" && choice.channel == "stable")
        return if (action == CatalogApkPolicy.Action.INSTALL && (!trustedChannel || !selection.sourceConfirmed))
            CatalogApkPolicy.Action.DOWNLOAD else action
    }

    fun installOrUpdateApp(app: DummyApp) {
        val current = _allStoreApps.value.firstOrNull { it.appId == app.appId } ?: return
        if (canOpenCatalogPlay(current) && openCatalogPlay(current)) return
        val choice = selectedCatalogEdition(current) ?: return
        val action = catalogApkAction(current)
        if (action != CatalogApkPolicy.Action.NONE) dispatchCatalogApk(current, choice, action == CatalogApkPolicy.Action.DOWNLOAD)
    }

    fun saveCatalogEdition(app: DummyApp, choice: CatalogReleaseChoice) {
        val current = _allStoreApps.value.firstOrNull { it.appId == app.appId } ?: return
        val published = current.releaseChoices.firstOrNull { it.id == choice.id } ?: return
        if (published.playUrl.isNotBlank() && published.apkUrl.isBlank()) {
            openCatalogPlay(current, published)
        } else if (CatalogApkPolicy.action(
                current.shizukuKind, current.shizukuVerification, published.packageName,
                published.versionTag, published.apkUrl, deviceIsTv
            ) != CatalogApkPolicy.Action.NONE) {
            dispatchCatalogApk(current, published, downloadOnly = true)
        }
    }

    internal fun saveHistoricalApk(app: DummyApp, publishedAnchor: CatalogReleaseChoice, tag: String) {
        val current = _allStoreApps.value.firstOrNull { it.appId == app.appId } ?: return
        val selected = selectedCatalogEdition(current)
        val anchor = DetailsReleaseHistory.anchor(current.repoOwner, current.repoName,
            selected?.packageName ?: current.packageName, selected, current.releaseChoices)
            ?.takeIf { it.id == publishedAnchor.id && it.apkUrl == publishedAnchor.apkUrl } ?: return
        viewModelScope.launch {
            val item = DetailsReleaseHistory.peek(current.repoOwner, current.repoName, anchor)
                ?.firstOrNull { it.release.versionTag == tag &&
                    DetailsReleaseHistory.eligibleDownload(current.repoOwner, current.repoName, it, anchor) }
                ?: return@launch
            // Check that the selected catalog edition did not change while opening local storage.
            val latest = _allStoreApps.value.firstOrNull { it.appId == app.appId } ?: return@launch
            if (latest.releaseChoices.none { it.id == anchor.id && it == anchor }) return@launch
            if (!DetailsReleaseHistory.eligibleDownload(latest.repoOwner, latest.repoName, item, anchor)) return@launch
            if (CatalogApkPolicy.action(latest.shizukuKind, latest.shizukuVerification, anchor.packageName,
                    tag, item.release.apkUrl, deviceIsTv) == CatalogApkPolicy.Action.NONE) return@launch
            dispatchCatalogApk(latest, anchor.copy(apkUrl = item.release.apkUrl, versionTag = tag),
                downloadOnly = true, archiveSize = item.release.apkSize, archiveSha256 = item.sha256)
        }
    }

    internal suspend fun editionSignerConflicts(choices: List<CatalogReleaseChoice>): Set<String> =
        withContext(Dispatchers.IO) {
            val pm = getApplication<Application>().packageManager
            val groups = choices.filter { it.signerSha256.isNotEmpty() && it.apkUrl.isNotBlank() }
                .groupBy { it.packageName }
            buildSet {
                groups.forEach { (pkg, editions) ->
                    val installed = InstalledAppsScanner.currentSigners(pm, pkg)
                    if (installed.isNotEmpty()) editions.forEach {
                        if (it.signerSha256.toSet() != installed) add(it.id)
                    }
                }
            }
        }

    private fun dispatchCatalogApk(app: DummyApp, choice: CatalogReleaseChoice, downloadOnly: Boolean,
        archiveSize: Long = 0, archiveSha256: String = "",
        automaticVersionCode: Long = 0L, downloadNetwork: android.net.Network? = null,
        shouldContinue: () -> Boolean = { true }
    ) {
        if (BuildConfig.FOSS_EDITION) {
            if (choice.packageName == getApplication<Application>().packageName) return
            if (!_externalApkConsent.value) {
                if (automaticVersionCode == 0L) requestExternalApkConsent()
                return
            }
        }
        DownloadInstallManager.startInstall(
            context = getApplication<Application>(),
            appId = app.appId,
            appName = app.name,
            repoName = app.repoName,
            apkUrl = choice.apkUrl,
            versionTag = choice.versionTag,
            isShizukuGranted = isShizukuGranted.value && app.sectionKind != "provider",
            isSilentInstallEnabled = isSilentInstallEnabled.value && app.sectionKind != "provider",
            expectedPackageName = choice.packageName,
            downloadOnly = downloadOnly,
            catalogSource = choice.source,
            catalogSigners = choice.signerSha256,
            archiveSize = archiveSize,
            archiveSha256 = archiveSha256,
            allowSystemInstaller = app.sectionKind == "provider",
            attributeToCoreFetch = useCoreFetchInstallerName.value,
            installerOverride = customInstallerPackage.value,
            bypassVerifier = bypassVerifier.value,
            automaticVersionCode = automaticVersionCode,
            downloadNetwork = downloadNetwork,
            shouldContinue = { shouldContinue() && (!BuildConfig.FOSS_EDITION || _externalApkConsent.value) }
        )
    }

    fun openInstalledApp(app: DummyApp): Boolean {
        val pkg = resolvedPackageNameFor(app) ?: return false
        val intent = ApkFileManager.buildLaunchIntent(getApplication<Application>(), pkg) ?: return false
        getApplication<Application>().startActivity(intent)
        return true
    }

    /** يحذف تطبيق مثبت. العملية كتخدم فـ DownloadInstallManager بنفس منطق startInstall. */
    fun uninstallApp(app: DummyApp, confirmedPackage: String) {
        val pkg = resolvedPackageNameFor(app) ?: return
        if (pkg != confirmedPackage) return
        if (!ApkFileManager.isSafeInstalledTarget(getApplication<Application>(), pkg)) return
        DownloadInstallManager.startUninstall(getApplication<Application>(), app.appId, pkg, isShizukuGranted.value)
    }

    // ============================================================
    // حالة الاتصال بالإنترنت الحقيقية (لشارة Online/Offline)
    // ============================================================
    // كانت شارة "Online" فالشاشة الرئيسية نص ثابت (Static) بلا أي فحص حقيقي —
    // دايمًا خضراء حتى لو الجهاز فوضع الطيران. دابا كتراقب ConnectivityManager
    // فعليًا وكتبدّل فوريًا مع أي تغيير حقيقي فحالة الشبكة.
    //
    // SharingStarted.Eagerly (بدل WhileSubscribed(5000)): المراقبة كتبدا مع
    // إنشاء الـ ViewModel وكتبقى شغالة طول عمر التطبيق كاملة، بلا ما تتوقف
    // وتعاود تبدا حسب وجود/غياب مستمعين (Composable). قبل هادشي، فأي لحظة ما
    // كانش فيها مستمع نشيط لـ 5 ثواني، كان NetworkCallback كيتلغى تسجيله
    // بالكامل (awaitClose)، فالتطبيق كان "يفوت" أحداث فقدان الشبكة الحقيقية
    // للحظتها، وما كان كيصحح الحالة غير ملي تعاود تسجيل مستمع جديد (كخروج
    // ودخول التطبيق) — دابا التسجيل دائم وفوري.
    val isOnline: StateFlow<Boolean> = NetworkStatusMonitor.observe(getApplication<Application>())
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    init {
        if (BuildConfig.COMMUNITY_ENABLED && tokenStore.hasToken()) {
            viewModelScope.launch { refreshProfile() }
        }

        observeInstalledApps()
        refreshInstalledApps()
        observeAutomaticUpdates()

        // نلتقطو نتائج التحميل/التثبيت الجاية من DownloadInstallManager (اللي
        // كيخدم دابا مستقل عن أي شاشة) باش: (1) نعاودو فحص التطبيقات المثبتة
        // فور ما تكمل عملية (تثبيت/تحديث/حذف)، حتى الحالة تتبدّل لـ"فتح" أو
        // "تثبيت" فوريًا بلا حاجة لسحب يدوي للتحديث، و(2) نبينو رسالة توست
        // مناسبة عند النجاح (الحذف) أو الفشل، بلا ما كل شاشة تدير هادشي بروحها.
        viewModelScope.launch {
            DownloadInstallManager.events.collect { event ->
                when (event) {
                    is DownloadInstallManager.InstallEvent.Finished -> {
                        refreshInstalledApps()
                        val appContext = getApplication<Application>()
                        if (event.success) {
                            if (event.operation == "download") {
                                Toast.makeText(appContext, R.string.catalog_saved_to_library, Toast.LENGTH_SHORT).show()
                            } else if (event.operation == "uninstall") {
                                Toast.makeText(appContext, appContext.getString(R.string.toast_uninstalled), Toast.LENGTH_SHORT).show()
                            }
                        } else if (!event.errorMessage.isNullOrBlank()) {
                            Toast.makeText(appContext, event.errorMessage, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    fun updateThemeMode(mode: String) {
        _themeMode.value = mode
        prefs.edit().putString("theme_mode", mode).apply()
    }

    fun updateThemeColorIndex(index: Int) {
        _useCustomColor.value = false
        _isDynamicColor.value = false
        prefs.edit().putBoolean("use_custom_color", false).apply()
        prefs.edit().putBoolean("dynamic_color", false).apply()

        _themeColorIndex.value = index
        prefs.edit().putInt("theme_color", index).apply()
    }

    fun updateDynamicColor(isDynamic: Boolean) {
        _isDynamicColor.value = isDynamic
        prefs.edit().putBoolean("dynamic_color", isDynamic).apply()
        if (isDynamic) {
            _useCustomColor.value = false
            prefs.edit().putBoolean("use_custom_color", false).apply()
        }
    }

    fun updateCustomHexColor(hex: String) {
        _isDynamicColor.value = false
        prefs.edit().putBoolean("dynamic_color", false).apply()

        _useCustomColor.value = true
        prefs.edit().putBoolean("use_custom_color", true).apply()

        _customHexColor.value = hex
        prefs.edit().putString("custom_hex_color", hex).apply()
    }

    fun updateUiScale(scale: Float) {
        _uiScale.value = scale
        prefs.edit().putFloat("ui_scale", scale).apply()
    }

    fun updateLanguage(code: String) {
        _languageCode.value = code
        prefs.edit().putString("language", code).apply()
        
        // All supported locales reuse this same worker snapshot. Language changes
        // must never block while the optional companion HTML is being fetched.
        val saved = visibleStoreRows
        if (saved.isNotEmpty()) viewModelScope.launch {
            if (saved === visibleStoreRows) showStoreSnapshot(saved)
        }
    }

    fun startGithubOAuth(): String {
        val state = GitHubAuth.generateState()
        pendingState = state
        _authUiState.value = AuthUiState.Idle
        return GitHubAuth.buildAuthorizeUrl(state = state)
    }

    fun currentPendingState(): String = pendingState ?: ""

    fun completeGithubOAuth(code: String) {
        if (!BuildConfig.COMMUNITY_ENABLED) return
        _authUiState.value = AuthUiState.Loading
        viewModelScope.launch {
            try {
                val token = withContext(Dispatchers.IO) { exchangeCodeForToken(code) }
                if (token == null) {
                    _authUiState.value = AuthUiState.Error(
                        "تعذر تبادل الكود بتوكن حقيقي. تأكد من إعدادات GITHUB_CLIENT_ID و GITHUB_CLIENT_SECRET في Cloudflare Worker."
                    )
                    return@launch
                }
                tokenStore.saveToken(token)
                refreshProfile()
                xyz.siwane.shizucorefetch.data.CommunitySession.signIn(token)
                _authUiState.value = AuthUiState.Idle
            } catch (e: Exception) {
                _authUiState.value = AuthUiState.Error(e.message ?: "فشل تسجيل الدخول.")
            } finally {
                pendingState = null
            }
        }
    }


    fun cancelGithubOAuth() {
        pendingState = null
        _authUiState.value = AuthUiState.Idle
    }

    fun loginWithPersonalToken(token: String) {
        if (!BuildConfig.COMMUNITY_ENABLED) return
        if (token.isBlank()) return
        _authUiState.value = AuthUiState.Loading
        viewModelScope.launch {
            try {
                val resp = withContext(Dispatchers.IO) { api.getAuthenticatedUser(bearer(token)) }
                if (resp.isSuccessful && resp.body() != null) {
                    tokenStore.saveToken(token)
                    applyUser(resp.body()!!)
                    fetchUserRepos()
                    xyz.siwane.shizucorefetch.data.CommunitySession.signIn(token)
                    _authUiState.value = AuthUiState.Idle
                } else {
                    _authUiState.value = AuthUiState.Error("التوكن غير صالح أو ليس له صلاحيات كافية (HTTP ${resp.code()}).")
                }
            } catch (e: Exception) {
                _authUiState.value = AuthUiState.Error(e.message ?: "تعذر التحقق من التوكن، تحقق من الإنترنت.")
            }
        }
    }

    private fun exchangeCodeForToken(code: String): String? {
        val exchangeUrl = GitHubAuth.BACKEND_TOKEN_EXCHANGE_URL

        val formBuilder = FormBody.Builder()
            .add("action", "oauth")
            .add("code", code)
        val requestBody = formBuilder.build()

        val request = Request.Builder()
            .url(exchangeUrl)
            .header("Accept", "application/json")
            .post(requestBody)
            .build()

        NetworkModule.plainOkHttpClient.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string() ?: return null
            if (!response.isSuccessful) return null
            val json = JSONObject(bodyStr)
            if (json.has("error")) return null
            return json.optString("access_token").ifBlank { null }
        }
    }

    private suspend fun refreshProfile() {
        val token = tokenStore.getToken() ?: return
        try {
            val resp = withContext(Dispatchers.IO) { api.getAuthenticatedUser(bearer(token)) }
            if (resp.isSuccessful && resp.body() != null) {
                applyUser(resp.body()!!)
                fetchUserRepos()
            } else if (resp.code() == 401) {
                logoutGithub()
            }
        } catch (_: Exception) {
        }
    }

    private fun applyUser(user: xyz.siwane.shizucorefetch.network.GitHubUser) {
        _isGithubLoggedIn.value = true
        _isTokenActive.value = true
        _githubUsername.value = user.login
        refreshCommentPermissions()
        _githubAvatarUrl.value = user.avatar_url ?: ""
        _githubName.value = user.name ?: user.login
        _githubEmail.value = user.email ?: ""
        _githubBio.value = user.bio ?: ""
        _githubProfileUrl.value = user.html_url ?: "https://github.com/${user.login}"
        
        _githubFollowers.value = user.followers
        _githubFollowing.value = user.following

        prefs.edit()
            .putBoolean("github_logged_in", true)
            .putBoolean("token_active", true)
            .putString("github_username", user.login)
            .putString("github_avatar_url", user.avatar_url ?: "")
            .putString("github_name", user.name ?: user.login)
            .putString("github_email", user.email ?: "")
            .putString("github_bio", user.bio ?: "")
            .putString("github_profile_url", user.html_url ?: "")
            .putInt("github_followers", user.followers)
            .putInt("github_following", user.following)
            .apply()
    }

    private suspend fun fetchUserRepos() {
        val token = tokenStore.getToken() ?: return
        try {
            val resp = withContext(Dispatchers.IO) { api.getAuthenticatedUserRepos(bearer(token)) }
            if (resp.isSuccessful) {
                _userRepos.value = resp.body() ?: emptyList()
            }
        } catch (_: Exception) {
        }
    }

    fun logoutGithub() {
        moderationPermissionsJob?.cancel()
        moderationListJob?.cancel()
        _commentPermissions.value = emptySet()
        _allComments.value = emptyList()
        _adminBans.value = emptyList()
        _allCommentsError.value = null
        _isLoadingAllComments.value = false
        tokenStore.clearToken()
        _isGithubLoggedIn.value = false
        _isTokenActive.value = false
        _githubUsername.value = ""
        _githubAvatarUrl.value = ""
        _githubName.value = ""
        _githubEmail.value = ""
        _githubBio.value = ""
        _githubProfileUrl.value = ""
        _userRepos.value = emptyList()
        
        _githubFollowers.value = 0
        _githubFollowing.value = 0

        prefs.edit()
            .putBoolean("github_logged_in", false)
            .putBoolean("token_active", false)
            .putString("github_username", "")
            .putString("github_avatar_url", "")
            .putString("github_name", "")
            .putString("github_email", "")
            .putString("github_bio", "")
            .putString("github_profile_url", "")
            .putInt("github_followers", 0)
            .putInt("github_following", 0)
            .apply()
    }

    private val ratingsRepository = RatingsRepository()
    private val moderationRepository = ModerationRepository()
    private var ratingsJob: kotlinx.coroutines.Job? = null

    private val _currentAppRating = MutableStateFlow(AppRatingSummary())
    val currentAppRating: StateFlow<AppRatingSummary> = _currentAppRating.asStateFlow()

    private val _myRating = MutableStateFlow<Int?>(null)
    val myRating: StateFlow<Int?> = _myRating.asStateFlow()

    private val _isSubmittingRating = MutableStateFlow(false)
    val isSubmittingRating: StateFlow<Boolean> = _isSubmittingRating.asStateFlow()

    private val _ratingError = MutableStateFlow<String?>(null)
    val ratingError: StateFlow<String?> = _ratingError.asStateFlow()

    fun observeAppRating(owner: String, repo: String) {
        if (!BuildConfig.COMMUNITY_ENABLED) return
        ratingsJob?.cancel()
        _myRating.value = null
        _ratingError.value = null
        if (owner.isBlank() || repo.isBlank()) return

        ratingsJob = viewModelScope.launch {
            ratingsRepository.observeRating(owner, repo).collect { summary ->
                _currentAppRating.value = summary
            }
        }

        val username = _githubUsername.value
        if (username.isNotBlank()) {
            viewModelScope.launch {
                try {
                    _myRating.value = ratingsRepository.getMyRating(owner, repo, username)
                } catch (_: Exception) { }
            }
        }
    }

    fun submitRating(app: DummyApp, stars: Int, installRequiredMessage: String) {
        if (!BuildConfig.COMMUNITY_ENABLED) return
        if (_isSubmittingRating.value) return
        val username = _githubUsername.value
        if (username.isBlank()) {
            _ratingError.value = "يجب تسجيل الدخول أولاً لإرسال تقييم."
            return
        }
        _isSubmittingRating.value = true
        _ratingError.value = null
        viewModelScope.launch {
            try {
                val sent = withContext(Dispatchers.IO) {
                    val installed = RatingInstallPolicy.hasInstalledEdition(
                        app.packageName,
                        app.releaseChoices.map { it.packageName }
                    ) { packageName ->
                        try {
                            ApkFileManager.isPackageInstalled(getApplication<Application>(), packageName)
                        } catch (_: SecurityException) {
                            false
                        }
                    }
                    if (installed) ratingsRepository.submitRating(app.repoOwner, app.repoName, username, stars)
                    installed
                }
                if (sent) _myRating.value = stars
                else _ratingError.value = installRequiredMessage
            } catch (e: Exception) {
                _ratingError.value = e.message ?: "تعذر إرسال التقييم، تحقق من الإنترنت."
            } finally {
                _isSubmittingRating.value = false
            }
        }
    }

    private val _comments = MutableStateFlow<List<GitHubComment>>(emptyList())
    val comments: StateFlow<List<GitHubComment>> = _comments.asStateFlow()

    private val _commentsIssueNumber = MutableStateFlow<Int?>(null)
    val commentsIssueNumber: StateFlow<Int?> = _commentsIssueNumber.asStateFlow()

    private val _isLoadingComments = MutableStateFlow(false)
    val isLoadingComments: StateFlow<Boolean> = _isLoadingComments.asStateFlow()

    private val _commentsError = MutableStateFlow<String?>(null)
    val commentsError: StateFlow<String?> = _commentsError.asStateFlow()

    private val _isPostingComment = MutableStateFlow(false)
    val isPostingComment: StateFlow<Boolean> = _isPostingComment.asStateFlow()

    private val _commentReactions = MutableStateFlow<Map<Long, List<GitHubReaction>>>(emptyMap())
    val commentReactions: StateFlow<Map<Long, List<GitHubReaction>>> = _commentReactions.asStateFlow()

    // يحمل مفتاح (appName|packageName) للتطبيق المطلوب حالياً + مهمة التحميل الجارية،
    // حتى لا تكتب استجابة قديمة/بطيئة لتطبيق سابق فوق تعليقات تطبيق جديد تم فتحه بعده.
    private var commentsLoadJob: Job? = null
    private var activeCommentsKey: String? = null
    private var activeStoreIssueNumber = 0
    private var activeReviewIssueNumbers: List<Int> = emptyList()
    private var commentsGeneration = 0L

    val isCurrentUserAdmin: Boolean
        get() = _githubUsername.value.equals(StoreConfig.ADMIN_USERNAME, ignoreCase = true)

    // كل التعليقات والتفاعلات تُقرأ وتُكتب حصرياً فـ المستودع المركزي
    // (StoreConfig.CENTRAL_REVIEWS_OWNER/REPO)، وليس فـ مستودع المطور الأصلي للتطبيق.
    private var reviewIndexAt = 0L
    private var reviewIndex: List<xyz.siwane.shizucorefetch.network.GitHubIssue> = emptyList()

    private fun checkReviewResponse(response: retrofit2.Response<*>) {
        if (response.isSuccessful) return
        val appContext = getApplication<Application>()
        val limited = response.code() == 429 || (response.code() == 403 &&
            (response.headers()["X-RateLimit-Remaining"] == "0" || response.errorBody()?.string()?.contains("rate limit", true) == true))
        error(when {
            limited -> appContext.getString(R.string.comments_rate_limited)
            response.code() == 403 -> appContext.getString(R.string.comments_forbidden)
            response.code() >= 500 -> appContext.getString(R.string.comments_unavailable)
            else -> "GitHub HTTP ${response.code()}"
        })
    }

    fun loadComments(appName: String, packageName: String, storeIssueNumber: Int = 0) {
        if (!BuildConfig.COMMUNITY_ENABLED) return
        // فتح الشاشة كيستدعي هاد الدالة أكثر من مرة بنفس المعطيات (أكثر من LaunchedEffect): ما نعاودوش
        // نفس الطلب الثقيل (مسح كل الـ issues + التعليقات + الريأكشنات) ونحرقو حصة GitHub على الفاضي.
        if ("$appName|$packageName" == activeCommentsKey && storeIssueNumber == activeStoreIssueNumber &&
            commentsLoadJob?.isActive == true) return
        val generation = ++commentsGeneration
        activeStoreIssueNumber = storeIssueNumber
        activeReviewIssueNumbers = emptyList()
        val requestKey = "$appName|$packageName"
        activeCommentsKey = requestKey
        // نلغي أي تحميل سابق ما زال يشتغل فـ الخلفية (مثلاً لتطبيق سابق) قبل ما نبدأ هدا.
        commentsLoadJob?.cancel()
        // كنصفيو الحالة المشتركة فـ كل الأحوال، حتى ولو ما قدرناش نجيبو تعليقات هاد التطبيق
        // (مثلاً packageName خاوي فـ الباكند) — باش تعليقات تطبيق سابق ما تبقاش عالقة معروضة
        // غلط على تطبيق آخر (هادا كان هو السبب الحقيقي فـ التسرب اللي كنتي كتشوفو).
        _commentsError.value = null
        _comments.value = emptyList()
        _commentsIssueNumber.value = null
        _commentReactions.value = emptyMap()
        _isLoadingComments.value = false
        if (appName.isBlank() || (packageName.isBlank() && storeIssueNumber <= 0)) {
            _commentsError.value = "Missing verified package identity"
            // بلا اسم حزمة صحيح ما نقدروش نبنيو عنوان الـ issue المطابق (targetTitle)، فكنوقفو هنا
            // بعد ما صفينا الحالة — التطبيق غايبان بلا تعليقات بدل ما يبان بتعليقات تطبيق آخر.
            return
        }
        _isLoadingComments.value = true
        commentsLoadJob = viewModelScope.launch {
            try {
                if (!BuildConfig.STAGING && !tokenStore.hasToken()) {
                    val publicComments = try {
                        withContext(Dispatchers.IO) { CoreFetchGuestReviews.load(packageName) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        if (commentsGeneration == generation) {
                            _commentsError.value = getApplication<Application>().getString(R.string.comments_unavailable)
                        }
                        return@launch
                    }
                    if (commentsGeneration == generation) _comments.value = publicComments
                    return@launch
                }
                val owner = StoreConfig.CENTRAL_REVIEWS_OWNER
                val repo = StoreConfig.CENTRAL_REVIEWS_REPO
                val targetTitle = StoreConfig.reviewIssueTitle(appName, packageName)
                val explicit = if (storeIssueNumber > 0) withContext(Dispatchers.IO) {
                    val response = api.getIssue(owner, repo, storeIssueNumber)
                    if (response.code() == 404 || response.code() == 410) null
                    else {
                        checkReviewResponse(response)
                        response.body()?.takeIf { it.pull_request == null && it.number == storeIssueNumber }
                    }
                } else null
                val matches = if (explicit != null || packageName.isBlank()) emptyList() else withContext(Dispatchers.IO) {
                    if (System.currentTimeMillis() - reviewIndexAt > 120_000L) {
                        reviewIndex = allReviewPages { page -> api.listIssues(owner, repo, state = "all", page = page) }
                        reviewIndexAt = System.currentTimeMillis()
                    }
                    val reviewKeys = CoreFetchReviewIdentity.keys(packageName)
                    reviewIndex.filter { it.pull_request == null && CoreFetchReviewIdentity.matches(it.title, reviewKeys) }
                }
                if (commentsGeneration != generation) return@launch
                val issue = explicit ?: matches.firstOrNull { it.title == targetTitle } ?: matches.minByOrNull { it.number }
                if (issue == null) {
                    _commentsIssueNumber.value = null
                    _comments.value = emptyList()
                    return@launch
                }
                _commentsIssueNumber.value = issue.number
                activeReviewIssueNumbers = if (explicit != null) listOf(issue.number) else matches.map { it.number }
                fetchCommentsAndReactions(owner, repo, issue.number, requestKey, activeReviewIssueNumbers, generation)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                if (commentsGeneration == generation) {
                    _commentsError.value = e.message ?: "تعذر الاتصال بـ GitHub."
                }
            } finally {
                if (commentsGeneration == generation) {
                    _isLoadingComments.value = false
                }
            }
        }
    }


    // requestKey غير null فقط لما تنجي هاد الدالة من loadComments؛ فهاد الحالة كنتحققو
    // أن التطبيق المطلوب مازال هو نفسه المفتوح حالياً قبل ما نكتب فـ الـ StateFlow المشترك.
    // لما تنجي من postComment/editComment (requestKey = null) كنكتبو مباشرة كيفما كانت
    // من قبل، لأن هادوك ديال فعل مباشر ديال المستخدم فـ الشاشة المفتوحة حالياً.
    private suspend fun <T> allReviewPages(fetch: suspend (Int) -> retrofit2.Response<List<T>>): List<T> {
        val result = mutableListOf<T>()
        for (page in 1..100) {
            val response = fetch(page)
            checkReviewResponse(response)
            val items = response.body() ?: error("Empty GitHub response")
            result.addAll(items)
            if (items.size < 100) return result
        }
        error("GitHub pagination limit reached")
    }

    private suspend fun fetchCommentsAndReactions(
        owner: String,
        repo: String,
        issueNumber: Int,
        requestKey: String? = activeCommentsKey,
        issueNumbers: List<Int> = activeReviewIssueNumbers.ifEmpty { listOf(issueNumber) },
        generation: Long = commentsGeneration
    ) {
        val resp = withContext(Dispatchers.IO) { retrofit2.Response.success(issueNumbers.flatMap { number -> allReviewPages { page -> api.listComments(owner, repo, number, page = page) } }.distinctBy { it.id }.sortedBy { it.id }) }
        if (generation != commentsGeneration || (requestKey != null && activeCommentsKey != requestKey)) return
        if (resp.isSuccessful) {
            val visibilityAtRequest = commentVisibilityRevision
            val hidden = if (BuildConfig.STAGING) emptySet() else withContext(Dispatchers.IO) {
                CoreFetchCommentModeration.hiddenIds()
            }
            if (generation != commentsGeneration || (requestKey != null && activeCommentsKey != requestKey)) return
            val effectiveHidden = if (visibilityAtRequest == commentVisibilityRevision) hidden else hidden + recentlyHiddenComments
            val list = resp.body().orEmpty().filterNot { it.id in effectiveHidden }
            _comments.value = list
            // التعليقات وصلات: نوقفو الدوّامة فوراً. قبل كانت كتبقى تدور حتى تنتهي طلبات الريأكشنات
            // (طلب لكل تعليق، بالتسلسل) وكانت التعليقات مخبية طول هاد المدة.
            if (requestKey == null || activeCommentsKey == requestKey) _isLoadingComments.value = false
            val reactionsMap = java.util.concurrent.ConcurrentHashMap<Long, List<GitHubReaction>>()
            val gate = kotlinx.coroutines.sync.Semaphore(4)
            kotlinx.coroutines.coroutineScope {
                list.map { comment ->
                    async(Dispatchers.IO) {
                        gate.withPermit {
                            try {
                                val rResp = api.listCommentReactions(owner, repo, comment.id)
                                if (rResp.isSuccessful) {
                                    reactionsMap[comment.id] = rResp.body() ?: emptyList()
                                }
                            } catch (_: Exception) { }
                            Unit
                        }
                    }
                }.awaitAll()
            }
            if (generation != commentsGeneration || (requestKey != null && activeCommentsKey != requestKey)) return
            _commentReactions.value = reactionsMap.toMap()
        } else {
            if (requestKey == null || activeCommentsKey == requestKey) {
                _commentsError.value = "تعذر تحميل التعليقات (HTTP ${resp.code()})."
            }
        }
    }

    fun postComment(appName: String, packageName: String, body: String) {
        if (!BuildConfig.COMMUNITY_ENABLED) return
        val token = tokenStore.getToken()
        if (token.isNullOrBlank()) {
            _commentsError.value = "يجب تسجيل الدخول أولاً لنشر تعليق."
            return
        }
        if (body.isBlank() || (packageName.isBlank() && _commentsIssueNumber.value == null) || _isLoadingComments.value || _isPostingComment.value || activeCommentsKey != "$appName|$packageName") return
        val postingKey = activeCommentsKey
        val postingIssueHint = activeStoreIssueNumber
        val postingGeneration = commentsGeneration
        val initialIssueNumber = _commentsIssueNumber.value
        _isPostingComment.value = true
        viewModelScope.launch {
            try {
                val username = _githubUsername.value
                val ban = withContext(Dispatchers.IO) { moderationRepository.getUserBan(username) }
                if (ban != null && ban.isActive) {
                    _commentsError.value = if (ban.reason.isNotBlank()) {
                        "تم حظرك من إضافة تعليقات: ${ban.reason}"
                    } else {
                        "تم حظرك من إضافة تعليقات."
                    }
                    _isPostingComment.value = false
                    return@launch
                }

                val owner = StoreConfig.CENTRAL_REVIEWS_OWNER
                val repo = StoreConfig.CENTRAL_REVIEWS_REPO
                if (activeCommentsKey != postingKey) return@launch
                var issueNumber = initialIssueNumber
                if (issueNumber == null) {
                    if (postingIssueHint > 0 || _commentsError.value != null) return@launch
                    val createResp = withContext(Dispatchers.IO) {
                        api.createIssue(
                            bearer(token),
                            owner,
                            repo,
                            CreateIssueRequest(
                                title = StoreConfig.reviewIssueTitle(appName, packageName),
                                body = "هذا الـ issue مخصص لتعليقات ومراجعات مستخدمي متجر ShizuCoreFetch. يُدار تلقائيًا من التطبيق.",
                                labels = listOf(StoreConfig.REVIEW_ISSUE_LABEL)
                            )
                        )
                    }
                    if (!createResp.isSuccessful || createResp.body() == null) {
                        val err = createResp.errorBody()?.string() ?: ""
                        _commentsError.value = "تعذر إنشاء صندوق تعليقات جديد (HTTP ${createResp.code()}): $err"
                        return@launch
                    }
                    issueNumber = createResp.body()!!.number
                    if (activeCommentsKey == postingKey) _commentsIssueNumber.value = issueNumber
                }

                val resp = withContext(Dispatchers.IO) {
                    api.addComment(bearer(token), owner, repo, issueNumber, CreateCommentRequest(body))
                }
                if (resp.isSuccessful) {
                    if (activeCommentsKey == postingKey && commentsGeneration == postingGeneration) loadComments(appName, packageName, postingIssueHint)
                } else {
                    val err = resp.errorBody()?.string() ?: ""
                    _commentsError.value = "تعذر نشر التعليق (HTTP ${resp.code()}): $err"
                }
            } catch (e: Exception) {
                _commentsError.value = e.message ?: "تعذر الاتصال بـ GitHub."
            } finally {
                _isPostingComment.value = false
            }
        }
    }

    fun editComment(commentId: Long, newBody: String) {
        val token = tokenStore.getToken() ?: return
        viewModelScope.launch {
            try {
                val owner = StoreConfig.CENTRAL_REVIEWS_OWNER
                val repo = StoreConfig.CENTRAL_REVIEWS_REPO
                val resp = withContext(Dispatchers.IO) {
                    api.editComment(bearer(token), owner, repo, commentId, CreateCommentRequest(newBody))
                }
                if (resp.isSuccessful) {
                    _commentsIssueNumber.value?.let { fetchCommentsAndReactions(owner, repo, it) }
                } else {
                    _commentsError.value = "تعذر تعديل التعليق (HTTP ${resp.code()})."
                }
            } catch (e: Exception) {
                _commentsError.value = e.message ?: "تعذر الاتصال بـ GitHub."
            }
        }
    }

    fun deleteComment(commentId: Long) {
        val token = tokenStore.getToken() ?: return
        viewModelScope.launch {
            try {
                val owner = StoreConfig.CENTRAL_REVIEWS_OWNER
                val repo = StoreConfig.CENTRAL_REVIEWS_REPO
                val resp = withContext(Dispatchers.IO) { api.deleteComment(bearer(token), owner, repo, commentId) }
                if (resp.isSuccessful) {
                    _comments.value = _comments.value.filterNot { it.id == commentId }
                } else {
                    _commentsError.value = "تعذر حذف التعليق (HTTP ${resp.code()})."
                }
            } catch (e: Exception) {
                _commentsError.value = e.message ?: "تعذر الاتصال بـ GitHub."
            }
        }
    }

    fun toggleCommentReaction(commentId: Long, content: String) {
        val token = tokenStore.getToken() ?: return
        val username = _githubUsername.value
        viewModelScope.launch {
            try {
                val owner = StoreConfig.CENTRAL_REVIEWS_OWNER
                val repo = StoreConfig.CENTRAL_REVIEWS_REPO
                val existing = _commentReactions.value[commentId].orEmpty()
                val mine = existing.firstOrNull { it.content == content && it.user?.login == username }
                if (mine != null) {
                    withContext(Dispatchers.IO) {
                        api.deleteCommentReaction(bearer(token), owner, repo, commentId, mine.id)
                    }
                } else {
                    withContext(Dispatchers.IO) {
                        api.addCommentReaction(bearer(token), owner, repo, commentId, CreateReactionRequest(content))
                    }
                }
                val rResp = withContext(Dispatchers.IO) { api.listCommentReactions(owner, repo, commentId) }
                if (rResp.isSuccessful) {
                    val updated = _commentReactions.value.toMutableMap()
                    updated[commentId] = rResp.body() ?: emptyList()
                    _commentReactions.value = updated
                }
            } catch (e: Exception) {
                _commentsError.value = e.message ?: "تعذر تحديث الريأكشن."
            }
        }
    }

    // ============================================================
    // إدارة التعليقات من نفس الخدمة التي تستعملها لوحة الويب.
    // ============================================================
    data class AdminCommentEntry(val comment: GitHubComment, val appTitle: String, val hidden: Boolean)
    data class AdminBanEntry(val login: String, val reason: String)

    private val _commentPermissions = MutableStateFlow<Set<String>>(emptySet())
    val commentPermissions: StateFlow<Set<String>> = _commentPermissions.asStateFlow()
    private var commentVisibilityRevision = 0L
    private val recentlyHiddenComments = LinkedHashSet<Long>()
    private var moderationPermissionsJob: Job? = null
    private var moderationListJob: Job? = null
    private val _isModerating = MutableStateFlow(false)
    val isModerating: StateFlow<Boolean> = _isModerating.asStateFlow()

    private val _allComments = MutableStateFlow<List<AdminCommentEntry>>(emptyList())
    val allComments: StateFlow<List<AdminCommentEntry>> = _allComments.asStateFlow()
    private val _adminBans = MutableStateFlow<List<AdminBanEntry>>(emptyList())
    val adminBans: StateFlow<List<AdminBanEntry>> = _adminBans.asStateFlow()

    private val _isLoadingAllComments = MutableStateFlow(false)
    val isLoadingAllComments: StateFlow<Boolean> = _isLoadingAllComments.asStateFlow()
    private val _allCommentsError = MutableStateFlow<String?>(null)
    val allCommentsError: StateFlow<String?> = _allCommentsError.asStateFlow()
    private val _bannedUserLogins = MutableStateFlow<Set<String>>(emptySet())
    val bannedUserLogins: StateFlow<Set<String>> = _bannedUserLogins.asStateFlow()
    private var isObservingBannedUsers = false

    fun startObservingBannedUsers() {
        if (!BuildConfig.COMMUNITY_ENABLED) return
        if (isObservingBannedUsers) return
        isObservingBannedUsers = true
        viewModelScope.launch {
            moderationRepository.observeBannedUsers().collect { _bannedUserLogins.value = it }
        }
    }

    fun refreshCommentPermissions() {
        if (!BuildConfig.COMMUNITY_ENABLED) return
        if (moderationPermissionsJob?.isActive == true) return
        val token = tokenStore.getToken()
        if (token.isNullOrBlank() || BuildConfig.STAGING) {
            _commentPermissions.value = emptySet()
            return
        }
        moderationPermissionsJob = viewModelScope.launch {
            val granted = try {
                withContext(Dispatchers.IO) { CoreFetchCommentModeration.permissions(token) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptySet()
            }
            if (tokenStore.getToken() != token) return@launch
            _commentPermissions.value = granted
            if (granted.isEmpty()) {
                _allComments.value = emptyList()
                _adminBans.value = emptyList()
            }
        }
    }

    private suspend fun updateModerationSnapshot(token: String) {
        val data = withContext(Dispatchers.IO) { CoreFetchCommentModeration.comments(token) }
        if (tokenStore.getToken() != token) return
        _allComments.value = data.entries.map { AdminCommentEntry(it.comment, it.appTitle, it.hidden) }
        _adminBans.value = data.bans.map { AdminBanEntry(it.login, it.reason) }
    }

    fun loadAllCentralReviewComments() {
        if (_commentPermissions.value.isEmpty() || moderationListJob?.isActive == true || _isModerating.value) return
        val token = tokenStore.getToken() ?: return
        _isLoadingAllComments.value = true
        _allCommentsError.value = null
        moderationListJob = viewModelScope.launch {
            try {
                updateModerationSnapshot(token)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (tokenStore.getToken() == token) {
                    _allComments.value = emptyList()
                    _adminBans.value = emptyList()
                    _allCommentsError.value = getApplication<Application>().getString(R.string.comments_unavailable)
                    refreshCommentPermissions()
                }
            } finally {
                _isLoadingAllComments.value = false
            }
        }
    }

    fun adminDeleteComment(commentId: Long) = moderateComment("comments.delete", "delete", commentId = commentId)

    fun adminSetCommentHidden(commentId: Long, hidden: Boolean) =
        moderateComment("comments.hide", if (hidden) "hide" else "restore", commentId = commentId)

    fun adminBanUser(login: String, reason: String, durationDays: Int?) =
        moderateComment("users.ban", "ban", login = login, reason = reason, durationDays = durationDays)

    fun adminUnbanUser(login: String) = moderateComment("users.unban", "unban", login = login)

    private fun moderateComment(permission: String, action: String, commentId: Long? = null,
        login: String? = null, reason: String? = null, durationDays: Int? = null) {
        if (permission !in _commentPermissions.value || _isModerating.value ||
            (commentId != null && commentId <= 0) || login?.isBlank() == true) return
        val token = tokenStore.getToken() ?: return
        moderationListJob?.cancel()
        _isModerating.value = true
        _allCommentsError.value = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    CoreFetchCommentModeration.action(token, action, commentId, login, reason, durationDays)
                }
                if (tokenStore.getToken() != token) return@launch
                if (commentId != null && (action == "hide" || action == "delete" || action == "restore")) {
                    commentVisibilityRevision++
                    if (action == "restore") {
                        recentlyHiddenComments.remove(commentId)
                    } else {
                        recentlyHiddenComments.add(commentId)
                        if (recentlyHiddenComments.size > 100) recentlyHiddenComments.remove(recentlyHiddenComments.first())
                    }
                }
                if (commentId != null && (action == "hide" || action == "delete")) {
                    _comments.value = _comments.value.filterNot { it.id == commentId }
                    _commentReactions.value = _commentReactions.value - commentId
                }
                if (commentId != null) {
                    _allComments.value = if (action == "delete") {
                        _allComments.value.filterNot { it.comment.id == commentId }
                    } else {
                        _allComments.value.map {
                            if (it.comment.id == commentId) it.copy(hidden = action == "hide") else it
                        }
                    }
                }
                if (action == "unban" && login != null) {
                    _adminBans.value = _adminBans.value.filterNot { it.login.equals(login, true) }
                }
                try {
                    updateModerationSnapshot(token)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // The action was already accepted; a failed refresh must not report it as failed.
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (tokenStore.getToken() == token) {
                    _allCommentsError.value = getApplication<Application>().getString(R.string.moderation_action_failed)
                    refreshCommentPermissions()
                }
            } finally {
                _isModerating.value = false
            }
        }
    }

    fun adminBanApp(appId: String, reason: String, durationDays: Int?) {
        if (!isCurrentUserAdmin || appId.isBlank()) return
        val admin = _githubUsername.value
        viewModelScope.launch {
            try {
                val app = _allStoreApps.value.firstOrNull { it.appId == appId }
                withContext(Dispatchers.IO) {
                    moderationRepository.banApp(appId, admin, reason, durationDays,
                        name = app?.name.orEmpty(), packageName = app?.packageName.orEmpty())
                }
            } catch (e: Exception) {
                _allCommentsError.value = e.message ?: "تعذر حظر التطبيق."
            }
        }
    }

    fun adminUnbanApp(appId: String) {
        if (!isCurrentUserAdmin || appId.isBlank()) return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { moderationRepository.unbanApp(appId) }
            } catch (e: Exception) {
                _allCommentsError.value = e.message ?: "تعذر إلغاء حظر التطبيق."
            }
        }
    }
    
    fun toggleBookmark(appName: String) {
        val currentSet = _bookmarkedApps.value.toMutableSet()
        if (currentSet.contains(appName)) {
            currentSet.remove(appName)
        } else {
            currentSet.add(appName)
        }
        _bookmarkedApps.value = currentSet
        prefs.edit().putStringSet("bookmarked_apps", currentSet).apply()
    }

    fun isBookmarked(appName: String): Boolean {
        return _bookmarkedApps.value.contains(appName)
    }
}
