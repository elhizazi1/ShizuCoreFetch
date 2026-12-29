package xyz.siwane.shizucorefetch.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.text.font.FontFamily
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import xyz.siwane.shizucorefetch.data.DetailsData
import xyz.siwane.shizucorefetch.data.DetailsReleaseHistory
import xyz.siwane.shizucorefetch.data.DetailsRecommendations
import xyz.siwane.shizucorefetch.data.CatalogReleaseChoice
import androidx.compose.runtime.key
import xyz.siwane.shizucorefetch.data.ManifestPermission
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import kotlin.random.Random
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xyz.siwane.shizucorefetch.R
import xyz.siwane.shizucorefetch.data.CatalogEditionPolicy
import xyz.siwane.shizucorefetch.data.CatalogSourceAction
import xyz.siwane.shizucorefetch.data.InstallUiState
import xyz.siwane.shizucorefetch.data.ReleaseInfo
import xyz.siwane.shizucorefetch.data.StoreDeveloperInfo
import xyz.siwane.shizucorefetch.viewmodel.MainViewModel

private fun DummyApp.recommendationProfile() = DetailsRecommendations.App(
    id = appId,
    packageName = packageName,
    repository = if (repoOwner.isNotBlank() && repoName.isNotBlank()) "$repoOwner/$repoName" else "",
    categories = browseCategories + category,
    topics = topics,
    mode = shizukuKind,
    section = sectionKind
)

private enum class AppDetailsOfflinePhase { NORMAL, TRANSITIONING, OFFLINE }

/**
 * دالة أمان لمنع انهيار التطبيق إذا كتب المطور اسماً بدل الرابط
 */
fun openSafeUrl(context: Context, url: String) {
    if (url.isBlank()) return

    var finalUrl = url.trim()
    if (!finalUrl.startsWith("http://", ignoreCase = true) && 
        !finalUrl.startsWith("https://", ignoreCase = true)) {
        finalUrl = "https://$finalUrl"
    }

    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.invalid_link), Toast.LENGTH_SHORT).show()
    }
}

/**
 * يترجم كود الخطأ الداخلي الراجع من AiDescriptionService إلى رسالة مقروءة ومترجمة
 * للمستخدم عبر strings.xml (بدل تسريب رسائل تقنية خام من Gemini API للواجهة).
 * إلا كان الخطأ "الحصة خلصات" وعند المستخدم مجال يزيد مفاتيح آخرين (مازال ماوصلش
 * لـ 5)، كنزيدو تلميح يقترح عليه يزيد مفتاح بدل ما يبقى غير خطأ جاف.
 */
@Composable
private fun mapAiErrorMessage(code: String, canAddMoreKeys: Boolean = false, genericFallback: Int = R.string.ai_error_generic): String = when (code) {
    "NO_KEY" -> stringResource(id = R.string.ai_error_no_key)
    "INVALID_KEY" -> stringResource(id = R.string.ai_error_invalid_key)
    "QUOTA" -> if (canAddMoreKeys) {
        stringResource(id = R.string.ai_error_quota) + " " + stringResource(id = R.string.ai_error_quota_hint)
    } else {
        stringResource(id = R.string.ai_error_quota)
    }
    "NETWORK" -> stringResource(id = R.string.ai_error_network)
    "NETWORK_DNS", "NETWORK_TLS", "NETWORK_TIMEOUT", "NETWORK_CONNECT" ->
        stringResource(id = R.string.ai_error_network) + " (Gemini: ${code.removePrefix("NETWORK_")})"
    "HTTP_404", "HTTP_410", "SERVER" ->
        stringResource(id = genericFallback) + " (Gemini: ${code.removePrefix("HTTP_")})"
    else -> stringResource(id = genericFallback)
}

/**
 * Chip واحد مشترك بين 3 استعمالات (وصف التطبيق، "ما الجديد"، وكل صف فـ سجل
 * الإصدارات) بدل تكرار نفس Row/background/clickable فكل مكان — أي تعديل بصري
 * مستقبلي كيتبدل مرة وحدة فقط هنا.
 */
@Composable
private fun AiExplainChip(
    label: String,
    isLoading: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (highlighted) 0.18f else 0.10f))
            .clickable(enabled = !isLoading, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/** الشارة الصغيرة "مولّد بالذكاء الاصطناعي" اللي كتظهر فوق أي نص مولّد، مشتركة بين نفس 3 الأماكن. */
@Composable
private fun AiGeneratedBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(id = R.string.ai_description_badge),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** صف الخطأ (رسالة + إعادة محاولة اختيارية) المشترك بعد فشل التوليد، مشترك بين نفس 3 الأماكن. */
@Composable
private fun AiErrorRow(message: String, showRetry: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Text(
            text = message,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f)
        )
        if (showRetry) {
            Text(
                text = stringResource(id = R.string.ai_description_retry),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onRetry)
            )
        }
    }
}

/**
 * صفحة أوفلاين كاملة منفصلة لتفاصيل التطبيق — بنفس الروح البصرية لصفحة
 * StoreOfflineFullState فـ StoreScreen.kt (أيقونة WifiOff + عبارة + إمكانية
 * الرجوع للخلف)، لكن هنا بلا سحب-للتحديث لأن التحديث التلقائي كيوقع فوريًا
 * (LaunchedEffect(isOnline)) بمجرد رجوع الشبكة — ما كاين حتى داعي لسحب يدوي.
 */
@Composable
private fun AppDetailsOfflineFullState(appName: String, onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .padding(8.dp)
                .size(48.dp)
        ) {
            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WifiOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                    modifier = Modifier.size(44.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = appName,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.store_offline_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppDetailsScreen(
    app: DummyApp,
    isBookmarked: Boolean,
    onBookmarkToggle: () -> Unit,
    onBackClick: () -> Unit,
    onAppClick: (DummyApp) -> Unit = {},
    onNavigateToLibrary: () -> Unit = {},
    focusCommentId: Long = 0L,
    mainViewModel: MainViewModel? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // -------- الحالة الموحّدة (مصدر حقيقة وحيد) --------
    // installStates جاي من mainViewModel.installStates، نفس المصدر بالضبط اللي
    // كتقرا منه StoreScreen وLibraryScreen — بلا نسخة محلية خاصة بهاد الشاشة.
    // التحميل/التثبيت الحقيقي كيخدم فـ DownloadInstallManager (scope خاص
    // بالتطبيق كاملة)، فمغادرة هاد الشاشة (رجوع للخلف، أو حتى إغلاق التطبيق)
    // ما كيوقفش العملية الجارية — كتكمل فالخلفية بالضبط كيفما Google Play.
    val installStatesMap by (mainViewModel?.installStates?.collectAsState() ?: remember { mutableStateOf(emptyMap<String, InstallUiState>()) })
    val installUiState = installStatesMap[app.appId] ?: InstallUiState.Install
    val actualInstallStates by (mainViewModel?.settledInstallStates?.collectAsState() ?: remember { mutableStateOf(emptyMap<String, InstallUiState>()) })
    val actualInstallState = actualInstallStates[app.appId] ?: installUiState
    var actionError by remember(app.appId) { mutableStateOf<String?>(null) }
    var savedApk by remember(app.appId) { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()

    // -------- تحقق مباشر من GitHub (زر "تحقق من التحديثات") --------
    val liveReleaseOverrides by (mainViewModel?.liveReleaseOverrides?.collectAsState() ?: remember { mutableStateOf(emptyMap<String, xyz.siwane.shizucorefetch.data.LiveReleaseCheck>()) })
    val checkingLiveUpdateFor by (mainViewModel?.checkingLiveUpdateFor?.collectAsState() ?: remember { mutableStateOf(emptySet<String>()) })
    val liveUpdateCheckErrorMap by (mainViewModel?.liveUpdateCheckError?.collectAsState() ?: remember { mutableStateOf(emptyMap<String, String>()) })
    val isCheckingLiveUpdate = checkingLiveUpdateFor.contains(app.appId)
    val liveUpdateCheckError = liveUpdateCheckErrorMap[app.appId]
    val liveReleaseOverride = liveReleaseOverrides[app.appId]
    val selectedCatalogEdition = mainViewModel?.selectedCatalogEdition(app)
    val effectiveVersionTag = selectedCatalogEdition?.let { it.versionTag.ifBlank { it.versionName } } ?: app.versionTag
    val sourceDestination = remember(app, selectedCatalogEdition) {
        CatalogSourceAction.resolve(selectedCatalogEdition, app.releaseChoices, app.catalogListingSource,
            app.catalogSourceUrl, app.apkUrl, app.packageName, app.repoOwner, app.repoName, app.htmlUrl)
    }

    // نلتقطو أخطاء التحميل/التثبيت الجاية من DownloadInstallManager (اللي كيخدم
    // دابا برا هاد الشاشة) باش نعرضوها هنا بالضبط كيفما قبل.
    LaunchedEffect(app.appId) {
        xyz.siwane.shizucorefetch.apkmanager.DownloadInstallManager.events.collect { event ->
            if (event is xyz.siwane.shizucorefetch.apkmanager.DownloadInstallManager.InstallEvent.Finished && event.appId == app.appId) {
                actionError = if (!event.success) (event.errorMessage ?: context.getString(R.string.store_error_generic)) else null
                if (event.success && event.operation == "download") savedApk = true
            }
        }
    }

    var fullscreenImageIndex by remember { mutableStateOf<Int?>(null) }
    var adUrlToConfirm by remember { mutableStateOf<String?>(null) }
    var showAllComments by remember { mutableStateOf(false) }

    val allStoreApps by (mainViewModel?.allStoreApps?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val bannedAppIds by (mainViewModel?.bannedAppIds?.collectAsState() ?: remember { mutableStateOf(emptySet<String>()) })
    val recommendationSeed = rememberSaveable(app.appId, app.packageName) { Random.nextLong() }
    val recommendationProfile = remember(app) { app.recommendationProfile() }
    val suggestedApps = remember(allStoreApps, bannedAppIds, recommendationSeed, recommendationProfile) {
        val byId = allStoreApps.associateBy(DummyApp::appId)
        DetailsRecommendations.select(
            current = recommendationProfile,
            catalog = byId.values.map(DummyApp::recommendationProfile),
            excludedIds = bannedAppIds,
            seed = recommendationSeed
        ).mapNotNull(byId::get)
    }

    val developerApps = remember(allStoreApps, app) {
        val identity = CatalogSourceAction.developerKey(app.repoOwner, app.repoName, app.catalogSourceUrl, app.htmlUrl)
        if (identity == null) emptyList() else allStoreApps.filter {
            CatalogSourceAction.developerKey(it.repoOwner, it.repoName, it.catalogSourceUrl, it.htmlUrl)
                ?.equals(identity, ignoreCase = true) == true
        }
    }

    val apkAction = mainViewModel?.catalogApkAction(app) ?: xyz.siwane.shizucorefetch.data.CatalogApkPolicy.Action.NONE
    val experimentalDetails = app.sectionKind == "beta" || selectedCatalogEdition?.let(DetailsReleaseHistory::experimental) == true
    val downloadOnly = experimentalDetails || apkAction == xyz.siwane.shizucorefetch.data.CatalogApkPolicy.Action.DOWNLOAD
    val playAction = mainViewModel?.canOpenCatalogPlay(app) == true
    val canGetApk = apkAction != xyz.siwane.shizucorefetch.data.CatalogApkPolicy.Action.NONE || playAction

    fun performInstall() {
        if (!canGetApk) {
            actionError = context.getString(R.string.store_download_failed)
            return
        }
        actionError = null
        val vm = mainViewModel ?: return
        val edition = selectedCatalogEdition
        if (experimentalDetails && edition != null) vm.saveCatalogEdition(app, edition) else vm.installOrUpdateApp(app)
    }

    fun performOpen() {
        val opened = mainViewModel?.openInstalledApp(app) ?: false
        if (!opened) actionError = context.getString(R.string.store_cannot_open)
    }

    fun performUninstall() {
        mainViewModel?.uninstallApp(app)
    }

    val languageCode by (mainViewModel?.languageCode?.collectAsState() ?: remember { mutableStateOf("ar") })
    val publisherLocale = remember(app.publisherDetails, languageCode) {
        DetailsData.locale(app.publisherDetails, languageCode)
    }
    val publisherBase = app.publisherDetails["default"]
    val effectiveWebsite = DetailsData.text(publisherLocale?.app_website, publisherBase?.app_website, app.appWebsite)
    val effectiveDeveloper = DetailsData.text(publisherLocale?.developer_name, publisherBase?.developer_name,
        app.catalogDeveloperProfile?.name, app.catalogDeveloperName, app.repoOwner,
        CatalogSourceAction.gitlabNamespace(app.catalogSourceUrl), CatalogSourceAction.gitlabNamespace(app.htmlUrl))
    val profileInfo = app.catalogDeveloperProfile?.copy(name = effectiveDeveloper)
        ?: effectiveDeveloper.takeIf { it.isNotBlank() }?.let { StoreDeveloperInfo(name = it) }
    val effectiveDevMessage = DetailsData.text(publisherLocale?.developer_message, publisherBase?.developer_message,
        app.developerMessage)
    val effectiveCategory = DetailsData.text(publisherLocale?.category, publisherBase?.category, app.category)
    val detailedLocale = remember(app.publisherDetails, app.fastlaneDescriptions, languageCode) {
        DetailsData.description(app.publisherDetails, app.fastlaneDescriptions, languageCode) { it.detailed_description }
    }
    val effectiveDescription = DetailsData.text(detailedLocale, app.longDescription, app.desc)
    val effectiveDescriptionFormat = if (detailedLocale.isNotBlank()) "auto" else app.descriptionFormat
    val effectiveNotes = DetailsData.text(
        liveReleaseOverride?.takeIf { it.versionTag == effectiveVersionTag }?.releaseNotes,
        publisherLocale?.changelog?.takeIf { effectiveVersionTag == app.versionTag },
        app.releaseNotes.takeIf { effectiveVersionTag == app.versionTag },
        publisherBase?.changelog?.takeIf { effectiveVersionTag == app.versionTag }
    )
    val historyPackage = selectedCatalogEdition?.packageName ?: app.packageName
    val shareUrl = remember(historyPackage) {
        xyz.siwane.shizucorefetch.data.CoreFetchAppLink.shareUrl(historyPackage)
    }
    val historyAnchor = remember(app, selectedCatalogEdition) {
        DetailsReleaseHistory.anchor(app.repoOwner, app.repoName, historyPackage, selectedCatalogEdition, app.releaseChoices)
    }
    var remoteHistory by remember(app.appId, historyAnchor) {
        mutableStateOf(historyAnchor?.let { DetailsReleaseHistory.peek(app.repoOwner, app.repoName, it) })
    }
    var isHistoryLoading by remember(app.appId, historyAnchor) { mutableStateOf(historyAnchor != null && remoteHistory == null) }
    LaunchedEffect(app.appId, historyAnchor) {
        val anchor = historyAnchor ?: return@LaunchedEffect
        isHistoryLoading = true
        try {
            remoteHistory = DetailsReleaseHistory.read(app.repoOwner, app.repoName, anchor)
        } finally {
            isHistoryLoading = false
        }
    }
    val editionChoices = remember(app.releaseChoices) { DetailsReleaseHistory.visibleEditions(app.releaseChoices) }
    val deviceIsTv = remember(context) {
        context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)
    }
    var signerConflicts by remember(app.appId, editionChoices) { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(app.appId, app.releaseChoices, installUiState is InstallUiState.Open, installUiState is InstallUiState.Update) {
        signerConflicts = mainViewModel?.editionSignerConflicts(app.releaseChoices).orEmpty()
    }
    val permissionsEdition = selectedCatalogEdition ?: app.releaseChoices.firstOrNull {
        it.apkUrl.isNotBlank() && it.apkUrl == app.apkUrl
    } ?: app.releaseChoices.singleOrNull()
    val reviewPackageName = app.packageName

    // -------- شرح الوصف بالذكاء الاصطناعي (Gemini، مفتاح شخصي للمستخدم) --------
    // ميزة اختيارية بالكامل، مفعّلة فقط إلا كان عند المستخدم مفتاح محفوظ فالإعدادات.
    // الطلب يقع فقط بضغطة المستخدم (on-demand)، ماشي تلقائياً عند فتح الصفحة، حفاظاً
    // على الحصة (quota) ديالو. النتيجة كتتخزن فكاش محلي (AiDescriptionService) باش
    // ما يتعاودش نفس الطلب فـ كل مرة كيفتح فيها نفس التطبيق بنفس اللغة.
    val hasGeminiKey = remember(app.appId) {
        xyz.siwane.shizucorefetch.data.GeminiKeyStore(context.applicationContext).hasKey()
    }
    val canAddMoreGeminiKeys = remember(app.appId) {
        !xyz.siwane.shizucorefetch.data.GeminiKeyStore(context.applicationContext).hasReachedMax()
    }
    // إلا كان المستخدم مفعّل خيار "لغة النظام" فالإعدادات، الشرح كيتصيفط بلغة
    // الجهاز الحقيقية (realDeviceLanguage — بلا تأثر بلغة واجهة التطبيق، راجع
    // التوثيق فـ AiPreferences.kt) بدل ما يبقى مربوط بلغة واجهة التطبيق
    // المحدودة — مفيدة بزاف للمستخدمين اللي لغتهم غير مدعومة فالتطبيق، أو اللي
    // بدلو لغة التطبيق يدوياً وباغيين الشرح يبقى بلغتهم الحقيقية.
    // بلا remember() هنا عمداً: كنحسبوها فكل recomposition (تكلفتها زهيدة —
    // غير قراءة SharedPreferences) باش التبديل فالإعدادات يتفعل فوراً حتى لو
    // languageCode ديال التطبيق ماتبدلش.
    val aiTargetLanguage = run {
        val prefs = xyz.siwane.shizucorefetch.data.AiPreferences(context.applicationContext)
        if (prefs.useSystemLanguage()) {
            xyz.siwane.shizucorefetch.data.realDeviceLanguage().takeIf { it.isNotBlank() } ?: languageCode
        } else {
            languageCode
        }
    }
    var aiDescriptionState by remember(app.appId, aiTargetLanguage) {
        mutableStateOf<xyz.siwane.shizucorefetch.data.AiDescriptionService.AiResult?>(null)
    }
    var isAiLoading by remember(app.appId, aiTargetLanguage) { mutableStateOf(false) }
    var showAiDescription by remember(app.appId, aiTargetLanguage) { mutableStateOf(false) }

    fun requestAiDescription(forceRefresh: Boolean = false) {
        if (isAiLoading) return
        isAiLoading = true
        coroutineScope.launch {
            val result = xyz.siwane.shizucorefetch.data.AiDescriptionService.generate(
                context = context,
                appId = app.appId,
                appName = app.name,
                developer = effectiveDeveloper,
                category = app.category,
                originalDescription = effectiveDescription,
                languageCode = aiTargetLanguage,
                forceRefresh = forceRefresh
            )
            aiDescriptionState = result
            showAiDescription = result is xyz.siwane.shizucorefetch.data.AiDescriptionService.AiResult.Success
            isAiLoading = false
        }
    }

    val pullRefreshState = rememberPullToRefreshState()
    var isPullRefreshing by remember(app.appId) { mutableStateOf(false) }

    // حالة الاتصال الحقيقية + انتقال متدرج (نفس منطق StoreScreen بالضبط):
    // TRANSITIONING لمدة قصيرة بدل اختفاء المحتوى فجأة، وإلا بقات الشبكة
    // منقطعة، صفحة أوفلاين كاملة منفصلة عوض تفاصيل التطبيق.
    val isOnline by (mainViewModel?.isOnline?.collectAsState() ?: remember { mutableStateOf(true) })
    var offlinePhase by remember { mutableStateOf(AppDetailsOfflinePhase.NORMAL) }
    LaunchedEffect(isOnline) {
        if (isOnline) {
            offlinePhase = AppDetailsOfflinePhase.NORMAL
        } else {
            offlinePhase = AppDetailsOfflinePhase.TRANSITIONING
            delay(8000)
            offlinePhase = if (!isOnline) AppDetailsOfflinePhase.OFFLINE else AppDetailsOfflinePhase.NORMAL
        }
    }

    fun refreshDetails() {
        val vm = mainViewModel ?: return
        if (isPullRefreshing) return
        isPullRefreshing = true
        coroutineScope.launch {
            try {
                vm.refreshStoreApps()
                vm.loadComments(app.name, reviewPackageName)
                if (app.repoOwner.isNotBlank() && app.repoName.isNotBlank()) {
                    vm.observeAppRating(app.repoOwner, app.repoName)
                }
            } finally {
                isPullRefreshing = false
            }
        }
    }

    val metricsApk = selectedCatalogEdition?.apkUrl ?: app.apkUrl
    val metricsTag = selectedCatalogEdition?.versionTag ?: app.versionTag
    val editionCount = selectedCatalogEdition?.apkDownloads
    val reportedApkDownloads = editionCount != null || (app.downloadsReported && metricsApk == app.apkUrl && metricsApk.isNotBlank())
    var publicStats by remember(app.repoOwner, app.repoName, metricsTag, metricsApk) {
        mutableStateOf(xyz.siwane.shizucorefetch.data.CatalogGitHubStats.peek(
            app.repoOwner, app.repoName, metricsTag, metricsApk
        ))
    }
    LaunchedEffect(app.appId, app.repoOwner, app.repoName, metricsTag, metricsApk, app.starsReported, reportedApkDownloads, app.topics.isEmpty()) {
        if (app.repoOwner.isNotBlank() && app.repoName.isNotBlank()) {
            publicStats = xyz.siwane.shizucorefetch.data.CatalogGitHubStats.read(
                app.repoOwner, app.repoName, metricsTag, metricsApk, !app.starsReported, !reportedApkDownloads, app.topics.isEmpty()
            )
        }
    }
    val effectiveStars = if (app.starsReported) app.stars else publicStats.stars?.let { if (it == 0) "0" else formatCompactNumber(it) }
    val effectiveDownloads = editionCount?.let { if (it == 0) "0" else formatCompactNumber(it) }
        ?: if (reportedApkDownloads) app.downloads else publicStats.apkDownloads?.let { if (it == 0) "0" else formatCompactNumber(it) }
    val detailsIcon = DetailsData.text(publisherLocale?.icon_url, publisherBase?.icon_url, app.iconUrl)
    val effectiveBanner = DetailsData.text(publisherLocale?.banner_url, publisherBase?.banner_url,
        app.bannerImageUrl).takeIf { it.isNotBlank() }
    val adsPackage = selectedCatalogEdition?.packageName ?: app.packageName
    var effectiveAds by remember(adsPackage) { mutableStateOf(emptyList<xyz.siwane.shizucorefetch.data.StoreAdItem>()) }
    LaunchedEffect(adsPackage) {
        effectiveAds = withContext(Dispatchers.IO) {
            xyz.siwane.shizucorefetch.data.CoreFetchAds.load(adsPackage)
        }
    }
    val effectiveScreenshots = app.catalogScreenshots

    var formattedDesc by remember(effectiveDescription, effectiveDescriptionFormat) {
        mutableStateOf(if (detailedLocale.isNotBlank()) effectiveDescription.take(1200) else app.desc.ifBlank { effectiveDescription.take(1200) })
    }
    LaunchedEffect(effectiveDescription, effectiveDescriptionFormat) {
        withContext(Dispatchers.Default) {
            val processed = formatAppDescription(effectiveDescription, effectiveDescriptionFormat)
            withContext(Dispatchers.Main) {
                formattedDesc = processed
            }
        }
    }
    
    var showDeveloperProfile by remember { mutableStateOf(false) }

    val isGithubLoggedIn by (mainViewModel?.isGithubLoggedIn?.collectAsState() ?: remember { mutableStateOf(false) })
    val currentUsername by (mainViewModel?.githubUsername?.collectAsState() ?: remember { mutableStateOf("") })
    val currentAvatarUrl by (mainViewModel?.githubAvatarUrl?.collectAsState() ?: remember { mutableStateOf("") })
    val comments by (mainViewModel?.comments?.collectAsState() ?: remember { mutableStateOf(emptyList<xyz.siwane.shizucorefetch.network.GitHubComment>()) })
    // Opened from the moderation panel: make sure the target comment is in the visible part of the list.
    LaunchedEffect(focusCommentId, comments) {
        if (focusCommentId != 0L && comments.takeLast(3).none { it.id == focusCommentId } && comments.any { it.id == focusCommentId }) {
            showAllComments = true
        }
    }
    val isLoadingComments by (mainViewModel?.isLoadingComments?.collectAsState() ?: remember { mutableStateOf(false) })
    val commentsError by (mainViewModel?.commentsError?.collectAsState() ?: remember { mutableStateOf<String?>(null) })
    val isPostingComment by (mainViewModel?.isPostingComment?.collectAsState() ?: remember { mutableStateOf(false) })
    val commentReactions by (mainViewModel?.commentReactions?.collectAsState() ?: remember { mutableStateOf(emptyMap<Long, List<xyz.siwane.shizucorefetch.network.GitHubReaction>>()) })
    val bannedUserLogins by (mainViewModel?.bannedUserLogins?.collectAsState() ?: remember { mutableStateOf(emptySet<String>()) })
    val isAdmin = mainViewModel?.isCurrentUserAdmin == true
    val commentPermissions by (mainViewModel?.commentPermissions?.collectAsState() ?: remember { mutableStateOf(emptySet<String>()) })
    val isModerating by (mainViewModel?.isModerating?.collectAsState() ?: remember { mutableStateOf(false) })
    val moderationError by (mainViewModel?.allCommentsError?.collectAsState() ?: remember { mutableStateOf<String?>(null) })
    var adminCommentToDelete by remember { mutableStateOf<Long?>(null) }
    var commentToBan by remember { mutableStateOf<xyz.siwane.shizucorefetch.network.GitHubComment?>(null) }
    var showBanAppDialog by remember { mutableStateOf(false) }

    val appRating by (mainViewModel?.currentAppRating?.collectAsState() ?: remember { mutableStateOf(xyz.siwane.shizucorefetch.data.AppRatingSummary()) })
    val myRating by (mainViewModel?.myRating?.collectAsState() ?: remember { mutableStateOf<Int?>(null) })
    val isSubmittingRating by (mainViewModel?.isSubmittingRating?.collectAsState() ?: remember { mutableStateOf(false) })
    val ratingError by (mainViewModel?.ratingError?.collectAsState() ?: remember { mutableStateOf<String?>(null) })
    val ratingInstallRequiredMessage = stringResource(R.string.rating_install_required)

    LaunchedEffect(app.repoOwner, app.repoName, reviewPackageName, isGithubLoggedIn) {
        // بلا شرط على packageName لنفس السبب: التصفية غادي توقع فداخل loadComments نفسها.
        mainViewModel?.loadComments(app.name, reviewPackageName)
        if (app.repoOwner.isNotBlank() && app.repoName.isNotBlank()) {
            mainViewModel?.observeAppRating(app.repoOwner, app.repoName)
        }
    }

    LaunchedEffect(isGithubLoggedIn, currentUsername) {
        if (isGithubLoggedIn) mainViewModel?.refreshCommentPermissions()
    }
    LaunchedEffect(commentPermissions) {
        if (commentPermissions.any { it.startsWith("users.") }) {
            mainViewModel?.startObservingBannedUsers()
        }
    }

    val bgColor = MaterialTheme.colorScheme.background

    BackHandler {
        if (showDeveloperProfile) {
            showDeveloperProfile = false
        } else {
            onBackClick()
        }
    }

    if (offlinePhase == AppDetailsOfflinePhase.OFFLINE) {
        // صفحة أوفلاين كاملة منفصلة (بنفس أسلوب StoreScreen بالضبط) — كتبدّل
        // محتوى تفاصيل التطبيق بالكامل ملي الشبكة منقطعة فعليًا، عوض ما يبقى
        // المستخدم واقف قدام سبيلر لا نهائي أو محتوى ناقص/كسور (خصوصًا
        // للتطبيقات المثبتة/المحتاجة تحديث/المحفوظة فالمكتبة بلا كاش سابق).
        AppDetailsOfflineFullState(
            appName = app.name,
            onBackClick = onBackClick,
            modifier = modifier.fillMaxSize().background(bgColor)
        )
        return
    }

    Crossfade(targetState = showDeveloperProfile, label = "developer_profile_transition") { isDevProfile ->
        if (isDevProfile) {
            DeveloperProfileScreen(
                app = app,
                developerInfo = profileInfo,
                devMessage = effectiveDevMessage.takeIf { it.isNotBlank() },
                developerApps = developerApps,
                onBackClick = { showDeveloperProfile = false },
                onAppClick = { clickedApp -> 
                    showDeveloperProfile = false 
                    onAppClick(clickedApp) 
                },
                mainViewModel = mainViewModel,
                modifier = modifier
            )
        } else {
            PullToRefreshBox(
                isRefreshing = isPullRefreshing,
                onRefresh = ::refreshDetails,
                state = pullRefreshState,
                modifier = modifier.fillMaxSize().background(bgColor),
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        state = pullRefreshState,
                        isRefreshing = isPullRefreshing,
                        modifier = Modifier.align(Alignment.TopCenter),
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                        )
                        if (effectiveBanner != null) {
                            CatalogMediaImage(
                                model = effectiveBanner,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.8f)
                                        ),
                                        startY = 100f
                                    )
                                )
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.3f))
                            ) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = Color.White)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                IconButton(
                                    onClick = onBookmarkToggle,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.3f))
                                ) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = stringResource(R.string.access_save_library),
                                        tint = Color.White
                                    )
                                }

                                IconButton(
                                    enabled = shareUrl != null,
                                    onClick = {
                                        shareUrl?.let { url ->
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, url)
                                            }
                                            val chooser = Intent.createChooser(shareIntent, null).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(chooser)
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.3f))
                                ) {
                                    Icon(imageVector = Icons.Default.Share, contentDescription = stringResource(R.string.action_share), tint = Color.White)
                                }

                                if (isAdmin) {
                                    val isAppBanned = bannedAppIds.contains(app.appId)
                                    IconButton(
                                        onClick = {
                                            if (isAppBanned) {
                                                mainViewModel.adminUnbanApp(app.appId)
                                            } else {
                                                showBanAppDialog = true
                                            }
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(if (isAppBanned) MaterialTheme.colorScheme.error.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.3f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = if (isAppBanned) stringResource(R.string.moderation_unban_app) else stringResource(R.string.moderation_ban_app),
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CatalogAppIcon(
                            app = app.copy(iconUrl = detailsIcon),
                            modifier = Modifier
                                .size(80.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                        )
                        
                        Spacer(modifier = Modifier.width(16.dp))
                        
                        Column {
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (effectiveDeveloper.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = effectiveDeveloper,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { showDeveloperProfile = true }
                                        .padding(vertical = 2.dp)
                                )
                            }
                        }
                    }

                    val primaryDevice = selectedCatalogEdition?.let(CatalogEditionPolicy::device)
                    val mainNotice = when {
                        experimentalDetails -> R.string.details_edition_beta_warning
                        editionChoices.isEmpty() && app.sectionKind == "pending" -> R.string.catalog_pending_download_note
                        editionChoices.isEmpty() && !deviceIsTv && primaryDevice == "tv" -> R.string.details_edition_tv_warning
                        editionChoices.isEmpty() && deviceIsTv && primaryDevice == "phone" -> R.string.details_edition_phone_warning
                        editionChoices.isEmpty() && selectedCatalogEdition?.id?.let { it in signerConflicts } == true -> R.string.details_edition_signer_warning
                        else -> null
                    }
                    if (mainNotice != null) {
                        Box(Modifier.padding(horizontal = 24.dp, vertical = 6.dp)) {
                            EditionNotice(mainNotice, warning = true)
                        }
                    }

                    if (actionError != null) {
                        Text(
                            text = actionError ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                        )
                    }

                    val actionAccent = MaterialTheme.colorScheme.primary
                    val showApkTint = downloadOnly && !playAction
                    val apkButtonTint = actionAccent.copy(alpha = 0.16f)
                    val onActionAccent = if (actionAccent.luminance() > 0.179f) Color.Black else Color.White
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isBusy = installUiState is InstallUiState.Downloading || installUiState is InstallUiState.Installing
                        // An app that is installed on the device shows Open/Uninstall, even when this catalog entry can only be
                        // downloaded (Beta, unconfirmed, or a Play listing). The download stays available as a second button below.
                        val actionState = installUiState
                        when (actionState) {
                            is InstallUiState.Open, is InstallUiState.Update -> {
                                val needsUpdate = actionState is InstallUiState.Update
                                OutlinedButton(
                                    onClick = { performUninstall() },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(text = stringResource(id = R.string.action_uninstall), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { if (needsUpdate) performInstall() else performOpen() },
                                    enabled = !isBusy && (!needsUpdate || canGetApk),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            needsUpdate && showApkTint -> apkButtonTint
                                            needsUpdate && !playAction -> MaterialTheme.colorScheme.tertiary
                                            else -> actionAccent
                                        },
                                        contentColor = when {
                                            needsUpdate && showApkTint -> MaterialTheme.colorScheme.onSurface
                                            needsUpdate && !playAction -> MaterialTheme.colorScheme.onTertiary
                                            else -> onActionAccent
                                        }
                                    )
                                ) {
                                    Text(text = stringResource(id = if (!needsUpdate) R.string.action_open else if (playAction) R.string.catalog_open_play else if (downloadOnly) R.string.catalog_download_apk else R.string.action_update), fontWeight = FontWeight.Bold)
                                }
                            }
                            is InstallUiState.Downloading -> {
                                DownloadProgressButton(
                                    progress = actionState.progress,
                                    modifier = Modifier.weight(2f).heightIn(min = 48.dp)
                                )
                            }
                            else -> {
                                Button(
                                    onClick = { performInstall() },
                                    enabled = !isBusy && canGetApk,
                                    modifier = Modifier.weight(2f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (showApkTint) apkButtonTint else actionAccent,
                                        contentColor = if (showApkTint) MaterialTheme.colorScheme.onSurface else onActionAccent
                                    )
                                ) {
                                    val label = when (installUiState) {
                                        is InstallUiState.Downloading -> "..."
                                        is InstallUiState.Installing -> stringResource(R.string.notif_installing)
                                        else -> stringResource(id = if (playAction) R.string.catalog_open_play else if (downloadOnly) R.string.catalog_download_apk else R.string.details_install)
                                    }
                                    Text(text = label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp))
                                }
                            }
                        }

                        sourceDestination?.let { destination ->
                            OutlinedButton(
                                onClick = { openSafeUrl(context, destination.url) },
                                modifier = Modifier.size(48.dp),
                                contentPadding = PaddingValues(0.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                CatalogSourceIcon(
                                    destination.source, stringResource(catalogSourceLabel(destination.source)),
                                    Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (mainViewModel != null &&
                        (actualInstallState == InstallUiState.Update || actualInstallState == InstallUiState.Open) &&
                        installUiState !is InstallUiState.Downloading && installUiState !is InstallUiState.Installing) {
                        UpdateIgnoreMenu(app, mainViewModel, Modifier.padding(horizontal = 24.dp).padding(top = 12.dp),
                            allowVersion = actualInstallState == InstallUiState.Update)
                    }

                    if (installUiState is InstallUiState.Open && canGetApk && (downloadOnly || playAction) &&
                        (app.sectionKind == "beta" || experimentalDetails || playAction)) {
                        TextButton(
                            onClick = { performInstall() },
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Text(stringResource(if (playAction) R.string.catalog_open_play else R.string.catalog_download_apk))
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), modifier = Modifier.padding(horizontal = 24.dp))
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (effectiveStars != null) {
                            AppStatItem(value = effectiveStars, label = stringResource(R.string.catalog_stats_github_stars), icon = Icons.Default.Star, tint = Color(0xFFFFD54F))
                            AppStatDivider()
                        }
                        if (effectiveDownloads != null) {
                            AppStatItem(value = effectiveDownloads, label = stringResource(R.string.catalog_stats_apk_downloads), icon = Icons.Default.Download, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            AppStatDivider()
                        }
                        AppStatItem(value = app.size, label = stringResource(id = R.string.stats_size), icon = Icons.Default.SdStorage, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        AppStatDivider()
                        AppStatItem(value = effectiveCategory, label = stringResource(id = R.string.stats_category), icon = Icons.Default.Category, tint = MaterialTheme.colorScheme.primary)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), modifier = Modifier.padding(horizontal = 24.dp))
                    Spacer(modifier = Modifier.height(24.dp))

                    val topAd = effectiveAds.firstOrNull { it.position == "top" }
                    if (topAd != null && topAd.image_url.isNotBlank()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (topAd.target_url.isNotBlank()) {
                                        adUrlToConfirm = topAd.target_url
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(140.dp)) {
                                CatalogMediaImage(
                                    model = topAd.image_url,
                                    contentDescription = stringResource(R.string.ad_label),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.4f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(stringResource(id = R.string.ad_label), style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                        if (effectiveWebsite.isNotBlank()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                elevation = CardDefaults.cardElevation(0.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable {
                                            openSafeUrl(context, effectiveWebsite)
                                        }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(imageVector = Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(text = stringResource(id = R.string.action_website), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(id = R.string.app_description_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            // Chip واضح بأيقونة + نص (ماشي أيقونة معزولة) باش أي مستخدم
                            // يفهم من أول نظرة أن هادشي "شرح بالذكاء الاصطناعي"، بلا ما
                            // يحتاج يجرب الضغط باش يكتشف وظيفتها. يظهر فقط إلا كان عند
                            // المستخدم مفتاح Gemini محفوظ، وبعدما يخلص تحميل الوصف الأصلي.
                            if (hasGeminiKey) {
                                val aiChipLabel = when {
                                    isAiLoading -> stringResource(id = R.string.ai_generating)
                                    showAiDescription -> stringResource(id = R.string.ai_description_show_original)
                                    else -> stringResource(id = R.string.ai_describe_action)
                                }
                                AiExplainChip(
                                    label = aiChipLabel,
                                    isLoading = isAiLoading,
                                    highlighted = showAiDescription,
                                    onClick = {
                                        if (showAiDescription) {
                                            showAiDescription = false
                                        } else if (aiDescriptionState is xyz.siwane.shizucorefetch.data.AiDescriptionService.AiResult.Success) {
                                            showAiDescription = true
                                        } else {
                                            requestAiDescription()
                                        }
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        val currentAiState = aiDescriptionState
                        if (showAiDescription && currentAiState is xyz.siwane.shizucorefetch.data.AiDescriptionService.AiResult.Success) {
                            Column {
                                AiGeneratedBadge()
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = currentAiState.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 26.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(id = R.string.ai_description_show_original),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { showAiDescription = false }
                                )
                            }
                        } else {
                            Text(
                                text = formattedDesc,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 26.sp
                            )
                        }

                        val errorState = currentAiState as? xyz.siwane.shizucorefetch.data.AiDescriptionService.AiResult.Error
                        if (!showAiDescription && errorState != null && !isAiLoading) {
                            Spacer(modifier = Modifier.height(10.dp))
                            AiErrorRow(
                                message = mapAiErrorMessage(errorState.message, canAddMoreGeminiKeys),
                                showRetry = errorState.message != "NO_KEY",
                                onRetry = { requestAiDescription(forceRefresh = true) }
                            )
                        }

                        val minSdk = permissionsEdition?.minSdkVersion ?: 0
                        val targetSdk = permissionsEdition?.targetSdkVersion ?: 0
                        val license = app.catalogLicense
                        val sourceTypeLabel = when (DetailsData.sourceType(app.catalogSourceType)) {
                            "open_source" -> R.string.details_tech_open_source
                            "source_available" -> R.string.details_tech_source_available
                            "closed_source" -> R.string.details_tech_source_closed
                            "no_source_found" -> R.string.details_tech_source_not_found
                            else -> R.string.details_tech_source_unverified
                        }
                        val reqShizuku = app.requiresShizuku
                        val shizukuKind = app.shizukuKind
                        val shizukuState = xyz.siwane.shizucorefetch.data.CatalogPresentation.badgeState(shizukuKind,
                            app.shizukuVerification)

                        val effectiveTopics = app.topics.ifEmpty { publicStats.topics }
                        if (effectiveTopics.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                stringResource(id = R.string.details_tech_tags),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                effectiveTopics.forEach { topic ->
                                    Text(
                                        topic,
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (minSdk > 0 || targetSdk > 0 || license.isNotBlank() || app.appId.isNotBlank() || reqShizuku || shizukuKind in listOf("primary", "optional", "secondary")) {
                            Spacer(modifier = Modifier.height(24.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                elevation = CardDefaults.cardElevation(0.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (minSdk > 0) {
                                        AppTechInfoRow(icon = Icons.Default.Info, title = stringResource(id = R.string.details_tech_min_sdk), value = DetailsData.androidVersionLabel(minSdk, minimum = true))
                                    }
                                    if (targetSdk > 0) {
                                        AppTechInfoRow(icon = Icons.Default.Settings, title = stringResource(id = R.string.details_tech_target_sdk), value = DetailsData.androidVersionLabel(targetSdk, minimum = false))
                                    }
                                    if (license.isNotBlank()) {
                                        AppTechInfoRow(icon = Icons.AutoMirrored.Filled.Article, title = stringResource(id = R.string.details_tech_license), value = license)
                                    }
                                    if (app.catalogPrice in setOf("free", "iap", "paid")) {
                                        AppTechInfoRow(icon = Icons.Default.Info, title = stringResource(R.string.details_tech_price),
                                            value = stringResource(when (app.catalogPrice) {
                                                "iap" -> R.string.catalog_price_iap
                                                "paid" -> R.string.catalog_price_paid
                                                else -> R.string.catalog_price_free
                                            }))
                                    }
                                    AppTechInfoRow(icon = Icons.Default.Code,
                                        title = stringResource(R.string.details_tech_source_type),
                                        value = stringResource(sourceTypeLabel))
                                    if (app.appId.isNotBlank() && app.sectionKind != "beta") {
                                        AppTechInfoRow(icon = androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_shizuku_dependency), title = stringResource(id = R.string.details_tech_privilege), value = stringResource(shizukuKindLabel(shizukuState)))
                                    }
                                }
                            }
                        }
                    }

                    DetailsPermissionsCard(permissionsEdition, app.releaseChoices, languageCode)

                    DetailsPurchaseCard(app)

                    DetailsVirusTotalCard(app)

                    DetailsReproducibleCard(app)

                    if (effectiveScreenshots.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(32.dp))
                        Text(
                            text = stringResource(id = R.string.app_screenshots),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(effectiveScreenshots) { index, screenshotUrl ->
                                CatalogMediaImage(
                                    model = screenshotUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.FillHeight, 
                                    modifier = Modifier
                                        .height(320.dp)
                                        .wrapContentWidth()
                                        .widthIn(min = 120.dp, max = 300.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                                        .clickable { fullscreenImageIndex = index }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                        Text(text = stringResource(id = R.string.app_rating_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.height(16.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            elevation = CardDefaults.cardElevation(0.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(end = 24.dp)
                                    ) {
                                        Text(
                                            text = String.format("%.1f", appRating.average),
                                            style = MaterialTheme.typography.displayMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row {
                                            for (i in 1..5) {
                                                Icon(
                                                    imageVector = if (i <= appRating.average.toInt() || (i - appRating.average < 1 && i - appRating.average > 0)) Icons.Default.Star else Icons.Default.StarBorder,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFFD54F),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${appRating.count} " + stringResource(id = R.string.app_rating_title),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    
                                    Box(modifier = Modifier.weight(1f)) {
                                        RatingBarsSummary(average = appRating.average, totalCount = appRating.count)
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(20.dp))
                                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                Spacer(modifier = Modifier.height(16.dp))

                                if (!isGithubLoggedIn) {
                                    Text(
                                        text = stringResource(id = R.string.rating_login_warning),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        for (i in 1..5) {
                                            val isSelected = i <= (myRating ?: 0)
                                            Icon(
                                                imageVector = if (isSelected) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = stringResource(R.string.access_star, i),
                                                tint = if (isSelected) Color(0xFFFFD54F) else MaterialTheme.colorScheme.outline,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clickable(enabled = !isSubmittingRating) {
                                                        mainViewModel?.submitRating(app, i, ratingInstallRequiredMessage)
                                                    }
                                                    .padding(4.dp)
                                            )
                                        }
                                    }
                                    if (ratingError != null) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(text = ratingError ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = stringResource(id = R.string.comments_title), 
                                style = MaterialTheme.typography.titleLarge, 
                                fontWeight = FontWeight.Bold, 
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            if (isGithubLoggedIn) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (currentAvatarUrl.isNotEmpty()) {
                                        AsyncImage(
                                            model = currentAvatarUrl,
                                            contentDescription = null,
                                            modifier = Modifier.size(40.dp).clip(CircleShape)
                                        )
                                    } else {
                                        Icon(imageVector = Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    OutlinedTextField(
                                        value = commentText,
                                        onValueChange = { commentText = it },
                                        placeholder = { Text(stringResource(id = R.string.write_comment_hint)) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(24.dp),
                                        trailingIcon = {
                                            IconButton(
                                                enabled = commentText.isNotBlank() && !isPostingComment,
                                                onClick = {
                                                    mainViewModel?.postComment(app.name, reviewPackageName, commentText.trim())
                                                    commentText = ""
                                                }
                                            ) {
                                                Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                        )
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(id = R.string.comments_login_warning),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (moderationError != null && commentPermissions.isNotEmpty()) {
                                Text(text = moderationError.orEmpty(), color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            if (commentsError != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(text = commentsError ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            if (isLoadingComments) {
                                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    ContainedLoadingIndicator(
                                        modifier = Modifier.size(42.dp),
                                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        indicatorColor = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else {
                                val visibleComments = comments
                                if (visibleComments.isEmpty()) {
                                    if (commentsError == null) Text(
                                        text = stringResource(id = R.string.comments_empty),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    val displayComments = if (showAllComments) visibleComments else visibleComments.takeLast(3)
                                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                        displayComments.forEach { comment ->
                                            val bringIntoView = remember(comment.id) { androidx.compose.foundation.relocation.BringIntoViewRequester() }
                                            val isFocused = focusCommentId != 0L && comment.id == focusCommentId
                                            if (isFocused) {
                                                LaunchedEffect(comment.id) {
                                                    delay(350)
                                                    bringIntoView.bringIntoView()
                                                }
                                            }
                                            RealCommentItem(
                                                modifier = Modifier
                                                    .bringIntoViewRequester(bringIntoView)
                                                    .then(
                                                        if (isFocused) Modifier
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                                            .padding(8.dp)
                                                        else Modifier
                                                    ),
                                                comment = comment,
                                                reactions = commentReactions[comment.id].orEmpty(),
                                                currentUsername = currentUsername,
                                                moderationPermissions = if (isModerating) emptySet() else commentPermissions,
                                                isAuthorBanned = bannedUserLogins.contains((comment.user?.login ?: "").lowercase()),
                                                onReplyClick = {
                                                    commentText = "@${comment.user?.login ?: ""} "
                                                },
                                                onReact = { content ->
                                                    mainViewModel?.toggleCommentReaction(comment.id, content)
                                                },
                                                onDelete = {
                                                    mainViewModel?.deleteComment(comment.id)
                                                },
                                                onEdit = { newBody ->
                                                    mainViewModel?.editComment(comment.id, newBody)
                                                },
                                                onAdminDelete = { adminCommentToDelete = comment.id },
                                                onAdminHide = { mainViewModel?.adminSetCommentHidden(comment.id, true) },
                                                onAdminBanAuthor = { commentToBan = comment },
                                                onAdminUnbanAuthor = {
                                                    comment.user?.login?.let { mainViewModel?.adminUnbanUser(it) }
                                                }
                                            )
                                        }
                                        
                                        if (visibleComments.size > 3) {
                                            TextButton(
                                                onClick = { showAllComments = !showAllComments },
                                                modifier = Modifier.align(Alignment.CenterHorizontally)
                                            ) {
                                                Text(
                                                    text = if (showAllComments) stringResource(id = R.string.comments_hide) else stringResource(id = R.string.comments_show_more, visibleComments.size),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                    val bottomAd = effectiveAds.firstOrNull { it.position == "bottom" }
                    if (bottomAd != null && bottomAd.image_url.isNotBlank()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (bottomAd.target_url.isNotBlank()) {
                                        adUrlToConfirm = bottomAd.target_url
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                                CatalogMediaImage(
                                    model = bottomAd.image_url,
                                    contentDescription = stringResource(R.string.ad_label),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                Box(
                                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.4f)).padding(horizontal = 6.dp, vertical = 2.dp)
                                ) { Text(stringResource(id = R.string.ad_label), style = MaterialTheme.typography.labelSmall, color = Color.White) }
                            }
                        }
                    }

                    val devMessage = effectiveDevMessage
                    if (devMessage.isNotBlank()) {
                        Spacer(modifier = Modifier.height(32.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.FormatQuote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(id = R.string.dev_word_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = devMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 22.sp
                                )
                            }
                        }
                    }

                    if (effectiveVersionTag.isNotBlank() || app.releaseChoices.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(32.dp))
                        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(id = R.string.version_history_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (app.releaseChoices.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            if (!isCheckingLiveUpdate) mainViewModel?.checkLiveUpdate(app)
                                        },
                                        enabled = !isCheckingLiveUpdate
                                    ) {
                                        if (isCheckingLiveUpdate) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(id = R.string.refresh),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                            if (liveUpdateCheckError != null) {
                                Text(
                                    text = liveUpdateCheckError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            } else if (liveReleaseOverride != null) {
                                val upToDate = actualInstallState !is InstallUiState.Update && actualInstallState !is InstallUiState.Install
                                Text(
                                    text = if (upToDate) {
                                        stringResource(id = R.string.check_live_update_up_to_date)
                                    } else {
                                        stringResource(id = R.string.check_live_update_found, liveReleaseOverride.versionTag)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))

                            val currentEdition = selectedCatalogEdition ?: app.releaseChoices.firstOrNull {
                                it.apkUrl.isNotBlank() && it.apkUrl == app.apkUrl
                            } ?: app.releaseChoices.singleOrNull()
                            val current = effectiveVersionTag.takeIf { it.isNotBlank() }?.let { tag ->
                                DetailsReleaseHistory.Row(
                                    release = ReleaseInfo(
                                        versionTag = tag,
                                        apkUrl = currentEdition?.apkUrl.orEmpty(),
                                        apkSize = currentEdition?.apkSize ?: app.apkSizeBytes,
                                        releasedAt = app.releasedAt.takeIf {
                                            DetailsReleaseHistory.canonicalTag(tag) ==
                                                DetailsReleaseHistory.canonicalTag(app.versionTag)
                                        }.orEmpty(),
                                        releaseNotes = effectiveNotes
                                    ),
                                    experimental = app.sectionKind == "beta" || currentEdition?.let(DetailsReleaseHistory::experimental) == true
                                )
                            }
                            val allReleases = remember(current, remoteHistory) {
                                DetailsReleaseHistory.merge(current, remoteHistory.orEmpty(), emptyList(), emptyList())
                            }
                            // Do not advertise the lone cached catalog row as the latest GitHub release.
                            val latestPublished = remember(allReleases, historyAnchor, remoteHistory) {
                                if (historyAnchor != null && remoteHistory.isNullOrEmpty()) null
                                else DetailsReleaseHistory.latestPublished(allReleases)
                            }
                            var showAll by remember(app.appId, historyAnchor) { mutableStateOf(false) }
                            val visible = if (showAll) allReleases else allReleases.take(DetailsReleaseHistory.PREVIEW_COUNT)
                            val busy = installUiState is InstallUiState.Downloading || installUiState is InstallUiState.Installing
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                              Column(Modifier.padding(horizontal = 14.dp)) {
                                visible.forEachIndexed { index, row ->
                                    if (index > 0) DetailsRowDivider()
                                    val isCurrent = DetailsReleaseHistory.catalogRow(row, current)
                                    val download: (() -> Unit)? = when {
                                        mainViewModel == null -> null
                                        isCurrent && currentEdition != null && currentEdition.apkUrl.isNotBlank() ->
                                            { { mainViewModel.saveCatalogEdition(app, currentEdition) } }
                                        !isCurrent && historyAnchor != null && row.release.apkUrl.isNotBlank() ->
                                            { { mainViewModel.saveHistoricalApk(app, historyAnchor, row.release.versionTag) } }
                                        else -> null
                                    }
                                    key(row.release.versionTag) {
                                        ReleaseHistoryRow(
                                            release = row.release,
                                            isCurrent = isCurrent,
                                            isLatest = latestPublished == row,
                                            experimental = row.experimental,
                                            app = app,
                                            download = download,
                                            busy = busy,
                                            developerName = effectiveDeveloper,
                                            aiLanguageCode = aiTargetLanguage,
                                            hasGeminiKey = hasGeminiKey,
                                            canAddMoreGeminiKeys = canAddMoreGeminiKeys
                                        )
                                    }
                                }
                                if (isHistoryLoading) {
                                    Text(stringResource(R.string.details_history_loading), Modifier.padding(16.dp),
                                        style = MaterialTheme.typography.bodySmall)
                                } else if (historyAnchor != null && remoteHistory == null) {
                                    EditionNotice(R.string.details_history_unavailable, modifier = Modifier.padding(vertical = 8.dp))
                                }
                                if (allReleases.size > DetailsReleaseHistory.PREVIEW_COUNT) {
                                    DetailsDisclosure(
                                        expanded = showAll,
                                        label = if (showAll) stringResource(R.string.details_history_show_less)
                                            else stringResource(R.string.details_history_show_more, allReleases.size - DetailsReleaseHistory.PREVIEW_COUNT),
                                        onClick = { showAll = !showAll }
                                    )
                                }
                              }
                            }
                        }
                    }

                    if (editionChoices.isNotEmpty()) {
                        Spacer(Modifier.height(24.dp))
                        EditionsDownloadCard(
                            choices = editionChoices,
                            androidTv = deviceIsTv,
                            signerConflicts = signerConflicts,
                            pending = app.sectionKind == "pending",
                            busy = mainViewModel == null || installUiState is InstallUiState.Downloading || installUiState is InstallUiState.Installing,
                            onDownload = { mainViewModel?.saveCatalogEdition(app, it) }
                        )
                    }

                    if (savedApk) TextButton(onClick = onNavigateToLibrary, modifier = Modifier.padding(horizontal = 24.dp)) {
                        Text(stringResource(R.string.action_go_to_library))
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                    if (suggestedApps.isNotEmpty()) {
                        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                            Text(
                                text = stringResource(id = R.string.details_suggested_apps_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                elevation = CardDefaults.cardElevation(0.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    suggestedApps.chunked(3).forEach { rowApps ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            rowApps.forEach { popApp ->
                                                GridAppItem(
                                                    app = popApp,
                                                    mainViewModel = mainViewModel,
                                                    modifier = Modifier.weight(1f).clickable { onAppClick(popApp) }
                                                )
                                            }
                                            repeat(3 - rowApps.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(48.dp))
                }
                

            }
        }
    }

    if (adUrlToConfirm != null) {
        val titleText = stringResource(id = R.string.action_open)
        val descText = stringResource(id = R.string.ad_external_link_desc, adUrlToConfirm ?: "")
        val continueText = stringResource(id = R.string.action_continue)
        val cancelText = stringResource(id = R.string.action_cancel)

        androidx.compose.material3.AlertDialog(
            onDismissRequest = { adUrlToConfirm = null },
            title = { 
                Text(text = titleText, fontWeight = FontWeight.Bold) 
            },
            text = { 
                Text(text = descText) 
            },
            confirmButton = {
                TextButton(onClick = {
                    openSafeUrl(context, adUrlToConfirm ?: "")
                    adUrlToConfirm = null
                }) {
                    Text(text = continueText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { adUrlToConfirm = null }) {
                    Text(text = cancelText)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    adminCommentToDelete?.let { id ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { adminCommentToDelete = null },
            title = { Text(stringResource(R.string.moderation_delete_comment)) },
            text = { Text(stringResource(R.string.moderation_delete_irreversible)) },
            confirmButton = {
                TextButton(onClick = {
                    mainViewModel?.adminDeleteComment(id)
                    adminCommentToDelete = null
                }) { Text(stringResource(R.string.comment_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { adminCommentToDelete = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (commentToBan != null) {
        val targetLogin = commentToBan?.user?.login ?: ""
        BanDurationDialog(
            title = stringResource(R.string.moderation_ban_user, targetLogin),
            subtitle = stringResource(R.string.moderation_ban_user_effect),
            onDismiss = { commentToBan = null },
            onConfirm = { reason, durationDays ->
                if (targetLogin.isNotBlank()) {
                    mainViewModel?.adminBanUser(targetLogin, reason, durationDays)
                }
            }
        )
    }

    if (showBanAppDialog) {
        BanDurationDialog(
            title = stringResource(R.string.moderation_ban_app_named, app.name),
            subtitle = stringResource(R.string.moderation_ban_app_effect),
            onDismiss = { showBanAppDialog = false },
            onConfirm = { reason, durationDays ->
                if (app.appId.isNotBlank()) {
                    mainViewModel?.adminBanApp(app.appId, reason, durationDays)
                }
            }
        )
    }

    if (fullscreenImageIndex != null) {
        val pagerState = rememberPagerState(
            initialPage = fullscreenImageIndex!!,
            pageCount = { effectiveScreenshots.size }
        )

        Dialog(
            onDismissRequest = { fullscreenImageIndex = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = true)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.9f))
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CatalogMediaImage(
                            model = effectiveScreenshots[page],
                            contentDescription = stringResource(R.string.app_screenshots),
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .fillMaxHeight(0.9f)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                // زر الإغلاق
                IconButton(
                    onClick = { fullscreenImageIndex = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 18.dp, end = 18.dp)
                        .size(44.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.access_close),
                        tint = Color.White
                    )
                }

                // زر اليسار
                if (pagerState.currentPage > 0) {
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 16.dp)
                            .size(48.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.access_previous),
                            tint = Color.White
                        )
                    }
                }

                // زر اليمين
                if (pagerState.currentPage < effectiveScreenshots.size - 1) {
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 16.dp)
                            .size(48.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.access_next),
                            tint = Color.White
                        )
                    }
                }
                
                // عداد الصور
                Text(
                    text = "${pagerState.currentPage + 1} / ${effectiveScreenshots.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 32.dp)
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun DeveloperProfileScreen(
    app: DummyApp,
    developerInfo: StoreDeveloperInfo?,
    devMessage: String?,
    developerApps: List<DummyApp>,
    onBackClick: () -> Unit,
    onAppClick: (DummyApp) -> Unit,
    mainViewModel: MainViewModel?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val gitlabProject = CatalogSourceAction.gitlabProject(app.catalogSourceUrl)
        ?: CatalogSourceAction.gitlabProject(app.htmlUrl)
    val githubProject = if (gitlabProject == null) CatalogSourceAction.githubProject(app.repoOwner, app.repoName) else null
    val githubProfile = githubProject?.substringBeforeLast('/')

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(280.dp)
        ) {
            val bannerUrl = developerInfo?.banner_url?.takeIf { it.isNotBlank() } ?: app.bannerImageUrl
            if (bannerUrl.isNotBlank()) {
                CatalogMediaImage(
                    model = bannerUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = painterResource(id = R.mipmap.ic_launcher_round),
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                    contentScale = ContentScale.Crop
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.5f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.3f))
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = Color.White)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = stringResource(id = R.string.dev_profile_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            AsyncImage(
                model = githubProfile?.let { "$it.png" } ?: app.iconUrl.takeIf { it.isNotBlank() },
                contentDescription = stringResource(R.string.dev_profile_title),
                placeholder = painterResource(id = R.mipmap.ic_launcher_round),
                error = painterResource(id = R.mipmap.ic_launcher_round),
                modifier = Modifier
                    .size(100.dp)
                    .align(Alignment.BottomCenter)
                    .clip(CircleShape)
                    .border(4.dp, MaterialTheme.colorScheme.background, CircleShape),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = developerInfo?.name?.takeIf { it.isNotBlank() } ?: app.repoOwner.ifBlank { "Unknown" }, 
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.dev_role_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(id = R.string.dev_bio_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                
                val bioText = devMessage?.takeIf { it.isNotBlank() } ?: stringResource(id = R.string.dev_bio_desc)
                Text(
                    text = bioText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 22.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        val hasContactInfo = developerInfo != null && (developerInfo.email.isNotBlank() || developerInfo.website.isNotBlank() || developerInfo.portfolio.isNotBlank() || developerInfo.donate_url.isNotBlank())
        if (hasContactInfo) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.dev_info_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    if (developerInfo.email.isNotBlank()) {
                        DevInfoRow(
                            icon = Icons.Default.Email, 
                            label = stringResource(id = R.string.dev_email_label), 
                            value = developerInfo.email,
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:${developerInfo.email}")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        )
                    }
                    if (developerInfo.website.isNotBlank()) {
                        DevInfoRow(
                            icon = Icons.Default.Language, 
                            label = stringResource(id = R.string.dev_website_label), 
                            value = developerInfo.website,
                            onClick = {
                                openSafeUrl(context, developerInfo.website)
                            }
                        )
                    }
                    if (developerInfo.portfolio.isNotBlank()) {
                        DevInfoRow(
                            icon = Icons.Default.Work, 
                            label = stringResource(id = R.string.dev_portfolio_label), 
                            value = developerInfo.portfolio,
                            onClick = {
                                openSafeUrl(context, developerInfo.portfolio)
                            }
                        )
                    }
                    if (developerInfo.donate_url.isNotBlank()) {
                        DevInfoRow(
                            icon = Icons.Default.Favorite, 
                            label = stringResource(id = R.string.dev_donate), 
                            value = developerInfo.donate_url,
                            onClick = {
                                openSafeUrl(context, developerInfo.donate_url)
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }

        Text(
            text = stringResource(id = R.string.dev_social_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val socials = developerInfo?.socials ?: emptyMap()
            if (socials.isEmpty()) {
                if (githubProfile != null) SocialIcon(iconResId = R.drawable.ic_github) {
                    openSafeUrl(context, githubProfile)
                }
                else if (gitlabProject != null) SocialIcon(iconResId = R.drawable.ic_gitlab) {
                    openSafeUrl(context, gitlabProject)
                }
            } else {
                socials.forEach { (platform, value) ->
                    val iconRes = when (platform.lowercase()) {
                        "facebook" -> R.drawable.ic_facebook
                        "instagram" -> R.drawable.ic_instagram
                        "x", "twitter" -> R.drawable.ic_x
                        "youtube" -> R.drawable.ic_youtube
                        "github" -> R.drawable.ic_github
                        "telegram" -> R.drawable.ic_telegram
                        else -> null
                    }
                    if (iconRes != null && value.isNotBlank()) {
                        SocialIcon(iconResId = iconRes) {
                            val cleanValue = value.trim()
                            val finalUrl = if (cleanValue.startsWith("http://", ignoreCase = true) || cleanValue.startsWith("https://", ignoreCase = true)) {
                                cleanValue
                            } else {
                                val username = cleanValue.removePrefix("@")
                                when (platform.lowercase()) {
                                    "facebook" -> "https://facebook.com/$username"
                                    "instagram" -> "https://instagram.com/$username"
                                    "x", "twitter" -> "https://x.com/$username"
                                    "youtube" -> "https://youtube.com/@$username"
                                    "github" -> "https://github.com/$username"
                                    "telegram" -> "https://t.me/$username"
                                    else -> "https://$username"
                                }
                            }
                            openSafeUrl(context, finalUrl)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        if (developerApps.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(vertical = 16.dp)) {
                    Text(
                        text = stringResource(id = R.string.dev_apps_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        developerApps.take(6).chunked(3).forEach { rowApps ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                rowApps.forEach { devApp ->
                                    GridAppItem(
                                        app = devApp,
                                        mainViewModel = mainViewModel, 
                                        modifier = Modifier.weight(1f).clickable { onAppClick(devApp) }
                                    )
                                }
                                repeat(3 - rowApps.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(48.dp))
    }
}

@Composable
fun DevInfoRow(icon: ImageVector, label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 8.dp), 
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun SocialIcon(
    iconResId: Int, 
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(
                width = 1.dp, 
                color = if (isDark) Color(0xFFE0E0E0) else Color(0xFF424242), 
                shape = CircleShape
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = iconResId),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
            contentScale = ContentScale.Crop 
        )
    }
}

@Composable
private fun DetailsPermissionsCard(
    primary: CatalogReleaseChoice?,
    choices: List<CatalogReleaseChoice>,
    languageCode: String
) {
    var choiceId by remember(primary?.id, primary?.versionTag, choices) { mutableStateOf<String?>(null) }
    val edition = choices.firstOrNull { it.id == choiceId }
        ?: primary?.let { preferred -> choices.find { it.id == preferred.id } ?: preferred }
        ?: choices.firstOrNull()
    val permissions = edition?.manifestPermissions
    var expanded by remember(primary?.id, primary?.versionTag, choices) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val accent = readablePermissionAccent(colors.primary, colors.surfaceVariant, colors.onSurface)
    Spacer(Modifier.height(24.dp))
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.details_permissions_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            if (choices.size > 1) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val itemMaxWidth = maxWidth * 0.85f
                    val initialIndex = choices.indexOfFirst { it.id == edition?.id }.coerceAtLeast(0)
                    val railState = key(choices) { rememberLazyListState(initialFirstVisibleItemIndex = initialIndex) }
                    HorizontalDivider(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        color = colors.onSurface.copy(alpha = 0.18f)
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        state = railState,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        items(choices, key = { it.id }) { candidate ->
                            val selected = candidate.id == edition?.id
                            val plainLabel = candidate.label.ifBlank {
                                permissionEditionSource(candidate).ifBlank {
                                    candidate.versionName.ifBlank { candidate.versionTag }
                                }
                            }
                            val label = if (plainLabel.isBlank()) stringResource(R.string.details_permissions_choose)
                                else if (choices.any { it.id != candidate.id && it.label == candidate.label }) {
                                    permissionEditionLabel(candidate).ifBlank { plainLabel }
                                } else plainLabel
                            Box(
                                modifier = Modifier.widthIn(max = itemMaxWidth).heightIn(min = 48.dp)
                                    .drawBehind {
                                        if (selected) {
                                            val thickness = 3.dp.toPx()
                                            val baseline = size.height - thickness / 2
                                            drawLine(accent, Offset(0f, baseline), Offset(size.width, baseline), thickness)
                                        }
                                    }
                                    .selectable(selected = selected, role = Role.Tab) {
                                        choiceId = candidate.id
                                        expanded = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.ContentOrLtr),
                                    color = if (selected) accent else colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else if (edition != null) {
                Text(permissionEditionLabel(edition), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (permissions == null) EditionNotice(R.string.details_permissions_unknown)
            else Text(
                stringResource(if (permissions.isEmpty()) R.string.details_permissions_none
                    else R.string.details_permissions_manifest),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            if (!permissions.isNullOrEmpty()) {
                DetailsDisclosure(
                    expanded = expanded,
                    label = if (expanded) stringResource(R.string.details_permissions_hide)
                        else stringResource(R.string.details_permissions_show, permissions.size),
                    onClick = { expanded = !expanded }
                )
                if (expanded) {
                    val context = LocalContext.current
                    val labels = remember(context, languageCode, permissions) {
                        localizedAndroidPermissionLabels(context, languageCode, permissions)
                    }
                    permissions.forEach { permission ->
                        val label = when (permission.name) {
                            "moe.shizuku.manager.permission.API_V23" -> stringResource(R.string.permission_label_shizuku)
                            "com.google.android.providers.gsf.permission.READ_GSERVICES" ->
                                stringResource(R.string.permission_label_google_services)
                            else -> labels[permission.name]
                        }
                        PermissionDeclaration(permission, label)
                    }
                }
            }
        }
    }
}

// Use the exact theme hue when readable, otherwise move it toward the foreground just enough.
private fun readablePermissionAccent(primary: Color, background: Color, foreground: Color): Color {
    val bg = background.luminance()
    for (step in 0..20) {
        val candidate = lerp(primary, foreground, step / 20f)
        val light = candidate.luminance()
        if ((maxOf(bg, light) + 0.05f) / (minOf(bg, light) + 0.05f) >= 4.5f) return candidate
    }
    return foreground
}

private fun permissionEditionSource(choice: CatalogReleaseChoice): String = when (choice.source) {
    "github" -> "GitHub"
    "fdroid" -> "F-Droid"
    "izzy" -> "IzzyOnDroid"
    "gitlab" -> "GitLab"
    "google_play" -> "Google Play"
    else -> choice.source
}

private fun permissionEditionLabel(choice: CatalogReleaseChoice): String =
    listOf(permissionEditionSource(choice), choice.label, choice.versionName.ifBlank { choice.versionTag })
        .filter(String::isNotBlank).distinct().joinToString(" · ")

private fun localizedAndroidPermissionLabels(
    context: Context,
    languageCode: String,
    permissions: List<ManifestPermission>
): Map<String, String> {
    val locale = if (languageCode == "zh") java.util.Locale.SIMPLIFIED_CHINESE
        else java.util.Locale.forLanguageTag(languageCode)
    val resources = runCatching {
        val platform = context.createPackageContext("android", 0)
        val configuration = android.content.res.Configuration(platform.resources.configuration)
        configuration.setLocale(locale)
        platform.createConfigurationContext(configuration).resources
    }.getOrNull() ?: return emptyMap()
    return permissions.mapNotNull { permission ->
        if (!permission.name.startsWith("android.permission.")) return@mapNotNull null
        val label = runCatching {
            val info = context.packageManager.getPermissionInfo(permission.name, 0)
            if (info.packageName != "android" || info.labelRes == 0) null
            else resources.getText(info.labelRes).toString()
        }.getOrNull()?.takeUnless { it.isBlank() || it == permission.name }
        label?.let { permission.name to it }
    }.toMap()
}

@Composable
private fun PermissionDeclaration(permission: ManifestPermission, platformLabel: String?) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        if (!platformLabel.isNullOrBlank()) Text(platformLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Text(permission.name, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.ContentOrLtr))
        if (permission.minSdk > 0 || permission.maxSdk > 0) {
            val range = when {
                permission.minSdk > 0 && permission.maxSdk > 0 ->
                    stringResource(R.string.details_permissions_sdk_range, permission.minSdk, permission.maxSdk)
                permission.minSdk > 0 -> stringResource(R.string.details_permissions_sdk_min, permission.minSdk)
                else -> stringResource(R.string.details_permissions_sdk_max, permission.maxSdk)
            }
            Text(range, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AppStatItem(value: String, label: String, icon: ImageVector, tint: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun AppStatDivider() {
    Box(
        modifier = Modifier
            .height(24.dp)
            .width(1.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    )
}

fun formatDownloadCount(count: Int): String {
    return when {
        count <= 0 -> "-"
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
        count >= 1_000 -> String.format("%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}

@Composable
private fun EditionsDownloadCard(
    choices: List<CatalogReleaseChoice>,
    androidTv: Boolean,
    signerConflicts: Set<String>,
    pending: Boolean,
    busy: Boolean,
    onDownload: (CatalogReleaseChoice) -> Unit
) {
    var expanded by remember(choices) { mutableStateOf(false) }
    val preview = 2
    val visible = if (expanded) choices else choices.take(preview)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.catalog_edition_heading), style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Column(Modifier.padding(horizontal = 14.dp)) {
            Text(stringResource(R.string.details_edition_library_hint), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp, bottom = 5.dp))
            if (pending) EditionNotice(R.string.catalog_pending_download_note, warning = true)
            visible.forEachIndexed { index, edition ->
                if (index > 0) DetailsRowDivider()
                key(edition.id) {
                    val device = CatalogEditionPolicy.device(edition).let { device ->
                        if (device == "unknown" &&
                            Regex("(?:^|[._-])universal(?=[._-]|$)", RegexOption.IGNORE_CASE).containsMatchIn(edition.label))
                            "universal" else device
                    }
                    val source = when (edition.source) {
                        "fdroid" -> "F-Droid"
                        "izzy" -> "IzzyOnDroid"
                        "gitlab" -> "GitLab"
                        "google_play" -> "Google Play"
                        else -> "GitHub"
                    }
                    val deviceLabel = when (device) {
                        "tv" -> stringResource(R.string.catalog_tv_edition)
                        "phone" -> stringResource(R.string.catalog_phone_edition)
                        "universal" -> stringResource(R.string.details_edition_universal)
                        else -> ""
                    }
                    val version = edition.versionName.ifBlank { edition.versionTag }
                    val title = edition.label.takeIf { it.isNotBlank() && edition.apkUrl.isNotBlank() }
                        ?: source
                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, textDirection = TextDirection.ContentOrLtr),
                                    maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                val meta = listOf(source.takeUnless { it == title }.orEmpty(), deviceLabel, version)
                                    .filter(String::isNotBlank).joinToString(" · ")
                                if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            DetailsFileAction(
                                onClick = { onDownload(edition) },
                                enabled = !busy,
                                apk = edition.apkUrl.isNotBlank()
                            )
                        }
                        if (DetailsReleaseHistory.experimental(edition)) EditionNotice(R.string.details_edition_beta_warning, warning = true)
                        if (!androidTv && device == "tv") EditionNotice(R.string.details_edition_tv_warning, warning = true)
                        if (androidTv && device == "phone") EditionNotice(R.string.details_edition_phone_warning, warning = true)
                        if (edition.id in signerConflicts) EditionNotice(R.string.details_edition_signer_warning, warning = true)
                    }
                }
            }
            if (choices.size > preview) {
                DetailsDisclosure(
                    expanded = expanded,
                    label = if (expanded) stringResource(R.string.details_edition_hide)
                        else stringResource(R.string.details_edition_more, choices.size - preview),
                    onClick = { expanded = !expanded }
                )
            }
          }
        }
    }
}

@Composable
private fun DetailsRowDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f))
}

@Composable
private fun DetailsDisclosure(expanded: Boolean, label: String, onClick: () -> Unit) {
    DetailsRowDivider()
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.width(4.dp))
        Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = null, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun DetailsFileAction(onClick: () -> Unit, enabled: Boolean, apk: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.widthIn(max = 120.dp).heightIn(min = 48.dp),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (apk) colors.primary.copy(alpha = 0.16f) else colors.onSurface.copy(alpha = 0.07f),
            contentColor = colors.onSurface
        )
    ) {
        Text(stringResource(if (apk) R.string.catalog_download_apk else R.string.catalog_open_play_short),
            style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
private fun EditionNotice(label: Int, modifier: Modifier = Modifier, warning: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    // The parent app customizes primary but leaves the default M3 tertiary/secondary containers.
    // Derive the warning background from the active accent and use the regular content color.
    val iconBaselineInset = with(LocalDensity.current) { 3.sp.roundToPx() }
    val background = if (warning) colors.primary.copy(alpha = 0.13f).compositeOver(colors.surfaceVariant)
        else Color.Transparent
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp),
        color = background, contentColor = if (warning) colors.onSurface else colors.onSurfaceVariant) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top) {
            Icon(if (warning) Icons.Default.Warning else Icons.Default.Info, contentDescription = null,
                modifier = Modifier.size(18.dp).alignBy { it.measuredHeight - iconBaselineInset })
            Text(stringResource(label), modifier = Modifier.weight(1f).alignByBaseline(),
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ReleaseHistoryRow(
    release: ReleaseInfo,
    isCurrent: Boolean,
    isLatest: Boolean,
    experimental: Boolean,
    app: DummyApp,
    download: (() -> Unit)?,
    busy: Boolean,
    developerName: String = "",
    aiLanguageCode: String = "",
    hasGeminiKey: Boolean = false,
    canAddMoreGeminiKeys: Boolean = false
) {
    val context = LocalContext.current
    var expanded by remember(release.versionTag) { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // -------- شرح ملاحظات هاد الإصدار بالذكاء الاصطناعي --------
    // حالة خاصة بكل صف على حدا (remember(release.versionTag)) — كل صف فسجل
    // الإصدارات مستقل تماماً عن الباقي، بلا تشارك state مع "ما الجديد" أو
    // الوصف. الطلب يوقع فقط بعد ما يوسّع المستخدم الصف (release.releaseNotes
    // ماكيبانش أصلاً قبل التوسيع)، ماشي تلقائياً.
    var aiReleaseState by remember(release.versionTag) {
        mutableStateOf<xyz.siwane.shizucorefetch.data.AiDescriptionService.AiResult?>(null)
    }
    var isAiReleaseLoading by remember(release.versionTag) { mutableStateOf(false) }
    var showAiRelease by remember(release.versionTag) { mutableStateOf(false) }

    fun requestAiReleaseExplanation(forceRefresh: Boolean = false) {
        if (isAiReleaseLoading || release.releaseNotes.isBlank()) return
        isAiReleaseLoading = true
        coroutineScope.launch {
            val result = xyz.siwane.shizucorefetch.data.AiDescriptionService.generateChangelogExplanation(
                context = context,
                appId = app.appId,
                appName = app.name,
                developer = developerName,
                category = app.category,
                versionLabel = release.versionTag,
                changelogText = release.releaseNotes,
                languageCode = aiLanguageCode,
                forceRefresh = forceRefresh
            )
            aiReleaseState = result
            showAiRelease = result is xyz.siwane.shizucorefetch.data.AiDescriptionService.AiResult.Success
            isAiReleaseLoading = false
        }
    }

    val sizeDisplay = when {
        release.apkSize <= 0 -> ""
        release.apkSize >= 1024L * 1024L -> String.format("%.1f MB", release.apkSize / (1024.0 * 1024.0))
        else -> String.format("%.0f KB", release.apkSize / 1024.0)
    }
    val dateDisplay = release.releasedAt.takeIf { it.isNotBlank() }?.split("T")?.firstOrNull() ?: ""

    val hasNotes = release.releaseNotes.isNotBlank()
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier.weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .then(if (hasNotes) Modifier.clickable(role = Role.Button) { expanded = !expanded } else Modifier)
                    .heightIn(min = 48.dp)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
            ) {
                Text(release.versionTag, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, textDirection = TextDirection.ContentOrLtr),
                    fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (isLatest) {
                    Surface(shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                        Text(stringResource(R.string.details_history_latest_published), Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
                val currentLabel = if (isCurrent) stringResource(R.string.details_history_catalog_version) else ""
                val metadata = listOf(currentLabel, dateDisplay, sizeDisplay).filter(String::isNotBlank).joinToString(" · ")
                if (metadata.isNotBlank()) Text(metadata, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (hasNotes) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(if (expanded) R.string.details_history_hide_notes
                            else if (isCurrent) R.string.details_changelog_title else R.string.details_history_show_notes),
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    }
                }
            }
            if (download != null) DetailsFileAction(onClick = download, enabled = !busy)
        }
        if (!isCurrent && download == null) Text(stringResource(R.string.details_history_no_apk),
            Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (experimental && !isCurrent) {
            Spacer(Modifier.height(7.dp))
            EditionNotice(R.string.details_edition_beta_warning, warning = true)
        }
        if (expanded && hasNotes) {
            Spacer(modifier = Modifier.height(8.dp))

            // Chip الذكاء الاصطناعي كيبان غير بعد التوسيع، وغير إلا كان عند
            // المستخدم مفتاح Gemini — بحال باقي أماكن استعمال AiExplainChip.
            if (hasGeminiKey) {
                val aiReleaseChipLabel = when {
                    isAiReleaseLoading -> stringResource(id = R.string.ai_generating)
                    showAiRelease -> stringResource(id = R.string.ai_description_show_original)
                    else -> stringResource(id = R.string.ai_explain_changes_action)
                }
                AiExplainChip(
                    label = aiReleaseChipLabel,
                    isLoading = isAiReleaseLoading,
                    highlighted = showAiRelease,
                    onClick = {
                        if (showAiRelease) {
                            showAiRelease = false
                        } else if (aiReleaseState is xyz.siwane.shizucorefetch.data.AiDescriptionService.AiResult.Success) {
                            showAiRelease = true
                        } else {
                            requestAiReleaseExplanation()
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            val currentAiReleaseState = aiReleaseState
            if (showAiRelease && currentAiReleaseState is xyz.siwane.shizucorefetch.data.AiDescriptionService.AiResult.Success) {
                AiGeneratedBadge()
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = currentAiReleaseState.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = formatAppDescription(release.releaseNotes, "md"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val releaseErrorState = currentAiReleaseState as? xyz.siwane.shizucorefetch.data.AiDescriptionService.AiResult.Error
            if (!showAiRelease && releaseErrorState != null && !isAiReleaseLoading) {
                Spacer(modifier = Modifier.height(8.dp))
                AiErrorRow(
                    message = mapAiErrorMessage(releaseErrorState.message, canAddMoreGeminiKeys, R.string.ai_error_generic_changelog),
                    showRetry = releaseErrorState.message != "NO_KEY",
                    onRetry = { requestAiReleaseExplanation(forceRefresh = true) }
                )
            }
        }
    }
}

@Composable
private fun ModerationMenuItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    androidx.compose.material3.DropdownMenuItem(
        text = { Text(label, color = tint, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp)) },
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
        modifier = Modifier.heightIn(min = 36.dp),
        onClick = onClick
    )
}

/** Shield button shown only to moderators; opens a small menu of the actions they are allowed to use. */
@Composable
private fun ModerationMenu(
    permissions: Set<String>,
    isOwnComment: Boolean,
    canBanAuthor: Boolean,
    isAuthorBanned: Boolean,
    onHide: () -> Unit,
    onDelete: () -> Unit,
    onBan: () -> Unit,
    onUnban: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val showHide = "comments.hide" in permissions
    val showDelete = !isOwnComment && "comments.delete" in permissions
    val showUnban = canBanAuthor && isAuthorBanned && "users.unban" in permissions
    val showBan = canBanAuthor && !isAuthorBanned && "users.ban" in permissions
    if (!showHide && !showDelete && !showUnban && !showBan) return
    Box {
        Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = stringResource(R.string.moderation_menu),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable { expanded = true }
                .padding(6.dp)
        )
        // Menu surface follows the app colour chosen in settings (light tint of primary over surface), not the default purple.
        androidx.compose.material3.DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f).compositeOver(MaterialTheme.colorScheme.surface),
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(14.dp)
        ) {
            val primary = MaterialTheme.colorScheme.primary
            val error = MaterialTheme.colorScheme.error
            if (showHide) ModerationMenuItem(Icons.Default.VisibilityOff, stringResource(R.string.moderation_hide_comment), primary) { expanded = false; onHide() }
            if (showDelete) ModerationMenuItem(Icons.Default.Delete, stringResource(R.string.comment_delete), error) { expanded = false; onDelete() }
            if (showUnban) ModerationMenuItem(Icons.Default.LockOpen, stringResource(R.string.moderation_unban_author), primary) { expanded = false; onUnban() }
            if (showBan) ModerationMenuItem(Icons.Default.Block, stringResource(R.string.moderation_ban_author), error) { expanded = false; onBan() }
        }
    }
}

@Composable
fun RealCommentItem(
    comment: xyz.siwane.shizucorefetch.network.GitHubComment,
    reactions: List<xyz.siwane.shizucorefetch.network.GitHubReaction>,
    currentUsername: String,
    moderationPermissions: Set<String>,
    isAuthorBanned: Boolean,
    onReplyClick: () -> Unit,
    onReact: (String) -> Unit,
    onDelete: () -> Unit,
    onEdit: (String) -> Unit,
    onAdminDelete: () -> Unit,
    onAdminHide: () -> Unit,
    onAdminBanAuthor: () -> Unit,
    onAdminUnbanAuthor: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showReactionPicker by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }
    var editText by remember(comment.body) { mutableStateOf(comment.body) }
    val isOwnComment = comment.user?.login == currentUsername && currentUsername.isNotEmpty()

    val availableReactions = listOf("laugh" to "😄", "+1" to "👍", "-1" to "👎", "hooray" to "🎉", "confused" to "😕", "heart" to "❤️", "rocket" to "🚀", "eyes" to "👀")
    val groupedReactions = comment.corefetch_reactions ?: reactions.groupingBy { it.content }.eachCount()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            val avatarUrl = comment.user?.avatar_url
            if (!avatarUrl.isNullOrEmpty()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp).clip(CircleShape)
                )
            } else {
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Text((comment.user?.login ?: "?").take(1).uppercase(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(comment.user?.login ?: "unknown", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    if (isAuthorBanned) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.comment_hidden_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (moderationPermissions.isNotEmpty() && !isOwnComment) {
                        Spacer(modifier = Modifier.weight(1f))
                        ModerationMenu(
                            permissions = moderationPermissions,
                            isOwnComment = isOwnComment,
                            canBanAuthor = !isOwnComment && !comment.user?.login.isNullOrBlank(),
                            isAuthorBanned = isAuthorBanned,
                            onHide = onAdminHide,
                            onDelete = onAdminDelete,
                            onBan = onAdminBanAuthor,
                            onUnban = onAdminUnbanAuthor
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (isEditing) {
                    androidx.compose.material3.OutlinedTextField(
                        value = editText,
                        onValueChange = { editText = it },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            text = stringResource(id = R.string.comment_save),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                if (editText.isNotBlank() && editText != comment.body) onEdit(editText)
                                isEditing = false
                            }.padding(8.dp)
                        )
                        Text(
                            text = stringResource(id = R.string.comment_cancel),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable {
                                editText = comment.body
                                isEditing = false
                            }.padding(8.dp)
                        )
                    }
                } else {
                    Text(comment.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Default.EmojiEmotions,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showReactionPicker = true }
                                .padding(8.dp)
                                .size(18.dp)
                        )
                        androidx.compose.material3.DropdownMenu(expanded = showReactionPicker, onDismissRequest = { showReactionPicker = false }) {
                            Row(modifier = Modifier.padding(horizontal = 8.dp)) {
                                availableReactions.forEach { (content, emoji) ->
                                    Text(
                                        text = emoji,
                                        modifier = Modifier
                                            .clickable {
                                                onReact(content)
                                                showReactionPicker = false
                                            }
                                            .padding(6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onReplyClick() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.Reply, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(id = R.string.comment_reply),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isOwnComment && !isEditing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isEditing = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(id = R.string.comment_edit),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (isOwnComment && !isEditing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onDelete() }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(id = R.string.comment_delete),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                }

                if (groupedReactions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        groupedReactions.forEach { (content, count) ->
                            val emoji = availableReactions.firstOrNull { it.first == content }?.second ?: content
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable { onReact(content) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(emoji, style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(count.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RatingBarsSummary(average: Double, totalCount: Int) {
    val ratios = when {
        average >= 4.5 -> listOf(0.8f, 0.15f, 0.03f, 0.01f, 0.01f)
        average >= 4.0 -> listOf(0.6f, 0.25f, 0.08f, 0.05f, 0.02f)
        average >= 3.0 -> listOf(0.3f, 0.4f, 0.2f, 0.05f, 0.05f)
        else -> listOf(0.2f, 0.2f, 0.2f, 0.2f, 0.2f)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        (5 downTo 1).forEachIndexed { index, starCount ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
            ) {
                Text(
                    text = "$starCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                LinearProgressIndicator(
                    progress = { ratios[index] },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = Color(0xFFFFD54F),
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                )
            }
        }
    }
}

@Composable
fun AppTechInfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

// ============================================================
// حوار حظر (مستخدم أو تطبيق) — نهائي أو مؤقت (يوم / 7 أيام / 30 يوم) + سبب
// اختياري. عنصر واحد قابل لإعادة الاستعمال بين حظر كاتب تعليق وحظر تطبيق.
// ============================================================
@Composable
fun BanDurationDialog(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onConfirm: (reason: String, durationDays: Int?) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    val durationOptions = listOf(
        stringResource(R.string.moderation_one_day) to 1,
        stringResource(R.string.moderation_days, 7) to 7,
        stringResource(R.string.moderation_days, 30) to 30,
        stringResource(R.string.moderation_permanent) to null
    )
    var selectedIndex by remember { mutableStateOf(durationOptions.lastIndex) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                durationOptions.forEachIndexed { index, (label, _) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedIndex = index }
                            .padding(vertical = 6.dp)
                    ) {
                        androidx.compose.material3.RadioButton(
                            selected = selectedIndex == index,
                            onClick = { selectedIndex = index }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(stringResource(R.string.moderation_reason)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(reason.trim(), durationOptions[selectedIndex].second)
                onDismiss()
            }) {
                Text(text = stringResource(R.string.moderation_confirm), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(id = R.string.action_cancel)) }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
}


/** VirusTotal section: result of the CoreFetch Scanner for this release, or a neutral note when it was not scanned. */
@Composable
private fun DetailsVirusTotalCard(app: DummyApp) {
    val result = rememberVtResult(app)
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var expanded by rememberSaveable(result?.vtUrl) { mutableStateOf(false) }
    Spacer(Modifier.height(24.dp))
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.vt_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            if (result == null) {
                Text(stringResource(R.string.vt_not_scanned), style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant)
            } else {
                val (levelBg, levelInk) = vtLevelColors(result.level)
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(levelBg)
                        .clickable(
                            enabled = result.detections.isNotEmpty(),
                            onClickLabel = stringResource(R.string.vt_toggle_details)
                        ) { expanded = !expanded }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(if (result.flagged == 0) Icons.Default.VerifiedUser else Icons.Default.Shield,
                        contentDescription = null, tint = levelInk, modifier = Modifier.size(22.dp))
                    Column(Modifier.weight(1f)) {
                        Text(vtLevelLabel(result.level), style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold, color = levelInk)
                        Text(stringResource(R.string.vt_engines, result.flagged, result.total),
                            style = MaterialTheme.typography.bodySmall, color = levelInk)
                    }
                    if (result.detections.isNotEmpty()) {
                        Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null, tint = levelInk)
                    }
                }
                AnimatedVisibility(visible = expanded && result.detections.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth()) {
                        result.detections.forEachIndexed { index, detection ->
                            if (index > 0) HorizontalDivider(color = colors.outlineVariant)
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(detection.engine, modifier = Modifier.weight(0.4f),
                                    style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                                Text(detection.name, modifier = Modifier.weight(0.6f),
                                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                                    fontFamily = FontFamily.Monospace, textAlign = TextAlign.End,
                                    color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VtStat(result.malicious, R.string.vt_stat_malicious, Modifier.weight(1f))
                    VtStat(result.suspicious, R.string.vt_stat_suspicious, Modifier.weight(1f))
                    VtStat(result.harmless, R.string.vt_stat_harmless, Modifier.weight(1f))
                    VtStat(result.undetected, R.string.vt_stat_undetected, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (result.scannedAt.length >= 10) stringResource(R.string.vt_scanned_on, result.scannedAt.take(10)) else "",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { openSafeUrl(context, result.vtUrl) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) { Text(stringResource(R.string.vt_open_report)) }
                }
            }
            Text(stringResource(R.string.vt_disclaimer), style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun VtStat(value: Int, label: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.background(colors.surface.copy(alpha = 0.5f), RoundedCornerShape(10.dp)).padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSurface)
        Text(stringResource(label), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}


/** Reproducible-build evidence from an external log or from the developer. Always attributed; CoreFetch never verifies it itself. */
@Composable
private fun DetailsReproducibleCard(app: DummyApp) {
    if (app.reproStatus.isBlank()) return
    val verified = app.reproStatus == "verified"
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val ink = if (isSystemInDarkTheme()) Color(0xFF9BE0B2) else Color(0xFF0B5D2E)
    Spacer(Modifier.height(24.dp))
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.repro_title), style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold, color = colors.onSurface)
            Row(
                Modifier.fillMaxWidth().background(Color(0xFF2E9E5B).copy(alpha = if (isSystemInDarkTheme()) 0.16f else 0.14f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
                Text(
                    if (verified) stringResource(R.string.repro_verified_by, app.reproSource) else stringResource(R.string.repro_declared),
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ink
                )
            }
            Text(stringResource(R.string.repro_explain), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
            if (app.reproUrl.isNotBlank()) {
                OutlinedButton(onClick = { openSafeUrl(context, app.reproUrl) }) { Text(stringResource(R.string.repro_open_proof)) }
            }
            Text(stringResource(if (verified) R.string.repro_note_verified else R.string.repro_note_declared),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

/** Purchase section for paid and in-app-purchase apps. Shows only what the catalog knows; payments happen elsewhere. */
@Composable
private fun DetailsPurchaseCard(app: DummyApp) {
    val paid = app.catalogPrice == "paid"
    if (!paid && app.catalogPrice != "iap") return
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val playUrl = app.releaseChoices.firstOrNull { it.playUrl.isNotBlank() }?.playUrl.orEmpty()
    val siteUrl = app.appWebsite
    Spacer(Modifier.height(24.dp))
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.purchase_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface
            )
            Row(
                Modifier.fillMaxWidth().background(Color(0xFFFFEBC2).copy(alpha = if (isSystemInDarkTheme()) 0.14f else 1f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(if (paid) Icons.Default.AttachMoney else Icons.Default.ShoppingCart, contentDescription = null,
                    tint = if (isSystemInDarkTheme()) Color(0xFFFFD27A) else Color(0xFF6B4500), modifier = Modifier.size(22.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(if (paid) R.string.catalog_price_paid else R.string.catalog_price_iap),
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                        color = if (isSystemInDarkTheme()) Color(0xFFFFD27A) else Color(0xFF6B4500))
                    Text(stringResource(if (paid) R.string.purchase_paid else R.string.purchase_iap),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSystemInDarkTheme()) Color(0xFFFFD27A) else Color(0xFF6B4500))
                }
            }
            if (playUrl.isNotBlank() || siteUrl.isNotBlank()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playUrl.isNotBlank()) {
                        OutlinedButton(onClick = { openSafeUrl(context, playUrl) }) { Text(stringResource(R.string.purchase_open_play)) }
                    }
                    if (siteUrl.isNotBlank()) {
                        OutlinedButton(onClick = { openSafeUrl(context, siteUrl) }) { Text(stringResource(R.string.purchase_open_site)) }
                    }
                }
            }
            Text(stringResource(R.string.purchase_note), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}
