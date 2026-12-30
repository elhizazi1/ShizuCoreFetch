package xyz.siwane.shizucorefetch.ui.screens

import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.Done
import androidx.activity.compose.BackHandler
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import xyz.siwane.shizucorefetch.data.StorefrontMotionPolicy
import xyz.siwane.shizucorefetch.data.StoreHomeSelection
import xyz.siwane.shizucorefetch.data.CatalogBrowseCategories
import xyz.siwane.shizucorefetch.data.CatalogSourceFilters
import xyz.siwane.shizucorefetch.data.CatalogHomeRanking
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Surface
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.text.NumberFormat
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import xyz.siwane.shizucorefetch.R
import xyz.siwane.shizucorefetch.BuildConfig
import xyz.siwane.shizucorefetch.data.CatalogReleaseChoice
import androidx.compose.foundation.layout.requiredSize
import xyz.siwane.shizucorefetch.data.CatalogPresentation
import androidx.compose.ui.text.style.TextDirection
import xyz.siwane.shizucorefetch.data.InstallUiState
import xyz.siwane.shizucorefetch.viewmodel.MainViewModel

// ==========================================
// النماذج والحالات المشتركة
// ==========================================

enum class AppState {
    INSTALL, OPEN, UPDATE
}

// InstallUiState دابا معرّفة مرة وحدة فـ data/InstallModels.kt (مستوردة تحت)،
// باش تكون نفس الحالة مشتركة بين StoreScreen وAppDetailsScreen وLibraryScreen
// بلا تكرار أو احتمال تضارب بين شاشة وأخرى.

// نموذج التنبيه السحابي (Remote Announcement)
data class StoreAnnouncement(
    val id: Int,
    val isVisible: Boolean,
    val type: String,
    val isCompact: Boolean,
    val isOutlined: Boolean,
    val messages: Map<String, String>
)

data class DummyApp(
    val name: String,
    val desc: String,
    val categoryRes: Int, 
    val category: String, 
    val downloads: String,
    val size: String,
    val stars: String,
    val requiresShizuku: Boolean,
    val state: AppState,
    val repoOwner: String = "",
    val repoName: String = "",
    val htmlUrl: String = "",
    val topics: List<String> = emptyList(),
    val reproStatus: String = "",
    val reproSource: String = "",
    val reproUrl: String = "",
    val hasStoreConfig: Boolean = false,
    val starsCount: Int = 0,
    val forksCount: Int = 0,
    val appId: String = "",
    val iconUrl: String = "",
    val bannerImageUrl: String = "",
    val longDescription: String = "",
    val descriptionFormat: String = "txt",
    val packageName: String = "",
    val featuredTier: Int? = null,
    val apkUrl: String = "",
    val apkSizeBytes: Long = 0,
    val versionCode: Long = 0,
    val versionName: String = "",
    val versionTag: String = "",
    val releasedAt: String = "",
    val addedAtMs: Long = 0L,
    val releaseNotes: String = "",
    // previousReleases انتقل لـ AppFullMetadata (appMetadata?.previousReleases) بدل ما يكون هنا
    val downloadsCount: Int = 0,
    val hasAds: Boolean = false,
    val adApproved: Boolean = true,
    val appWebsite: String = "",
    val developerMessage: String = "",
    val shizukuKind: String = "",
    val shizukuVerification: String = "",
    val dataSource: String = "readme",
    val sectionKind: String = "stable",
    val providerKind: String = "",
    val embeddedIconUrl: String = "",
    val catalogScreenshots: List<String> = emptyList(),
    val publisherDetails: Map<String, xyz.siwane.shizucorefetch.data.StoreLocaleOverride> = emptyMap(),
    val starsReported: Boolean = false,
    val downloadsReported: Boolean = false,
    val releaseChoices: List<CatalogReleaseChoice> = emptyList(),
    val browseCategories: Set<String> = emptySet(),
    val fastlaneDescriptions: Map<String, xyz.siwane.shizucorefetch.data.StoreLocaleOverride> = emptyMap(),
    val catalogSourceType: String = "",
    val catalogPrice: String = "",
    val catalogListingSource: String = "",
    val catalogLicense: String = "",
    val catalogDeveloperName: String = "",
    val catalogDeveloperProfile: xyz.siwane.shizucorefetch.data.StoreDeveloperInfo? = null,
    val catalogSourceUrl: String = ""
)

// دالة تنسيق الأرقام (k و M)
fun formatCompactNumber(count: Int): String {
    return when {
        count < 1000 -> count.toString()
        count < 1_000_000 -> String.format(Locale.US, "%.1fk", count / 1000.0).replace(".0k", "k")
        else -> String.format(Locale.US, "%.1fM", count / 1_000_000.0).replace(".0M", "M")
    }
}

fun xyz.siwane.shizucorefetch.data.StoreAppDto.toDummyApp(languageIsArabic: Boolean = false, languageCode: String = if (languageIsArabic) "ar" else "en"): DummyApp {
    val sizeDisplay = when {
        this.apkSize <= 0 -> "-"
        this.apkSize >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", this.apkSize / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.0f KB", this.apkSize / 1024.0)
    }
    
    val downloadsDisplay = if (downloadsReported && downloads == 0) "0" else formatCompactNumber(downloads)
    val starsDisplay = if (starsReported && stars == 0) "0" else formatCompactNumber(stars)
    
    val repositoryPath = repository.ifBlank { this.id.substringAfter(':', this.id).substringBefore('#') }
    val repositoryOwner = repositoryPath.substringBeforeLast('/', "")
    val repositoryName = repositoryPath.substringAfterLast('/')
    val requiresShizuku = this.requiresShizuku 
    val realCategory = CatalogPresentation.category(
        if (languageIsArabic && this.categoryAr.isNotBlank()) this.categoryAr else this.category,
        languageIsArabic
    )
    val realDesc = xyz.siwane.shizucorefetch.data.DetailsData.description(
        publisherDetails, fastlaneDescriptions, languageCode
    ) { it.short_description }.ifBlank {
        if (languageIsArabic && this.descriptionAr.isNotBlank()) this.descriptionAr else this.description
    }
    return DummyApp(
        name = this.name,
        desc = realDesc,
        categoryRes = R.string.cat_utility,
        category = realCategory,
        downloads = downloadsDisplay,
        size = sizeDisplay,
        stars = starsDisplay,
        requiresShizuku = requiresShizuku,
        shizukuKind = CatalogPresentation.kind(this.shizukuKind),
        shizukuVerification = this.shizukuVerification,
        state = AppState.INSTALL,
        repoOwner = repositoryOwner,
        repoName = repositoryName,
        htmlUrl = this.downloadUrl,
        topics = this.topics,
        reproStatus = this.reproStatus, reproSource = this.reproSource, reproUrl = this.reproUrl,
        hasStoreConfig = this.hasJsonStore,
        starsCount = this.stars,
        forksCount = 0,
        appId = this.id,
        iconUrl = this.iconUrl,
        bannerImageUrl = if (languageIsArabic && this.bannerUrlAr.isNotBlank()) this.bannerUrlAr else this.bannerUrl,
        longDescription = this.longDescription,
        descriptionFormat = this.descriptionFormat,
        packageName = this.packageName,
        featuredTier = this.featuredTier,
        apkUrl = this.apkUrl,
        apkSizeBytes = this.apkSize,
        versionCode = this.versionCode,
        versionName = this.versionName,
        versionTag = this.versionTag,
        releasedAt = this.releasedAt,
        addedAtMs = this.added_at ?: 0L,
        releaseNotes = this.releaseNotes,
        downloadsCount = this.downloads,
        hasAds = this.has_ads_flag && this.adApproved,
        adApproved = this.adApproved,
        appWebsite = this.appWebsite,
        developerMessage = if (languageIsArabic && this.developerMessageAr.isNotBlank()) this.developerMessageAr else this.developerMessage,
        dataSource = this.data_source,
        sectionKind = this.sectionKind,
        providerKind = this.providerKind,
        embeddedIconUrl = this.embeddedIconUrl,
        catalogScreenshots = this.catalogScreenshots,
        publisherDetails = this.publisherDetails,
        fastlaneDescriptions = this.fastlaneDescriptions,
        starsReported = this.starsReported,
        downloadsReported = this.downloadsReported,
        releaseChoices = this.releaseChoices,
        browseCategories = CatalogBrowseCategories.classify(name, packageName, repository, category, description,
            apkUrl.substringAfterLast('/')),
        catalogSourceType = this.catalogSourceType,
        catalogPrice = this.catalogPrice,
        catalogListingSource = this.catalogListingSource,
        catalogLicense = this.catalogLicense,
        catalogDeveloperName = this.developer,
        catalogDeveloperProfile = this.catalogDeveloperProfile,
        catalogSourceUrl = this.catalogSourceUrl
    )
}

fun xyz.siwane.shizucorefetch.network.GitHubRepo.toDummyApp(totalDownloads: Int? = null): DummyApp {
    val sizeKb = this.size
    val sizeDisplay = when {
        sizeKb <= 0 -> "-"
        sizeKb >= 1024 -> String.format("%.1f MB", sizeKb / 1024.0)
        else -> "$sizeKb KB"
    }
    val requiresShizuku = this.topics?.any { it.equals("shizuku", ignoreCase = true) } == true
    val isShizuCoreFetch = this.topics?.any { it.equals("shizucorefetch", ignoreCase = true) } == true
    
    val downloadsDisplay = totalDownloads?.let { formatCompactNumber(it) } ?: "-"
    val starsDisplay = formatCompactNumber(this.stargazers_count)

    return DummyApp(
        name = this.name,
        desc = this.description ?: "",
        categoryRes = R.string.cat_utility,
        category = this.language ?: "Utility",
        downloads = downloadsDisplay,
        size = sizeDisplay,
        stars = starsDisplay,
        requiresShizuku = requiresShizuku,
        state = AppState.INSTALL,
        repoOwner = this.owner?.login ?: "",
        repoName = this.name,
        htmlUrl = this.html_url,
        topics = this.topics ?: emptyList(),
        hasStoreConfig = isShizuCoreFetch,
        starsCount = this.stargazers_count,
        forksCount = this.forks_count
    )
}

fun formatAppDescription(raw: String, format: String?): String {
    if (raw.isBlank()) return ""
    val effectiveFormat = if (format.isNullOrBlank() || format == "auto") {
        val looksMarkdown = raw.contains(Regex("^#{1,6}\\s", RegexOption.MULTILINE)) ||
            raw.contains("](") || raw.contains("**") || raw.contains("`") || raw.trimStart().startsWith("- ")
        val looksHtml = raw.contains(Regex("<(p|h[1-6]|strong|b|i|em|br|ul|ol|li|div|span|a)\\b[^>]*>", RegexOption.IGNORE_CASE))
        when {
            looksMarkdown -> "md"
            looksHtml -> "html"
            else -> "md" 
        }
    } else format
    val formatted = when (effectiveFormat.lowercase()) {
        "html" -> raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("<[^>]*>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()
        "md", "markdown" -> raw
            .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
            .replace(Regex("\\*\\*(.*?)\\*\\*"), "$1")
            .replace(Regex("\\*(.*?)\\*"), "$1")
            .replace(Regex("`{1,3}(.*?)`{1,3}"), "$1")
            .replace(Regex("!\\[.*?]\\(.*?\\)"), "")
            .replace(Regex("\\[(.*?)]\\(.*?\\)"), "$1")
            .trim()
        else -> raw.trim()
    }
    return formatted.replace(Regex("</?[a-zA-Z][^<>]*>"), "").trim()
}

// ==========================================
// حالة انقطاع الشبكة (Offline) — انتقال متدرج بدل اختفاء مفاجئ للبطاقات
// ==========================================

/**
 * NORMAL: كلشي عادي (متصل، أو ماكاينش فحص جاري).
 * TRANSITIONING: انقطعت الشبكة توًا — كنعرضو سكيليتون (دومي تكست) بدل ما
 *   البطاقات الحقيقية تختفي فجأة، لمدة محدودة (انظر StoreScreen).
 * OFFLINE: الشبكة بقات منقطعة بعد فترة الانتقال — واجهة أوفلاين كاملة بدل المتجر.
 */
private enum class OfflinePhase { NORMAL, TRANSITIONING, OFFLINE }

private const val LoadingCardsKey = "catalog-loading-cards"
private const val SkeletonGapDp = 14
private const val GridSkeletonCardDp = 180
private const val ListSkeletonCardDp = 117 // 16 dp top/bottom + 56 dp icon + 10 dp gap + 19 dp badges.

private fun loadingCardRows(
    viewportHeightDp: Int,
    cardHeightDp: Int,
    leadingHeightDp: Int,
    maxRows: Int
): Int {
    val space = (viewportHeightDp - leadingHeightDp).coerceAtLeast(1)
    val stride = cardHeightDp + SkeletonGapDp
    // Round up so the last row still reaches the bottom on a tall viewport.
    return ((space + SkeletonGapDp + stride - 1) / stride).coerceIn(1, maxRows)
}

/** Match the selected storefront layout without duplicating live sticky controls. */
@Composable
private fun StoreCardsSkeletonContent(
    layout: CatalogHomeLayout,
    gridColumns: Int,
    showHome: Boolean,
    viewportHeightDp: Int,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val configuration = LocalConfiguration.current
    val featuredWidth = (configuration.screenWidthDp - 54).coerceIn(244, 322).dp
    // Leave room for the verified/topic rows that replace the placeholders on tall screens.
    val railSections = when {
        configuration.screenHeightDp >= 800 -> 3
        configuration.screenHeightDp >= 620 -> 2
        else -> 1
    }
    val headingHeightDp = 18 + SkeletonGapDp
    val providerHeightDp = 17 + 86 + 2 * SkeletonGapDp
    val gridRows = loadingCardRows(
        viewportHeightDp,
        GridSkeletonCardDp,
        headingHeightDp + if (showHome) providerHeightDp else 0,
        maxRows = 12
    )
    val listRows = loadingCardRows(viewportHeightDp, ListSkeletonCardDp, headingHeightDp, maxRows = 18)
    // One animation per loading screen; read it only in draw, not in card composition.
    val phase = rememberInfiniteTransition(label = "catalog-skeleton").animateFloat(
        initialValue = -0.8f, targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(1450, easing = LinearEasing)),
        label = "catalog-skeleton-phase"
    )
    val low = colors.onSurface.copy(alpha = .092f)
    val high = colors.primary.copy(alpha = .16f)
    val tones = remember(low, high) { listOf(low, high, low) }
    fun Modifier.placeholder(radius: Int = 5): Modifier = clip(RoundedCornerShape(radius.dp)).drawBehind {
        val x = size.width * phase.value
        drawRect(Brush.linearGradient(
            colors = tones,
            start = Offset(x, 0f),
            end = Offset(x + size.width * .55f + 1f, size.height * .4f)
        ))
    }

    @Composable
    fun Compact(modifier: Modifier) {
        Column(
            modifier.height(GridSkeletonCardDp.dp).background(colors.surfaceVariant, RoundedCornerShape(18.dp)).padding(9.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.width(34.dp).height(18.dp).placeholder())
                Box(Modifier.width(34.dp).height(18.dp).placeholder())
            }
            Box(Modifier.size(62.dp).placeholder(14))
            Box(Modifier.fillMaxWidth(.76f).height(13.dp).placeholder())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.weight(1f).height(18.dp).placeholder())
                Box(Modifier.weight(1f).height(18.dp).placeholder())
            }
        }
    }

    @Composable
    fun SectionHeading(titleWidth: Int = 124) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(Modifier.width(titleWidth.dp).height(18.dp).placeholder())
            Box(Modifier.width(55.dp).height(16.dp).placeholder())
        }
    }

    Column(
        modifier.fillMaxWidth().padding(bottom = SkeletonGapDp.dp),
        verticalArrangement = Arrangement.spacedBy(SkeletonGapDp.dp)
    ) {
        if (showHome && layout == CatalogHomeLayout.RAILS) {
            Box(Modifier.padding(horizontal = 16.dp).width(142.dp).height(17.dp).placeholder())
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp), userScrollEnabled = false
            ) {
                items(2) {
                    Row(
                        Modifier.width(featuredWidth).height(167.dp)
                            .background(colors.surfaceVariant, RoundedCornerShape(20.dp)).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Box(Modifier.fillMaxWidth(.74f).height(18.dp).placeholder())
                            Box(Modifier.fillMaxWidth(.92f).height(12.dp).placeholder())
                            Box(Modifier.fillMaxWidth(.85f).height(12.dp).placeholder())
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.size(92.dp).placeholder(16))
                    }
                }
            }
        }
        if (showHome && layout != CatalogHomeLayout.LIST) {
            Box(Modifier.padding(horizontal = 16.dp).width(125.dp).height(17.dp).placeholder())
            Row(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(86.dp)
                    .background(colors.surfaceVariant, RoundedCornerShape(15.dp)).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(Modifier.size(49.dp).placeholder(12))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.fillMaxWidth(.65f).height(15.dp).placeholder())
                    Box(Modifier.fillMaxWidth(.85f).height(13.dp).placeholder())
                    Box(Modifier.fillMaxWidth(.50f).height(11.dp).placeholder())
                }
                Box(Modifier.width(72.dp).height(33.dp).placeholder(17))
            }
        }
        if (layout != CatalogHomeLayout.RAILS) SectionHeading()
        when (layout) {
            CatalogHomeLayout.RAILS -> repeat(railSections) { shelf ->
                SectionHeading(when (shelf) {
                    0 -> 124
                    1 -> 156
                    else -> 109
                })
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), userScrollEnabled = false
                ) { items(4) { Compact(Modifier.width(136.dp)) } }
            }
            CatalogHomeLayout.GRID -> repeat(gridRows) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) { repeat(gridColumns) { Compact(Modifier.weight(1f)) } }
            }
            CatalogHomeLayout.LIST -> repeat(listRows) {
                Column(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth()
                        .background(colors.surfaceVariant, RoundedCornerShape(20.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(56.dp).placeholder(14))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.fillMaxWidth(.72f).height(16.dp).placeholder())
                            Box(Modifier.fillMaxWidth(.93f).height(12.dp).placeholder())
                            Box(Modifier.fillMaxWidth(.68f).height(12.dp).placeholder())
                        }
                        Box(Modifier.width(76.dp).height(34.dp).placeholder(17))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.width(42.dp).height(19.dp).placeholder())
                        Box(Modifier.width(70.dp).height(19.dp).placeholder())
                        Box(Modifier.width(51.dp).height(19.dp).placeholder())
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreSkeletonFullState(
    layout: CatalogHomeLayout,
    gridColumns: Int,
    showHome: Boolean,
    modifier: Modifier = Modifier
) {
    val fallbackViewport = LocalConfiguration.current.screenHeightDp
    BoxWithConstraints(modifier) {
        val viewport = if (maxHeight.value.isFinite()) maxHeight.value.toInt() else fallbackViewport
        StoreCardsSkeletonContent(layout, gridColumns, showHome, viewport, Modifier.fillMaxSize())
    }
}

@Composable
private fun StoreOfflineFullState(modifier: Modifier = Modifier) {
    // LazyColumn (بدل Box ثابت) عمداً: باش يبقى المحتوى "قابل للسحب" ويوصل
    // السحب من فوق لـ nestedScroll ديال pullRefreshState فـ StoreScreen — Box
    // ثابت بلا محتوى قابل للتمرير ما كان كيوصّل حركة السحب للتحديث (Pull-to-
    // refresh) للأعلى، فكانت واجهة الأوفلاين ما تقدرش تتحدّث بالسحب.
    LazyColumn(modifier = modifier) {
        item {
            Box(
                modifier = Modifier.fillParentMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        // أيقونة WiFi Off: انقطاع الاتصال الحقيقي بشبكة الجهاز (offline) —
                        // مختلفة عن أيقونة Cloud المستعملة فحالة loadError (تعذر الوصول
                        // للسيرفر/Cloudflare Worker رغم وجود اتصال بالإنترنت).
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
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
    }
}

// ==========================================
// مكون وميض التحميل الاحترافي (Shimmer Effect)
// ==========================================

fun Modifier.shimmerEffect(): Modifier = composed {
    val isDark = isSystemInDarkTheme()
    val shimmerColor1 = if (isDark) Color(0xFF2C2C2C) else Color(0xFFE0E0E0)
    val shimmerColor2 = if (isDark) Color(0xFF3A3A3A) else Color(0xFFF5F5F5)
    
    val transition = rememberInfiniteTransition(label = "shimmer")
    val startOffsetX by transition.animateFloat(
        initialValue = -1000f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val brush = Brush.linearGradient(
        colors = listOf(shimmerColor1, shimmerColor2, shimmerColor1),
        start = Offset(startOffsetX, 0f),
        end = Offset(startOffsetX + 500f, 1000f)
    )

    background(brush)
}

// ==========================================
// مكونات واجهة المتجر الأساسية
// ==========================================

private enum class CatalogHomeLayout(val label: Int, val icon: ImageVector) {
    RAILS(R.string.catalog_layout_rails, Icons.Default.ViewCarousel),
    GRID(R.string.catalog_layout_grid, Icons.Default.GridView),
    LIST(R.string.catalog_layout_list, Icons.Default.ViewList)
}

private fun isVerifiedStableCard(app: DummyApp): Boolean =
    app.hasStoreConfig && app.sectionKind == "stable" &&
        CatalogPresentation.badgeState(app.shizukuKind, app.shizukuVerification) in setOf("primary", "optional", "secondary")

private fun isVerifiedBetaCard(app: DummyApp): Boolean =
    app.hasStoreConfig && app.sectionKind == "beta" &&
        app.releaseChoices.any { it.channel == "beta" && it.apkUrl.isNotBlank() && it.signerSha256.isNotEmpty() }

private fun verifiedProjectIdentity(app: DummyApp): Pair<String, String> =
    "${app.repoOwner}/${app.repoName}".lowercase(Locale.ROOT) to app.packageName

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun StoreScreen(
    modifier: Modifier = Modifier,
    mainViewModel: MainViewModel? = null,
    featuredApps: List<DummyApp> = emptyList(),
    apps: List<DummyApp> = emptyList(),
    isLoading: Boolean = false,
    loadError: String? = null,
    selectedCategory: String? = null,
    availableCategories: List<String> = emptyList(),
    isShizukuGranted: Boolean = false,
    isSilentInstallEnabled: Boolean = true,
    isSearchActive: Boolean = false,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onCategorySelect: (String?) -> Unit = {},
    onRetry: () -> Unit = {},
    onRefresh: suspend () -> Boolean = { false },
    isScreenActive: Boolean = true,
    onAppClick: (DummyApp) -> Unit
) {
    val context = LocalContext.current
    val filterScope = rememberCoroutineScope()

    // جلب لغة التطبيق لضمان التحديث الفوري
    val languageCode by (mainViewModel?.languageCode?.collectAsState() ?: remember { mutableStateOf("en") })

    // حالة الشبكة الحقيقية + انتقال متدرج بدل اختفاء مفاجئ للبطاقات: عند
    // الانقطاع كنعرضو سكيليتون لمدة قصيرة (بدل فراغ فجأة)، وإلا بقات الشبكة
    // منقطعة بعد هاد المدة، كنعرضو واجهة أوفلاين كاملة عوض المتجر.
    val isOnline by (mainViewModel?.isOnline?.collectAsState() ?: remember { mutableStateOf(true) })
    var offlinePhase by remember { mutableStateOf(OfflinePhase.NORMAL) }
    LaunchedEffect(isOnline) {
        if (isOnline) {
            offlinePhase = OfflinePhase.NORMAL
        } else {
            offlinePhase = OfflinePhase.TRANSITIONING
            delay(8000)
            offlinePhase = if (!isOnline) OfflinePhase.OFFLINE else OfflinePhase.NORMAL
        }
    }
    
    val layoutPrefs = remember(context) { context.getSharedPreferences("catalog_home", Context.MODE_PRIVATE) }
    var layoutName by rememberSaveable {
        mutableStateOf(layoutPrefs.getString("layout", CatalogHomeLayout.RAILS.name) ?: CatalogHomeLayout.RAILS.name)
    }
    val layout = CatalogHomeLayout.entries.firstOrNull { it.name == layoutName } ?: CatalogHomeLayout.RAILS
    val gridColumns = when {
        LocalConfiguration.current.screenWidthDp >= 900 -> 5
        LocalConfiguration.current.screenWidthDp >= 650 -> 4
        LocalConfiguration.current.screenWidthDp >= 400 -> 3
        else -> 2
    }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun closeSearch() {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        searchOpen = false
    }
    fun dismissSearch() {
        closeSearch()
        onSearchQueryChange("")
        if (searchQuery.isNotEmpty()) filterScope.launch { listState.scrollToItem(0) }
    }
    var selectedFilter by rememberSaveable { mutableStateOf("default") }
    var selectedRanking by rememberSaveable { mutableStateOf("") }
    var selectedStore by rememberSaveable { mutableStateOf("") }
    var selectedPrice by rememberSaveable { mutableStateOf("") }
    var openSourceOnly by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = isScreenActive && (searchOpen || filtersOpen || selectedCategory != null ||
        selectedFilter != "default" || selectedRanking.isNotEmpty() || searchQuery.isNotBlank() || selectedStore.isNotEmpty() || selectedPrice.isNotEmpty() || openSourceOnly)) {
        when {
            searchOpen || searchQuery.isNotBlank() -> {
                dismissSearch()
                return@BackHandler
            }
            filtersOpen -> filtersOpen = false
            selectedRanking.isNotEmpty() -> selectedRanking = ""
            selectedCategory != null -> onCategorySelect(null)
            selectedStore.isNotEmpty() || selectedPrice.isNotEmpty() || openSourceOnly -> {
                selectedStore = ""
                selectedPrice = ""
                openSourceOnly = false
            }
            else -> selectedFilter = "default"
        }
        filterScope.launch { listState.scrollToItem(0) }
    }
    val inventory by (mainViewModel?.allStoreApps?.collectAsState() ?: remember(apps) { mutableStateOf(apps) })
    // A stable project count is based on the whole grouped Worker inventory, not
    // the ordinary preview bucket (whose verified cards have their own shelf).
    val stableCatalogCount = remember(inventory) { inventory.count { it.sectionKind == "stable" } }

    val hasDownloadMetrics = remember(inventory) { inventory.any { it.downloadsReported } }
    val hasStarMetrics = remember(inventory) { inventory.any { it.starsReported } }
    val restoredRanking = selectedFilter.takeIf { it == "top_rated" || it == "top_downloads" }
    val requestedRanking = restoredRanking ?: selectedRanking
    val effectiveRanking = when (requestedRanking) {
        "top_rated" -> requestedRanking.takeIf { hasStarMetrics }.orEmpty()
        "top_downloads" -> requestedRanking.takeIf { hasDownloadMetrics }.orEmpty()
        else -> ""
    }
    val effectiveFilter = when {
        restoredRanking != null -> "default"
        selectedFilter == "trusted" -> "verified"
        else -> selectedFilter
    }
    LaunchedEffect(selectedFilter, inventory.isNotEmpty()) {
        if (inventory.isNotEmpty() && effectiveFilter != selectedFilter) {
            if (restoredRanking != null) selectedRanking = restoredRanking
            selectedFilter = effectiveFilter
        }
    }
    val showHome = !isSearchActive && selectedCategory == null && effectiveFilter == "default" &&
        selectedStore.isEmpty() && selectedPrice.isEmpty() && !openSourceOnly && effectiveRanking.isEmpty()
    val roles = remember { setOf("primary", "optional", "secondary", "unclassified") }
    var showInfoDialog by remember { mutableStateOf(false) } 
    
    var announcement by remember { mutableStateOf<StoreAnnouncement?>(null) }
    var isAnnouncementVisible by remember { mutableStateOf(false) }

    // جلب التنبيه السحابي بذكاء وتجاوز الكاش
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            try {
                val client = OkHttpClient()
                val timestamp = System.currentTimeMillis()
                val filename = if (BuildConfig.FOSS_EDITION) "announcement-foss.json" else "announcement.json"
                val targetUrl = "https://raw.githubusercontent.com/elhizazi1/ShizuCoreFetch/refs/heads/main/$filename?t=$timestamp"
                
                val request = Request.Builder()
                    .url(targetUrl)
                    .cacheControl(okhttp3.CacheControl.FORCE_NETWORK) 
                    .build()
                    
                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    val jsonStr = response.body?.string()
                    if (!jsonStr.isNullOrBlank()) {
                        val rootObj = JSONObject(jsonStr)
                        val announcementsArray = rootObj.optJSONArray("announcements")
                        
                        if (announcementsArray != null) {
                            for (i in 0 until announcementsArray.length()) {
                                val annJson = announcementsArray.optJSONObject(i) ?: continue
                                
                                if (annJson.optBoolean("visible", false)) {
                                    val supportedLangs = listOf("en", "ar", "fr", "es", "pt", "tr", "cs", "ja", "hi", "ru", "zh", "de", "it")
                                    val messagesMap = mutableMapOf<String, String>()
                                    
                                    supportedLangs.forEach { lang ->
                                        messagesMap[lang] = annJson.optString(lang, "")
                                    }
                                    
                                    val fetchedAnn = StoreAnnouncement(
                                        id = annJson.optInt("id", 0),
                                        isVisible = true,
                                        type = annJson.optString("type", "info"),
                                        isCompact = annJson.optBoolean("is_compact", false),
                                        isOutlined = annJson.optBoolean("is_outlined", false),
                                        messages = messagesMap
                                    )
                                    
                                    withContext(Dispatchers.Main) {
                                        announcement = fetchedAnn
                                        val prefs = context.getSharedPreferences("ShizuCoreFetchPrefs", Context.MODE_PRIVATE)
                                        val dismissedId = prefs.getInt("dismissed_announcement_id", -1)
                                        isAnnouncementVisible = (dismissedId != fetchedAnn.id)
                                    }
                                    break 
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                // الصمت في حالة الخطأ
            }
        }
    }

    // The input is already filtered by category/search in MainViewModel. Changing
    // presentation never resets those filters or the locally chosen dependency.
    val candidates = remember(apps, isSearchActive) {
        apps.filter { it.sectionKind != "provider" || isSearchActive }
    }
    val providerApps = remember(apps) {
        apps.filter { it.sectionKind == "provider" }.sortedWith(
            compareBy<DummyApp> { it.providerKind != "official" }
                .thenBy { it.name.lowercase(Locale.ROOT) }
        )
    }
    val verifiedFeatured = remember(featuredApps, candidates) {
        val preferred = featuredApps.filter { it.hasStoreConfig && it.sectionKind == "stable" }
        val stableVerified = (preferred + candidates.filter { it.hasStoreConfig && it.sectionKind == "stable" })
            .distinctBy { it.appId }
        StorefrontMotionPolicy.featured(stableVerified, { it.name }, { it.packageName },
            { "${it.repoOwner}/${it.repoName}".takeUnless { repo -> repo == "/" }.orEmpty() }, { it.bannerImageUrl })
    }
    val filteredSources = remember(candidates, selectedStore, selectedPrice, openSourceOnly) {
        if (selectedStore.isEmpty() && selectedPrice.isEmpty() && !openSourceOnly) candidates
        else candidates.filter { app ->
            CatalogSourceFilters.matches(app.catalogSourceType, app.releaseChoices,
                app.catalogListingSource, selectedStore, openSourceOnly) &&
                (selectedPrice.isEmpty() || app.catalogPrice == selectedPrice)
        }
    }
    val latestStableApps = remember(filteredSources) {
        CatalogHomeRanking.latestStable(filteredSources, { it.sectionKind == "stable" }, DummyApp::addedAtMs)
    }
    val processedApps = remember(filteredSources, latestStableApps, effectiveFilter, effectiveRanking) {
        val candidates = filteredSources
        val filtered = when (effectiveFilter) {
            in roles -> candidates.filter {
                CatalogPresentation.matchesDependencyFilter(it.sectionKind, it.shizukuKind, it.shizukuVerification, effectiveFilter)
            }
            "pending" -> candidates.filter { it.sectionKind == "pending" ||
                (it.sectionKind != "beta" && CatalogPresentation.badgeState(it.shizukuKind, it.shizukuVerification) == "pending") }
            "beta" -> candidates.filter { it.sectionKind == "beta" }
            "stable" -> candidates.filter { it.sectionKind == "stable" }
            "updated" -> candidates.sortedByDescending { it.releasedAt }
            "newest" -> latestStableApps
            "verified", "trusted" -> StoreHomeSelection.verifiedShelf(
                candidates.filter(::isVerifiedStableCard),
                candidates.filter(::isVerifiedBetaCard),
                ::verifiedProjectIdentity
            )
            else -> candidates
        }
        when (effectiveRanking) {
            "top_rated" -> CatalogHomeRanking.byReportedCount(filtered) { if (it.starsReported) it.starsCount else null }
            "top_downloads" -> CatalogHomeRanking.byReportedCount(filtered) { if (it.downloadsReported) it.downloadsCount else null }
            else -> filtered
        }
    }
    data class HomeBucket(val kind: String, val label: Int, val apps: List<DummyApp>, val category: String? = null)
    val homeGroups = remember(processedApps, effectiveFilter, effectiveRanking) {
        val orderedGroup = when {
            effectiveRanking == "top_rated" -> "rank-stars" to R.string.section_stars
            effectiveRanking == "top_downloads" -> "rank-downloads" to R.string.filter_top_downloads
            effectiveFilter == "newest" -> "newest" to R.string.filter_newest
            else -> null
        }
        if (orderedGroup != null) {
            return@remember if (processedApps.isEmpty()) emptyList()
            else listOf(HomeBucket(orderedGroup.first, orderedGroup.second, processedApps))
        }
        val groups = processedApps.groupBy { row ->
            when {
                effectiveFilter == "verified" && isVerifiedBetaCard(row) -> "verified"
                row.sectionKind == "beta" -> "beta"
                effectiveFilter == "stable" && row.sectionKind == "stable" -> "stable"
                row.sectionKind == "pending" || CatalogPresentation.badgeState(row.shizukuKind, row.shizukuVerification) == "pending" -> "pending"
                CatalogPresentation.badgeState(row.shizukuKind, row.shizukuVerification) == "unclassified" && row.sectionKind != "provider" -> "unclassified"
                effectiveFilter != "stable" && isVerifiedStableCard(row) -> "verified"
                else -> "stable"
            }
        }
        listOf(
            "stable" to R.string.catalog_section_stable,
            "verified" to R.string.catalog_section_verified,
            "unclassified" to R.string.shizuku_unclassified,
            "pending" to R.string.catalog_section_pending,
            "beta" to R.string.catalog_section_beta
        ).mapNotNull { (kind, label) ->
            val cards = if (kind == "verified" && effectiveFilter == "default") {
                StoreHomeSelection.verifiedShelf(
                    groups[kind].orEmpty(), groups["beta"].orEmpty().filter(::isVerifiedBetaCard), ::verifiedProjectIdentity
                )
            } else groups[kind].orEmpty()
            cards.takeIf { it.isNotEmpty() }?.let { items ->
                val ordered = if (kind == "verified" && effectiveFilter in setOf("default", "verified"))
                    StoreHomeSelection.prioritizeVerifiedPublisher(items, ::isVerifiedBetaCard) { it.repoOwner }
                else items
                HomeBucket(kind, label, ordered)
            }
        }
    }
    val categoryGroups = remember(showHome, candidates) {
        if (!showHome) emptyList()
        else CatalogBrowseCategories.sections(
            candidates.sortedBy { it.sectionKind != "stable" },
            id = { it.appId }, tags = { it.browseCategories }
        ).map { (category, items) -> HomeBucket("topic-$category", browseCategoryLabel(category), items, category) }
    }
    val displayGroups = if (showHome) {
        listOfNotNull(latestStableApps.takeIf { it.isNotEmpty() }?.let {
            HomeBucket("newest", R.string.filter_newest, it)
        }) + homeGroups.filter { it.kind in setOf("stable", "verified") } +
            categoryGroups +
            homeGroups.filterNot { it.kind in setOf("stable", "verified") }
    } else homeGroups
    fun openCategory(category: String?) {
        onCategorySelect(category)
        filterScope.launch { listState.scrollToItem(0) }
    }
    fun selectFilter(id: String) {
        selectedFilter = if (selectedFilter == id || id == "all") "default" else id
        filterScope.launch { listState.scrollToItem(0) }
    }

    fun openGroup(group: HomeBucket) {
        val category = group.category
        if (category == null) selectFilter(group.kind) else openCategory(category)
    }

    val pullRefreshState = rememberPullToRefreshState()
    val refreshErrors = remember { SnackbarHostState() }
    val refreshFailedMessage = stringResource(R.string.catalog_refresh_failed)
    val refreshLabel = stringResource(R.string.catalog_refreshing)
    var refreshing by remember { mutableStateOf(false) }
    fun refreshCatalog() {
        if (refreshing || !isScreenActive) return
        refreshing = true
        filterScope.launch {
            val succeeded = try {
                onRefresh()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            } finally {
                refreshing = false
            }
            if (!succeeded) refreshErrors.showSnackbar(refreshFailedMessage)
        }
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = ::refreshCatalog,
        state = pullRefreshState,
        modifier = modifier.fillMaxSize(),
        indicator = {
            if (!searchOpen) PullToRefreshDefaults.LoadingIndicator(
                state = pullRefreshState,
                isRefreshing = refreshing,
                modifier = Modifier.align(Alignment.TopCenter).semantics {
                    if (refreshing) contentDescription = refreshLabel
                },
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                color = MaterialTheme.colorScheme.primary
            )
        }
    ) {
        when (if (apps.isEmpty()) offlinePhase else OfflinePhase.NORMAL) {
            OfflinePhase.OFFLINE -> StoreOfflineFullState(modifier = Modifier.fillMaxSize())
            OfflinePhase.TRANSITIONING -> StoreSkeletonFullState(layout, gridColumns, showHome, modifier = Modifier.fillMaxSize())
            OfflinePhase.NORMAL ->
        // listState محقونة من الأعلى (MainScreen) ماشي rememberLazyListState()
        // محلية هنا — هادشي هو سبب رجوع السكرول لفوق عند فتح تفاصيل تطبيق والرجوع:
        // StoreScreen كان كيخرج من composition بالكامل (Crossfade/التبديل الشرطي)،
        // فأي remember محلي هنا كان كيتصفّى ويترجع للصفر. دابا الحالة معاشة فمستوى
        // MainScreen اللي ماكيخرجش من composition، فكتبقى محفوظة.
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            
            stickyHeader(key = "catalog-controls") {
                CatalogBrowseControls(
                    layout = layout,
                    expanded = filtersOpen,
                    selectedFilter = effectiveFilter,
                    selectedRanking = effectiveRanking,
                    onRankingSelect = { ranking ->
                        selectedRanking = if (effectiveRanking == ranking) "" else ranking
                        filterScope.launch { listState.scrollToItem(0) }
                    },
                    hasDownloadMetrics = hasDownloadMetrics,
                    hasStarMetrics = hasStarMetrics,
                    selectedCategory = selectedCategory,
                    selectedStore = selectedStore,
                    selectedPrice = selectedPrice,
                    onPriceSelect = { price ->
                        selectedPrice = if (selectedPrice == price) "" else price
                        filterScope.launch { listState.scrollToItem(0) }
                    },
                    openSourceOnly = openSourceOnly,
                    onStoreSelect = { store ->
                        selectedStore = if (selectedStore == store) "" else store
                        filterScope.launch { listState.scrollToItem(0) }
                    },
                    onOpenSourceToggle = {
                        openSourceOnly = !openSourceOnly
                        filterScope.launch { listState.scrollToItem(0) }
                    },
                    searchOpen = searchOpen,
                    searchQuery = searchQuery,
                    onSearchOpen = {
                        searchOpen = true
                        filterScope.launch { listState.scrollToItem(0) }
                    },
                    onSearchClose = ::closeSearch,
                    onSearchDismiss = ::dismissSearch,
                    onSearchQueryChange = onSearchQueryChange,
                    categories = availableCategories,
                    onExpandedChange = { filtersOpen = !filtersOpen },
                    onLayoutChange = { selected ->
                        if (selected != layout) {
                            layoutName = selected.name
                            layoutPrefs.edit().putString("layout", selected.name).apply()
                            filterScope.launch { listState.scrollToItem(0) }
                        }
                    },
                    onFilterSelect = ::selectFilter,
                    onCategorySelect = ::openCategory
                )
            }

            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // التنبيه السحابي الديناميكي (Dynamic Live Announcement) بتخصيص الواجهة
                    AnimatedVisibility(
                        visible = isAnnouncementVisible,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        announcement?.let { ann ->
                            val currentMessage = ann.messages[languageCode]?.takeIf { it.isNotBlank() } ?: ann.messages["en"] ?: ""
                            
                            if (currentMessage.isNotBlank()) {
                                // تحديد الألوان والأيقونات ديناميكياً بناءً على نوع الرسالة
                                val (bgColor, contentColor, icon) = when (ann.type.lowercase()) {
                                    "error" -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Icons.Default.Warning)
                                    "warning" -> Triple(Color(0xFFFFF0C2), Color(0xFFB8860B), Icons.Default.Warning)
                                    "success" -> Triple(Color(0xFFD4EDDA), Color(0xFF155724), Icons.Default.Done)
                                    "update" -> Triple(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Icons.Default.Campaign)
                                    else -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Icons.Default.Info)
                                }

                                val shape = if (ann.isCompact) RoundedCornerShape(50) else RoundedCornerShape(16.dp)
                                val cardBorder = if (ann.isOutlined) BorderStroke(1.5.dp, contentColor.copy(alpha = 0.8f)) else null
                                val cardBgColor = if (ann.isOutlined) Color.Transparent else bgColor

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = if (ann.isCompact) 24.dp else 16.dp,
                                            vertical = 8.dp
                                        ),
                                    shape = shape,
                                    colors = CardDefaults.cardColors(containerColor = cardBgColor),
                                    border = cardBorder,
                                    elevation = CardDefaults.cardElevation(0.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                horizontal = if (ann.isCompact) 20.dp else 16.dp,
                                                vertical = if (ann.isCompact) 12.dp else 16.dp
                                            ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = contentColor,
                                            modifier = Modifier.size(if (ann.isCompact) 24.dp else 28.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = currentMessage,
                                            style = if (ann.isCompact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                                            color = contentColor,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                isAnnouncementVisible = false
                                                context.getSharedPreferences("ShizuCoreFetchPrefs", Context.MODE_PRIVATE)
                                                    .edit()
                                                    .putInt("dismissed_announcement_id", ann.id)
                                                    .apply()
                                            },
                                            modifier = Modifier.size(24.dp),
                                            colors = IconButtonDefaults.iconButtonColors(contentColor = contentColor)
                                        ) {
                                            Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(R.string.access_close), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading && apps.isEmpty()) {
                item(key = LoadingCardsKey) {
                    val density = LocalDensity.current
                    val fallbackViewport = LocalConfiguration.current.screenHeightDp
                    val viewportHeight by remember(listState, density, fallbackViewport) {
                        derivedStateOf {
                            val info = listState.layoutInfo
                            val offset = info.visibleItemsInfo.firstOrNull { it.key == LoadingCardsKey }
                                ?.offset?.coerceAtLeast(0) ?: 0
                            val height = info.viewportEndOffset - offset
                            if (height > 0) with(density) { height.toDp().value.toInt() } else fallbackViewport
                        }
                    }
                    StoreCardsSkeletonContent(layout, gridColumns, showHome, viewportHeight)
                }
            } 
            else {
                if (showHome && layout == CatalogHomeLayout.RAILS && verifiedFeatured.isNotEmpty()) {
                    item(key = "verified-slides") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                stringResource(R.string.catalog_featured_verified),
                                modifier = Modifier.padding(horizontal = 16.dp),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(verifiedFeatured, key = { it.appId }) { app ->
                                    FeaturedAppBanner(app) { onAppClick(app) }
                                }
                            }
                        }
                    }
                }
                if (showHome && layout != CatalogHomeLayout.LIST && providerApps.isNotEmpty()) {
                    item(key = "shizuku-services") { ShizukuServicesShelf(providerApps, mainViewModel, onAppClick) }
                }

                if (loadError != null && apps.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // أيقونة سحابة (Cloud) لخطأ السيرفر/الرابط — مختلفة عن أيقونة
                            // WifiOff الخاصة بانقطاع شبكة الجهاز (StoreOfflineFullState)، باش
                            // يميز المستخدم بصريًا بين مشكل فالسيرفر ومشكل فالشبكة.
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Cloud,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = loadError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            OutlinedButton(onClick = onRetry) {
                                Text(stringResource(id = R.string.action_retry))
                            }
                        }
                    }
                } else if (processedApps.isEmpty() && !isLoading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(id = R.string.store_no_results),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (displayGroups.isNotEmpty()) {
                    selectedCategory?.let { topic ->
                        item(key = "selected-topic-$topic") {
                            CatalogSectionTitle(stringResource(browseCategoryLabel(topic)), processedApps.size)
                        }
                    }
                    if (layout == CatalogHomeLayout.RAILS && showHome) {
                        displayGroups.forEach { group ->
                            item(key = "rail-${group.kind}") {
                                StoreSection(
                                    title = stringResource(group.label),
                                    apps = if (group.kind == "verified") group.apps else group.apps.take(10),
                                    count = if (group.kind == "stable") stableCatalogCount else group.apps.size,
                                    onSeeAll = { openGroup(group) },
                                    onAppClick = onAppClick
                                )
                            }
                        }
                    } else if (layout == CatalogHomeLayout.RAILS &&
                        (homeGroups.sumOf { it.apps.size } >= 6 || effectiveRanking.isNotEmpty() || effectiveFilter == "newest")) {
                        displayGroups.forEach { group ->
                            item(key = "filtered-rail-${group.kind}") {
                                val rowCount = if (effectiveRanking.isNotEmpty() || effectiveFilter == "newest" ||
                                    (group.kind == "verified" && effectiveFilter == "verified")) 1
                                else (group.apps.size / 4).coerceIn(1, 4)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CatalogSectionTitle(stringResource(group.label), group.apps.size)
                                    repeat(rowCount) { rowIndex ->
                                        val railApps = group.apps.filterIndexed { index, _ -> index % rowCount == rowIndex }
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            items(railApps, key = { it.appId }) { app ->
                                                CompactStoreCard(app, preferredSource = selectedStore, onClick = { onAppClick(app) })
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        displayGroups.forEach { group ->
                            val previewSize = if (layout == CatalogHomeLayout.GRID) gridColumns * 2 else 4
                            val preview = showHome && group.apps.size > previewSize
                            val displayed = if (preview) group.apps.take(previewSize) else group.apps
                            item(key = "heading-${group.kind}") {
                                val stableHome = showHome && group.kind == "stable"
                                val shownCount = if (stableHome) stableCatalogCount else group.apps.size
                                val showAll: (() -> Unit)? = if (showHome) {
                                    { openGroup(group) }
                                } else null
                                CatalogSectionTitle(stringResource(group.label), shownCount, showAll)
                            }
                            if (layout == CatalogHomeLayout.GRID) {
                                val rows = displayed.chunked(gridColumns)
                                items(rows, key = { "${group.kind}-grid-${it.first().appId}" }, contentType = { "catalog-grid-row" }) { row ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        row.forEach { app ->
                                            CompactStoreCard(app, modifier = Modifier.weight(1f), grid = true,
                                                preferredSource = selectedStore, onClick = { onAppClick(app) })
                                        }
                                        repeat(gridColumns - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            } else {
                                items(displayed, key = { "${group.kind}-list-${it.appId}" }, contentType = { "catalog-list-card" }) { app ->
                                    AppListItem(
                                        app = app, mainViewModel = mainViewModel,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        isShizukuGranted = isShizukuGranted,
                                        isSilentInstallEnabled = isSilentInstallEnabled,
                                        preferredSource = selectedStore,
                                        onClick = { onAppClick(app) }
                                    )
                                }
                            }
                        }
                    }
                }

            }
        }
        }
        
        SnackbarHost(refreshErrors, Modifier.align(Alignment.BottomCenter))

        // رسالة التوضيح (Info Dialog) مع حل مشكلة لغة النافذة!
        if (showInfoDialog) {
            // سياق مخصص لربط النافذة بلغة التطبيق
            val localizedContext = remember(languageCode) {
                val locale = Locale.Builder().setLanguage(languageCode).build()
                val config = Configuration(context.resources.configuration)
                config.setLocale(locale)
                context.createConfigurationContext(config)
            }

            AlertDialog(
                onDismissRequest = { showInfoDialog = false },
                title = {
                    Text(
                        text = localizedContext.getString(if (BuildConfig.FOSS_EDITION) R.string.foss_edition_title else R.string.github_explanation_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(text = localizedContext.getString(if (BuildConfig.FOSS_EDITION) R.string.foss_edition_description else R.string.github_explanation_body))
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { showInfoDialog = false }
                    ) {
                        Text(text = localizedContext.getString(R.string.github_explanation_agree))
                    }
                }
            )
        }
    }
}

private fun browseCategoryLabel(key: String): Int = when (key) {
    "adb" -> R.string.catalog_category_adb
    "system" -> R.string.catalog_category_system
    "custom" -> R.string.catalog_category_custom
    "net" -> R.string.catalog_category_net
    "media" -> R.string.catalog_category_media
    "game" -> R.string.catalog_category_game
    "files" -> R.string.catalog_category_files
    "inst" -> R.string.catalog_category_inst
    "power" -> R.string.catalog_category_power
    else -> R.string.catalog_category_misc
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.ui.ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
private fun CatalogBrowseControls(
    layout: CatalogHomeLayout,
    expanded: Boolean,
    selectedFilter: String,
    selectedRanking: String,
    onRankingSelect: (String) -> Unit,
    hasDownloadMetrics: Boolean,
    hasStarMetrics: Boolean,
    selectedCategory: String?,
    selectedStore: String,
    selectedPrice: String,
    onPriceSelect: (String) -> Unit,
    openSourceOnly: Boolean,
    onStoreSelect: (String) -> Unit,
    onOpenSourceToggle: () -> Unit,
    searchOpen: Boolean,
    searchQuery: String,
    onSearchOpen: () -> Unit,
    onSearchClose: () -> Unit,
    onSearchDismiss: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    categories: List<String>,
    onExpandedChange: () -> Unit,
    onLayoutChange: (CatalogHomeLayout) -> Unit,
    onFilterSelect: (String) -> Unit,
    onCategorySelect: (String?) -> Unit
) {
    val filters = listOf(
        "all" to R.string.cat_all, "stable" to R.string.catalog_section_stable,
        "verified" to R.string.catalog_section_verified,
        "newest" to R.string.filter_newest, "updated" to R.string.section_updated,
        "primary" to R.string.shizuku_required,
        "optional" to R.string.shizuku_optional, "secondary" to R.string.shizuku_secondary,
        "unclassified" to R.string.shizuku_unclassified, "pending" to R.string.catalog_section_pending,
        "beta" to R.string.catalog_section_beta
    )
    val requester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val searchLabel = stringResource(R.string.catalog_search_apps)
    var editValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(searchQuery))
    }
    var fieldFocused by remember { mutableStateOf(false) }
    LaunchedEffect(searchQuery) {
        // Parent changes (e.g. Search reset elsewhere) can update the buffer; normal
        // IME edits already have the correct text and must keep their selection/composition.
        if (!fieldFocused && searchQuery != editValue.text) editValue = TextFieldValue(searchQuery)
    }
    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            withFrameNanos { }
            requester.requestFocus()
            keyboard?.show()
        }
    }
    fun submitSearch() {
        keyboard?.hide()
        onSearchClose()
    }
    val browseChipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        selectedLabelColor = MaterialTheme.colorScheme.onSurface
    )
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 5.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
            Row(
                Modifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                IconButton(
                    onClick = { if (searchOpen) submitSearch() else onSearchOpen() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Search,
                        contentDescription = if (searchOpen) stringResource(R.string.catalog_search_close) else searchLabel,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                BasicTextField(
                    value = editValue,
                    onValueChange = { next ->
                        val textChanged = next.text != editValue.text
                        editValue = next
                        if (textChanged) onSearchQueryChange(next.text)
                    },
                    modifier = Modifier.weight(1f)
                        .focusRequester(requester)
                        .onFocusChanged {
                            fieldFocused = it.isFocused
                            if (fieldFocused && !searchOpen) onSearchOpen()
                        }
                        .semantics { contentDescription = searchLabel },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start,
                        textDirection = if (rtl) TextDirection.ContentOrRtl else TextDirection.ContentOrLtr
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            if (editValue.text.isEmpty()) Text(searchLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            inner()
                        }
                    }
                )
                if (searchOpen || editValue.text.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            editValue = TextFieldValue("")
                            onSearchDismiss()
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.catalog_search_close),
                            modifier = Modifier.size(19.dp))
                    }
                }
                val filterActive = expanded || selectedFilter !in setOf("default", "all") || selectedCategory != null ||
                    selectedStore.isNotEmpty() || selectedPrice.isNotEmpty() || openSourceOnly || selectedRanking.isNotEmpty()
                val filterInteraction = remember { MutableInteractionSource() }
                val filterPressed by filterInteraction.collectIsPressedAsState()
                val filterHovered by filterInteraction.collectIsHoveredAsState()
                val filterAccent = MaterialTheme.colorScheme.primary
                val filterTint = when {
                    filterPressed -> filterAccent.copy(alpha = 0.24f)
                    filterHovered -> filterAccent.copy(alpha = 0.18f)
                    filterActive -> filterAccent.copy(alpha = 0.14f)
                    else -> Color.Transparent
                }
                CompositionLocalProvider(LocalRippleConfiguration provides null) {
                    IconButton(
                        onClick = onExpandedChange,
                        interactionSource = filterInteraction,
                        modifier = Modifier.size(43.dp).semantics { selected = filterActive },
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = if (filterActive || filterHovered || filterPressed)
                                filterAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Box(
                            Modifier.size(width = 31.dp, height = 29.dp)
                                .background(filterTint, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = stringResource(R.string.catalog_filter),
                                modifier = Modifier.size(19.dp))
                        }
                    }
                }
                if (!searchOpen) CatalogHomeLayout.entries.forEach { mode ->
                    val selected = layout == mode
                    val content = if (selected) filterAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    IconButton(
                        onClick = { onLayoutChange(mode) },
                        modifier = Modifier.size(43.dp).semantics { this.selected = selected },
                        colors = IconButtonDefaults.iconButtonColors(contentColor = content)
                    ) {
                        Box(
                            Modifier.size(width = 31.dp, height = 29.dp).background(
                                if (selected) filterAccent.copy(alpha = 0.14f) else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(mode.icon, contentDescription = stringResource(mode.label), modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
            if (expanded) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filters, key = { it.first }) { (id, label) ->
                        FilterChip(
                            onClick = { onFilterSelect(id) },
                            selected = selectedFilter == id || (id == "all" && selectedFilter == "default"),
                            colors = browseChipColors,
                            label = { Text(stringResource(label), maxLines = 1) }
                        )
                    }
                }

            }
            if (expanded && categories.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item(key = "any-category") {
                        FilterChip(onClick = { onCategorySelect(null) }, selected = selectedCategory == null,
                            colors = browseChipColors,
                            label = { Text(stringResource(R.string.catalog_all_categories), maxLines = 1) })
                    }
                    items(categories.distinct(), key = { "cat-" + it }) { name ->
                        FilterChip(onClick = { onCategorySelect(name) }, selected = selectedCategory == name,
                            colors = browseChipColors,
                            label = { Text(stringResource(browseCategoryLabel(name)), maxLines = 1) })
                    }
                }
            }
            if (expanded) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "open-source") {
                        FilterChip(onClick = onOpenSourceToggle, selected = openSourceOnly,
                            colors = browseChipColors,
                            label = { Text(stringResource(R.string.details_tech_open_source), maxLines = 1, softWrap = false) })
                    }
                    item(key = "any-source") {
                        FilterChip(onClick = { onStoreSelect("") }, selected = selectedStore.isEmpty(),
                            colors = browseChipColors,
                            label = { Text(stringResource(R.string.catalog_all_sources), maxLines = 1, softWrap = false) })
                    }
                    item(key = "rank-stars") {
                        FilterChip(onClick = { onRankingSelect("top_rated") }, selected = selectedRanking == "top_rated",
                            enabled = hasStarMetrics,
                            colors = browseChipColors,
                            label = { Text(stringResource(R.string.section_stars), maxLines = 1, softWrap = false) })
                    }
                    item(key = "rank-downloads") {
                        FilterChip(onClick = { onRankingSelect("top_downloads") }, selected = selectedRanking == "top_downloads",
                            enabled = hasDownloadMetrics,
                            colors = browseChipColors,
                            label = { Text(stringResource(R.string.filter_top_downloads), maxLines = 1, softWrap = false) })
                    }
                    items(CatalogSourceFilters.stores, key = { "source-$it" }) { source ->
                        FilterChip(onClick = { onStoreSelect(source) }, selected = selectedStore == source,
                            colors = browseChipColors,
                            label = { Text(stringResource(catalogSourceLabel(source)), maxLines = 1, softWrap = false) })
                    }
                    items(listOf("free", "iap", "paid"), key = { "price-$it" }) { price ->
                        FilterChip(onClick = { onPriceSelect(price) }, selected = selectedPrice == price,
                            colors = browseChipColors,
                            label = { Text(stringResource(catalogPriceLabel(price)), maxLines = 1, softWrap = false) })
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogSectionTitle(title: String, count: Int, onSeeAll: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
            Text(NumberFormat.getIntegerInstance().format(count),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.labelMedium)
        }
        if (onSeeAll != null) {
            TextButton(onClick = onSeeAll) { Text(stringResource(R.string.see_all_apps), maxLines = 1) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ShizukuServicesShelf(apps: List<DummyApp>, mainViewModel: MainViewModel?, onAppClick: (DummyApp) -> Unit) {
    if (apps.isEmpty()) return
    val installStates by (mainViewModel?.installStates?.collectAsState() ?: remember { mutableStateOf(emptyMap<String, InstallUiState>()) })
    val state = rememberPagerState(pageCount = { apps.size })
    val ids = remember(apps) { apps.map { it.appId } }
    val progress = remember(ids) { Animatable(0f) }
    var direction by remember(ids) { mutableStateOf(1) }
    var visible by remember { mutableStateOf(false) }
    var paused by rememberSaveable { mutableStateOf(false) }
    var manualNavigation by remember { mutableStateOf(0) }
    var handledNavigation by remember(ids) { mutableStateOf(0) }
    var manuallyDragged by remember { mutableStateOf(false) }
    val dragged by state.interactionSource.collectIsDraggedAsState()
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val motionAllowed = remember(context) {
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
            .getOrDefault(true)
    }
    fun navigate(offset: Int) {
        val target = (state.currentPage + offset).coerceIn(ids.indices)
        if (target == state.currentPage) return
        direction = offset
        manualNavigation++
        scope.launch {
            if (motionAllowed) state.animateScrollToPage(target) else state.scrollToPage(target)
        }
    }
    val activeProviderOperation = when (apps.getOrNull(state.currentPage)?.let { installStates[it.appId] }) {
        is InstallUiState.Downloading, InstallUiState.Installing -> true
        else -> false
    }
    LaunchedEffect(ids, dragged, visible, windowFocused, motionAllowed, paused, manualNavigation, activeProviderOperation) {
        if (dragged || manualNavigation != handledNavigation) {
            handledNavigation = manualNavigation
            manuallyDragged = true
            progress.snapTo(0f)
            if (dragged) return@LaunchedEffect
        }
        if (ids.size < 2 || !visible || !windowFocused || !motionAllowed || paused || activeProviderOperation) return@LaunchedEffect
        if (manuallyDragged) {
            delay(1_200)
            snapshotFlow { state.isScrollInProgress }.first { !it }
            manuallyDragged = false
        }
        while (true) {
            progress.animateTo(1f, tween(durationMillis = StorefrontMotionPolicy.providerRemainingMillis(progress.value), easing = LinearEasing))
            val (next, movement) = StorefrontMotionPolicy.nextProvider(state.settledPage, direction, ids.size)
            progress.snapTo(0f)
            direction = movement
            state.animateScrollToPage(next, animationSpec = tween(360, easing = FastOutSlowInEasing))
        }
    }
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < .45f
    val shellStart = colors.primary.copy(alpha = if (dark) .18f else .10f).compositeOver(colors.surface)
    val shellEnd = colors.secondary.copy(alpha = if (dark) .10f else .05f).compositeOver(colors.surface)
    val startProgress = colors.primary
    val endProgress = if (dark) Color(0xFF92D6FF) else Color(0xFF3568B0)
    val showProgress = apps.size > 1 && visible && motionAllowed && !activeProviderOperation
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(19.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.primary.copy(alpha = if (dark) .24f else .18f))
    ) {
        Column(
            Modifier.background(Brush.linearGradient(listOf(shellStart, colors.surface, shellEnd)))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    stringResource(R.string.catalog_shizuku_services),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (apps.size > 1) {
                    val page = state.currentPage.coerceIn(ids.indices)
                    val number = NumberFormat.getIntegerInstance()
                    Text(
                        "${number.format(page + 1)} / ${number.format(apps.size)}",
                        modifier = Modifier.background(colors.surface.copy(alpha = .75f), CircleShape)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                        color = colors.onSurfaceVariant, maxLines = 1
                    )
                    IconButton(onClick = { navigate(-1) }, enabled = page > 0, modifier = Modifier.size(38.dp)) {
                        Icon(if (rtl) Icons.Default.KeyboardArrowRight else Icons.Default.KeyboardArrowLeft,
                            stringResource(R.string.catalog_provider_previous), modifier = Modifier.size(18.dp))
                    }
                    if (motionAllowed) IconButton(onClick = { paused = !paused }, modifier = Modifier.size(38.dp)) {
                        Icon(if (paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            stringResource(if (paused) R.string.catalog_provider_resume else R.string.catalog_provider_pause),
                            tint = colors.primary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { navigate(1) }, enabled = page < ids.lastIndex, modifier = Modifier.size(38.dp)) {
                        Icon(if (rtl) Icons.Default.KeyboardArrowLeft else Icons.Default.KeyboardArrowRight,
                            stringResource(R.string.catalog_provider_next), modifier = Modifier.size(18.dp))
                    }
                }
            }
            HorizontalPager(
                state = state,
                key = { apps[it].appId },
                modifier = Modifier.fillMaxWidth().onGloballyPositioned { coordinates ->
                    val bounds = coordinates.boundsInWindow()
                    visible = bounds.width > 0f && coordinates.size.height > 0 &&
                        bounds.height >= coordinates.size.height / 2f
                }
            ) { index ->
                val app = apps[index]
                val selected = state.settledPage == index && !state.isScrollInProgress
                val official = app.providerKind == "official"
                val edition = mainViewModel?.selectedCatalogEdition(app)
                val metrics = rememberCatalogCardMetrics(
                    app, edition?.apkUrl ?: app.apkUrl, edition?.versionTag ?: app.versionTag
                )
                val cardGlow = (if (official) colors.primary else endProgress)
                    .copy(alpha = if (dark) .15f else .08f).compositeOver(colors.surface)
                val version = app.versionName.ifBlank { app.versionTag }
                Card(
                    onClick = { onAppClick(app) },
                    modifier = Modifier.fillMaxWidth().then(metrics.modifier).then(
                        if (selected && showProgress) Modifier.providerBorderProgress(rtl, startProgress, endProgress) { progress.value }
                        else Modifier
                    ),
                    shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, (if (official) colors.primary else colors.outlineVariant).copy(alpha = .42f))
                ) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 86.dp)
                            .background(Brush.horizontalGradient(
                                if (rtl) listOf(colors.surface, colors.surface, cardGlow)
                                else listOf(cardGlow, colors.surface, colors.surface)
                            ))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        CatalogAppIcon(app, modifier = Modifier.size(49.dp).clip(RoundedCornerShape(12.dp)))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(app.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            ProviderIdentityBadge(official)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                CompactMetric(metrics.stars ?: "—", Icons.Default.Star,
                                    stringResource(if (metrics.stars == null) R.string.catalog_card_stars_unavailable
                                        else R.string.catalog_card_github_stars))
                                CompactMetric(metrics.downloads ?: "—", Icons.Default.Download,
                                    stringResource(if (metrics.downloads == null) R.string.catalog_card_downloads_unavailable
                                        else R.string.catalog_stats_apk_downloads))
                                if (version.isNotBlank()) Text(
                                    version, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr, fontSize = 9.sp),
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        val installState = installStates[app.appId]
                        if (mainViewModel != null && installState != null) {
                            val action = mainViewModel.catalogApkAction(app)
                            if (installState == InstallUiState.Open || action != xyz.siwane.shizucorefetch.data.CatalogApkPolicy.Action.NONE) {
                                SmartActionButton(
                                    state = installState,
                                    isBusy = installState is InstallUiState.Downloading || installState is InstallUiState.Installing,
                                    onInstallClick = { mainViewModel.installOrUpdateApp(app) },
                                    onOpenClick = { if (!mainViewModel.openInstalledApp(app)) onAppClick(app) },
                                    onUpdateClick = { mainViewModel.installOrUpdateApp(app) },
                                    downloadOnly = action == xyz.siwane.shizucorefetch.data.CatalogApkPolicy.Action.DOWNLOAD,
                                    canGetApk = action != xyz.siwane.shizucorefetch.data.CatalogApkPolicy.Action.NONE,
                                    preferInstalledAction = true
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Begin on the top edge at logical start, then follow the whole rounded outline. */
private fun Modifier.providerBorderProgress(
    rtl: Boolean,
    start: Color,
    end: Color,
    progress: () -> Float
): Modifier = drawWithCache {
    val stroke = 2.dp.toPx()
    val l = stroke / 2
    val t = stroke / 2
    val r = size.width - l
    val b = size.height - t
    val radius = (15.dp.toPx() - l).coerceIn(0f, (minOf(r - l, b - t) / 2).coerceAtLeast(0f))
    val k = radius * .55228475f
    fun x(v: Float) = if (rtl) size.width - v else v
    val from = Offset(x(l + radius), t)
    val loop = Path().apply {
        moveTo(from.x, from.y)
        lineTo(x(r - radius), t)
        cubicTo(x(r - radius + k), t, x(r), t + radius - k, x(r), t + radius)
        lineTo(x(r), b - radius)
        cubicTo(x(r), b - radius + k, x(r - radius + k), b, x(r - radius), b)
        lineTo(x(l + radius), b)
        cubicTo(x(l + radius - k), b, x(l), b - radius + k, x(l), b - radius)
        lineTo(x(l), t + radius)
        cubicTo(x(l), t + radius - k, x(l + radius - k), t, x(l + radius), t)
    }
    val drawStroke = Stroke(width = stroke, cap = StrokeCap.Round)
    val measure = PathMeasure().apply { setPath(loop, false) }
    val segment = Path()
    val glow = Brush.linearGradient(listOf(start, end), start = from, end = Offset(x(r), b))
    onDrawWithContent {
        drawContent()
        val value = progress().coerceIn(0f, 1f)
        segment.reset()
        if (measure.getSegment(0f, measure.length * value, segment, true)) {
            drawPath(segment, glow, style = drawStroke)
        } else {
            drawCircle(start.copy(alpha = .80f), radius = stroke * .70f, center = from)
        }
    }
}

@Composable
fun FeaturedAppBanner(app: DummyApp, onClick: () -> Unit) {
    val metrics = rememberCatalogCardMetrics(app)
    val appWidth = (LocalConfiguration.current.screenWidthDp - 54).coerceIn(244, 322)
    var bannerLoaded by remember(app.appId, app.bannerImageUrl) { mutableStateOf(false) }
    Card(
        onClick = onClick,
        modifier = Modifier.width(appWidth.dp).height(167.dp).then(metrics.modifier),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(
                MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.primaryContainer
            )))
        ) {
            if (!bannerLoaded) {
                CatalogAppIcon(app, modifier = Modifier.align(Alignment.CenterEnd)
                    .padding(end = 18.dp).size(92.dp).clip(RoundedCornerShape(16.dp)))
            }
            if (app.bannerImageUrl.isNotBlank()) {
                CatalogMediaImage(
                    model = app.bannerImageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                    onSuccess = { bannerLoaded = true },
                    onError = { bannerLoaded = false }
                )
            }
            if (bannerLoaded) {
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = .18f), Color.Transparent, Color.Black.copy(alpha = .78f))
                )))
            }
            val ink = if (bannerLoaded) Color.White else MaterialTheme.colorScheme.onSurface
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(app.name, modifier = Modifier.fillMaxWidth(if (bannerLoaded) 1f else .64f),
                    color = ink, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    BannerBadge(stringResource(R.string.catalog_badge_verified_short), Icons.Default.WorkspacePremium,
                        Color(0xFFC9F5E8), Color(0xFF064E3B), metricLabel = stringResource(R.string.catalog_verified_developer))
                    val kind = CatalogPresentation.kind(app.shizukuKind)
                    if (kind.isNotBlank()) {
                        val (background, foreground) = shizukuBadgeColors(kind)
                        val shortRole = when (kind) {
                            "primary" -> R.string.catalog_badge_required
                            "optional" -> R.string.catalog_badge_optional
                            else -> R.string.catalog_badge_secondary
                        }
                        BannerBadge(stringResource(shortRole), ImageVector.vectorResource(R.drawable.ic_shizuku_dependency),
                            background, foreground, metricLabel = stringResource(shizukuKindLabel(kind)))
                    }
                    rememberVtResult(app)?.let { VtRowBadge(it, corner = 8.dp) }
                    if (hasPriceBadge(app.catalogPrice)) {
                        val (priceBg, priceInk) = catalogPriceColors()
                        BannerBadge(stringResource(catalogPriceLabel(app.catalogPrice)), catalogPriceIcon(app.catalogPrice),
                            priceBg, priceInk, metricLabel = stringResource(catalogPriceLabel(app.catalogPrice)))
                    }
                    BannerBadge(metrics.stars ?: "—", Icons.Default.Star, Color(0xFFFFECC2), Color(0xFF5C3512),
                        metricLabel = stringResource(if (metrics.stars == null)
                            R.string.catalog_card_stars_unavailable else R.string.catalog_stats_github_stars))
                    BannerBadge(metrics.downloads ?: "—", Icons.Default.Download, Color(0xFFD7ECFF), Color(0xFF123E60),
                        metricLabel = stringResource(if (metrics.downloads == null)
                            R.string.catalog_card_downloads_unavailable else R.string.catalog_stats_apk_downloads))
                }
            }
        }
    }
}

// بادج صغير مخصص للبانر
@Composable
fun BannerBadge(text: String, icon: ImageVector, containerColor: Color, contentColor: Color, modifier: Modifier = Modifier, metricLabel: String? = null) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .border(1.dp, contentColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = metricLabel, tint = contentColor, modifier = Modifier.size(12.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), fontWeight = FontWeight.Bold, color = contentColor, maxLines = 1, softWrap = false)
    }
}

// Bound both parsing work and cache growth; app details still use the full original description.
private object StoreCardDescriptions {
    private val whitespace = Regex("\\s+")
    private val markup = Regex("[*#`]")
    private val cache = android.util.LruCache<String, String>(192)

    fun preview(raw: String): String {
        if (raw.isBlank()) return ""
        val prefix = raw.take(800)
        cache.get(prefix)?.let { return it }
        return formatAppDescription(prefix, "auto").replace(whitespace, " ")
            .take(120).replace(markup, "").trim().also { cache.put(prefix, it) }
    }
}

@Composable
fun AppListItem(
    app: DummyApp,
    mainViewModel: MainViewModel?,
    modifier: Modifier = Modifier,
    isShizukuGranted: Boolean = false,
    isSilentInstallEnabled: Boolean = true,
    preferredSource: String = "",
    showUpdateManagement: Boolean = false,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    // Use the UI direction, not the first letter in a publisher-supplied title.
    val paragraphDirection = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextDirection.Rtl else TextDirection.Ltr

    val metrics = rememberCatalogCardMetrics(app)
    val effectiveCategories = remember(app.browseCategories) {
        app.browseCategories.filterNot { it == "misc" }.take(3).ifEmpty { listOf("misc") }
    }
    val formattedDesc = remember(app.desc) { StoreCardDescriptions.preview(app.desc) }
    val sourceBadges = remember(app.apkUrl, app.catalogListingSource, app.releaseChoices, preferredSource) {
        app.catalogSourceBadges(preferredSource)
    }

    // A download on a different card should not invalidate this row.
    val stateFlow = mainViewModel?.installStates
    val appStateFlow = remember(stateFlow, app.appId) {
        stateFlow?.map { it[app.appId] ?: InstallUiState.Install }?.distinctUntilChanged()
    }
    val installUiState = appStateFlow?.collectAsState(
        initial = stateFlow?.value?.get(app.appId) ?: InstallUiState.Install
    )?.value ?: InstallUiState.Install
    val apkAction = mainViewModel?.catalogApkAction(app) ?: xyz.siwane.shizucorefetch.data.CatalogApkPolicy.Action.NONE
    val canOpenPlay = mainViewModel?.canOpenCatalogPlay(app) == true

    fun performInstall() {
        mainViewModel?.installOrUpdateApp(app)
    }

    fun performOpen() {
        val opened = mainViewModel?.openInstalledApp(app) ?: false
        if (!opened) {
            Toast.makeText(context, context.getString(R.string.store_cannot_open), Toast.LENGTH_SHORT).show()
        }
    }

    val isBusy = installUiState is InstallUiState.Downloading || installUiState is InstallUiState.Installing
    val downloadProgress = (installUiState as? InstallUiState.Downloading)?.progress

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(metrics.modifier)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                        CatalogAppIcon(
                            app,
                            modifier = Modifier.size(if (isBusy) 38.dp else 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                        )
                        if (isBusy) {
                            if (downloadProgress != null) {
                                WavyDownloadProgress(
                                    progress = downloadProgress,
                                    modifier = Modifier.size(56.dp)
                                )
                            } else {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(56.dp),
                                    strokeWidth = 3.dp,
                                    strokeCap = StrokeCap.Round,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.titleMedium.copy(textDirection = paragraphDirection),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Start,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                downloadProgress != null -> stringResource(R.string.notif_download_progress, (downloadProgress.coerceIn(0f, 1f) * 100).toInt()) + " · " + app.size
                                isBusy -> stringResource(R.string.notif_installing)
                                else -> formattedDesc
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = paragraphDirection),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                
                SmartActionButton(
                    state = installUiState,
                    isBusy = isBusy,
                    downloadOnly = apkAction == xyz.siwane.shizucorefetch.data.CatalogApkPolicy.Action.DOWNLOAD,
                    canGetApk = canOpenPlay || apkAction != xyz.siwane.shizucorefetch.data.CatalogApkPolicy.Action.NONE,
                    openPlay = canOpenPlay,
                    preferInstalledAction = true,
                    onInstallClick = { performInstall() },
                    onOpenClick = { performOpen() },
                    onUpdateClick = { performInstall() }
                )
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    sourceBadges.forEach { source ->
                        CatalogSourceBadge(source, labeled = true)
                    }
                    AppStatusBadges(app)
                    if (app.apkSizeBytes > 0) ColoredItemBadge(
                        text = app.size,
                        icon = Icons.Default.SdStorage,
                        containerColor = Color(0xFFC9F5E8),
                        contentColor = Color(0xFF064E3B)
                    )
                    effectiveCategories.forEach { category ->
                        ColoredItemBadge(
                            text = stringResource(browseCategoryLabel(category)),
                            icon = Icons.Default.Category,
                            containerColor = Color(0xFFE7DFFB),
                            contentColor = Color(0xFF372067)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    ColoredItemBadge(
                        text = metrics.downloads ?: "—",
                        icon = Icons.Default.Download,
                        containerColor = Color(0xFFD7ECFF),
                        contentColor = Color(0xFF123E60),
                        iconLabel = stringResource(if (metrics.downloads == null) R.string.catalog_card_downloads_unavailable else R.string.stats_downloads)
                    )
                    ColoredItemBadge(
                        text = metrics.stars ?: "—",
                        icon = Icons.Default.Star,
                        containerColor = Color(0xFFFFECC2),
                        contentColor = Color(0xFF5C3512),
                        iconLabel = stringResource(if (metrics.stars == null) R.string.catalog_card_stars_unavailable else R.string.catalog_card_github_stars)
                    )
                }
            }
            if (showUpdateManagement && mainViewModel != null && installUiState == InstallUiState.Update) {
                Spacer(Modifier.height(12.dp))
                UpdateIgnoreMenu(app, mainViewModel, compact = true)
            }
        }
    }
}

// البادج المصغر للتطبيقات 
@Composable
fun ColoredItemBadge(text: String, icon: ImageVector, containerColor: Color, contentColor: Color, iconLabel: String? = null) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = iconLabel, tint = contentColor, modifier = Modifier.size(12.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), fontWeight = FontWeight.Bold, color = contentColor, maxLines = 1, softWrap = false)
    }
}

@Composable
fun SmartActionButton(
    state: InstallUiState,
    isBusy: Boolean,
    onInstallClick: () -> Unit,
    onOpenClick: () -> Unit,
    onUpdateClick: () -> Unit,
    downloadOnly: Boolean = false,
    canGetApk: Boolean = true,
    openPlay: Boolean = false,
    preferInstalledAction: Boolean = false
) {
    when (if (!preferInstalledAction && downloadOnly && state is InstallUiState.Open) InstallUiState.Install else state) {
        is InstallUiState.Open -> {
            OutlinedButton(
                onClick = onOpenClick,
                enabled = !isBusy,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text(text = stringResource(id = R.string.action_open), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        is InstallUiState.Update -> {
            Button(
                onClick = onUpdateClick,
                enabled = !isBusy && canGetApk,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text(text = stringResource(id = if (openPlay) R.string.catalog_open_play_short else if (downloadOnly) R.string.catalog_download_apk else R.string.action_update), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
        }
        else -> {
            Button(
                onClick = onInstallClick,
                enabled = !isBusy && canGetApk,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text(text = stringResource(id = if (!canGetApk) R.string.catalog_apk_unavailable else if (openPlay) R.string.catalog_open_play_short else if (downloadOnly) R.string.catalog_download_apk else R.string.details_install), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun GridAppItem(app: DummyApp, mainViewModel: MainViewModel?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CatalogAppIcon(app, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)))
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = app.name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

fun shizukuKindLabel(kind: String): Int = when (kind.trim().lowercase()) {
    "primary" -> R.string.shizuku_required
    "optional" -> R.string.shizuku_optional
    "secondary" -> R.string.shizuku_secondary
    "pending" -> R.string.shizuku_pending
    "beta" -> R.string.catalog_section_beta
    "provider" -> R.string.catalog_shizuku_services
    else -> R.string.shizuku_unclassified
}

@Composable
fun shizukuBadgeColors(kind: String): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return when (kind.trim().lowercase()) {
        "primary" -> if (dark) Color(0xFF5C2024) to Color(0xFFFFDAD6) else Color(0xFFFFDAD6) to Color(0xFF7C2028)
        "optional" -> if (dark) Color(0xFF163C65) to Color(0xFFD3E4FF) else Color(0xFFD3E4FF) to Color(0xFF164575)
        "secondary" -> if (dark) Color(0xFF174B35) to Color(0xFFB9F2CC) else Color(0xFFC9F2D8) to Color(0xFF185437)
        "beta" -> if (dark) Color(0xFF463471) to Color(0xFFECE0FF) else Color(0xFFECE0FF) to Color(0xFF453175)
        "pending" -> if (dark) Color(0xFF514312) to Color(0xFFFFE7A1) else Color(0xFFFFEFC2) to Color(0xFF655000)
        "unclassified" -> if (dark) Color(0xFF2D4556) to Color(0xFFD9EDFC) else Color(0xFFDCEAF4) to Color(0xFF26495F)
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoreSection(title: String, apps: List<DummyApp>, count: Int, onSeeAll: () -> Unit, onAppClick: (DummyApp) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CatalogSectionTitle(title, count, onSeeAll)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(apps, key = { it.appId.ifBlank { it.name } }) { app ->
                CompactStoreCard(app = app, onClick = { onAppClick(app) })
            }
        }
    }
}

private fun DummyApp.cardRoleState(): String = when (sectionKind) {
    "beta", "pending", "provider" -> sectionKind
    else -> CatalogPresentation.badgeState(shizukuKind, shizukuVerification)
}

@Composable
private fun CardDependencyBadge(state: String, compact: Boolean, modifier: Modifier = Modifier) {
    val (background, foreground) = shizukuBadgeColors(state)
    val label = if (compact) when (state) {
        "primary" -> R.string.catalog_badge_required
        "optional" -> R.string.catalog_badge_optional
        "secondary" -> R.string.catalog_badge_secondary
        "pending" -> R.string.catalog_badge_pending
        "beta" -> R.string.catalog_section_beta
        "provider" -> R.string.catalog_shizuku_services
        else -> R.string.catalog_badge_unknown
    } else shizukuKindLabel(state)
    Row(
        modifier = modifier.clip(RoundedCornerShape(7.dp)).background(background)
            .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = if (compact) 3.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        val iconSize = Modifier.size(if (compact) 11.dp else 12.dp)
        if (state == "beta") {
            Icon(Icons.Default.Android, contentDescription = null, tint = foreground, modifier = iconSize)
        } else {
            Icon(painterResource(R.drawable.ic_shizuku_dependency), contentDescription = null,
                tint = foreground, modifier = iconSize)
        }
        Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 9.sp else 10.sp, lineHeight = 13.sp),
            fontWeight = FontWeight.SemiBold, color = foreground)
    }
}

/** Provider identity is independent of APK state and uses both text and color. */
@Composable
private fun ProviderIdentityBadge(official: Boolean) {
    val dark = isSystemInDarkTheme()
    val (bg, ink) = when {
        official && dark -> Color(0xFF13483C) to Color(0xFFA8F4DB)
        official -> Color(0xFFC9F5E8) to Color(0xFF064E3B)
        dark -> Color(0xFF2E3A6A) to Color(0xFFDEE3FF)
        else -> Color(0xFFE5E8FF) to Color(0xFF2B386F)
    }
    Row(
        modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(bg).padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(painterResource(R.drawable.ic_shizuku_dependency), contentDescription = null, tint = ink,
            modifier = Modifier.size(12.dp))
        Text(
            text = stringResource(if (official) R.string.catalog_shizuku_official else R.string.catalog_shizuku_alternative),
            color = ink,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AppStatusBadges(app: DummyApp) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (app.hasStoreConfig) {
            val dark = isSystemInDarkTheme()
            ColoredItemBadge(stringResource(R.string.shizucorefetch_label), Icons.Default.WorkspacePremium,
                if (dark) Color(0xFF4A3B00) else Color(0xFFFFF0C2),
                if (dark) Color(0xFFFFD54F) else Color(0xFFB8860B))
        }
        if (app.sectionKind == "provider") ProviderIdentityBadge(app.providerKind == "official")
        else CardDependencyBadge(app.cardRoleState(), compact = false)
        if (app.sectionKind == "beta") CardDependencyBadge("unclassified", compact = false)
        CatalogPriceBadge(app.catalogPrice)
        rememberVtResult(app)?.let { VtRowBadge(it, corner = 6.dp, labeled = true) }
    }
}

private fun DummyApp.catalogSourceBadges(preferredSource: String) =
    CatalogSourceFilters.sources(releaseChoices, catalogListingSource, apkUrl, preferredSource)

private fun catalogPriceLabel(price: String): Int = when (price) {
    "iap" -> R.string.catalog_price_iap
    "paid" -> R.string.catalog_price_paid
    else -> R.string.catalog_price_free
}

private fun catalogPriceIcon(price: String) = if (price == "iap") Icons.Default.ShoppingCart else Icons.Default.AttachMoney

private fun hasPriceBadge(price: String) = price == "iap" || price == "paid"

@Composable
private fun catalogPriceColors(): Pair<Color, Color> =
    if (isSystemInDarkTheme()) Color(0xFF4A3300) to Color(0xFFFFD27A) else Color(0xFFFFEBC2) to Color(0xFF6B4500)

/** Labeled price badge (list rows): shown only for IAP/paid apps, so free apps keep the current layout. */
@Composable
private fun CatalogPriceBadge(price: String) {
    if (!hasPriceBadge(price)) return
    val (bg, ink) = catalogPriceColors()
    ColoredItemBadge(stringResource(catalogPriceLabel(price)), catalogPriceIcon(price), bg, ink)
}

/** Icon-only price mark for the compact card and grid, same circle size as the verified-developer mark. */
@Composable
private fun CatalogPriceMark(price: String) {
    if (!hasPriceBadge(price)) return
    val (bg, ink) = catalogPriceColors()
    Icon(catalogPriceIcon(price), contentDescription = stringResource(catalogPriceLabel(price)), tint = ink,
        modifier = Modifier.size(18.dp).background(bg, CircleShape).padding(3.dp))
}

internal fun catalogSourceLabel(source: String): Int = when (source) {
    "github" -> R.string.catalog_source_github
    "fdroid" -> R.string.catalog_source_fdroid
    "izzy" -> R.string.catalog_source_izzy
    "gitlab" -> R.string.catalog_source_gitlab
    "google_play" -> R.string.catalog_source_play
    else -> R.string.catalog_source_other
}

@Composable
private fun CatalogSourceBadge(source: String, labeled: Boolean = false, compactDiameter: Int = 18) {
    if (source.isBlank()) return
    val (label, bg, ink) = when (source) {
        "github" -> Triple(R.string.catalog_source_github, Color(0xFFE9EAF0), Color(0xFF202735))
        "fdroid" -> Triple(R.string.catalog_source_fdroid, Color(0xFFDDF4D6), Color(0xFF1C512B))
        "izzy" -> Triple(R.string.catalog_source_izzy, Color(0xFFF3E2F9), Color(0xFF652D70))
        "gitlab" -> Triple(R.string.catalog_source_gitlab, Color(0xFFFFE6D5), Color(0xFF8A3A00))
        "google_play" -> Triple(R.string.catalog_source_play, Color(0xFFD8F5F5), Color(0xFF075260))
        else -> Triple(R.string.catalog_source_other, Color(0xFFE7E9F7), Color(0xFF303E74))
    }
    val name = stringResource(label)
    Row(
        modifier = if (labeled) Modifier.clip(RoundedCornerShape(6.dp)).background(bg)
            .padding(horizontal = 6.dp, vertical = 4.dp)
        else Modifier.size(compactDiameter.dp).background(bg, CircleShape),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (labeled) Arrangement.spacedBy(4.dp) else Arrangement.Center
    ) {
        val mark = Modifier.size(if (labeled || compactDiameter >= 18) 12.dp else 10.dp)
        val description = name.takeUnless { labeled }
        CatalogSourceIcon(source, description, mark, ink)
        if (labeled) Text(name, color = ink, maxLines = 1, softWrap = false,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), fontWeight = FontWeight.Bold)
    }
}

/** Shared source mark for catalog cards and the details action. */
@Composable
internal fun CatalogSourceIcon(source: String, description: String?, modifier: Modifier, tint: Color) {
    when (source) {
        "github" -> Icon(painterResource(R.drawable.ic_github_v), description, modifier = modifier, tint = tint)
        "fdroid" -> Icon(painterResource(R.drawable.ic_catalog_fdroid), description, modifier = modifier, tint = tint)
        "google_play" -> Icon(painterResource(R.drawable.ic_catalog_play), description, modifier = modifier, tint = tint)
        "izzy" -> Icon(Icons.Default.Inventory2, description, modifier = modifier, tint = tint)
        "gitlab" -> Icon(painterResource(R.drawable.ic_gitlab), description, modifier = modifier, tint = tint)
        else -> Icon(Icons.Default.Language, description, modifier = modifier, tint = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactStoreCard(
    app: DummyApp,
    modifier: Modifier = Modifier,
    grid: Boolean = false,
    preferredSource: String = "",
    onClick: () -> Unit
) {
    val metrics = rememberCatalogCardMetrics(app)
    val width = if (grid) modifier else modifier.width(136.dp)
    val sources = remember(app.apkUrl, app.catalogListingSource, app.releaseChoices, preferredSource) {
        app.catalogSourceBadges(preferredSource)
    }
    val sourceMarkDiameter = if (sources.size > 2) 16 else 18
    val sourceRows = remember(sources) { sources.chunked(2) }
    val sourceColumns = minOf(sources.size, 2)
    val sourceBadgeWidth = sourceColumns * sourceMarkDiameter + if (sourceColumns > 1) 2 else 0
    Card(
        onClick = onClick,
        modifier = width.height(180.dp).then(metrics.modifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        val beta = app.sectionKind == "beta"
        val body: @Composable (Boolean, Boolean, Modifier) -> Unit = { betaOnTop, showBetaText, bodyModifier ->
            Column(bodyModifier) {
                Row(
                    Modifier.fillMaxWidth().height(21.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        CompactMetric(metrics.stars ?: "—", Icons.Default.Star,
                            stringResource(if (metrics.stars == null) R.string.catalog_card_stars_unavailable else R.string.catalog_card_github_stars))
                    }
                    if (betaOnTop) CompactBetaChannel(showText = false)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        CompactMetric(metrics.downloads ?: "—", Icons.Default.Download,
                            stringResource(if (metrics.downloads == null) R.string.catalog_card_downloads_unavailable else R.string.stats_downloads))
                    }
                }
                Column(
                    Modifier.fillMaxWidth().weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                ) {
                    Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                        CatalogAppIcon(app, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
                            normalizeIconPadding = true)
                        rememberVtResult(app)?.let {
                            VtBadge(it, Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 4.dp))
                        }
                    }
                    Text(app.name, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleSmall.copy(lineHeight = 15.sp), fontWeight = FontWeight.SemiBold)
                    if (app.apkSizeBytes > 0) Text(app.size, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr, lineHeight = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(
                    Modifier.fillMaxWidth().height(if (sourceRows.size > 1) 34.dp else 21.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (sourceRows.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                sourceRows.forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        row.forEach { CatalogSourceBadge(it, compactDiameter = sourceMarkDiameter) }
                                    }
                                }
                            }
                        }
                        if (app.hasStoreConfig) Icon(Icons.Default.WorkspacePremium,
                            contentDescription = stringResource(R.string.catalog_verified_developer),
                            tint = Color(0xFF064E3B),
                            modifier = Modifier.size(18.dp).background(Color(0xFFC9F5E8), CircleShape).padding(2.dp))
                        CatalogPriceMark(app.catalogPrice)
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        if (beta) CompactBetaBadges(showChannel = !betaOnTop, showBetaText = showBetaText)
                        else CardDependencyBadge(app.cardRoleState(), compact = true)
                    }
                }
            }
        }
        if (beta) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(7.dp)) {
                val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                val sourceSpace = sourceBadgeWidth + (if (app.hasStoreConfig) 18 else 0) + (if (hasPriceBadge(app.catalogPrice)) 20 else 0) + 6
                val statusWidth = maxWidth - sourceSpace.dp
                body(statusWidth < 78.dp * fontScale, statusWidth >= 106.dp * fontScale, Modifier.fillMaxSize())
            }
        } else {
            body(false, false, Modifier.fillMaxSize().padding(7.dp))
        }
    }
}

@Composable
private fun CompactBetaChannel(showText: Boolean) {
    if (showText) CardDependencyBadge("beta", compact = true)
    else {
        val (bg, ink) = shizukuBadgeColors("beta")
        Icon(Icons.Default.Android, contentDescription = stringResource(R.string.catalog_section_beta), tint = ink,
            modifier = Modifier.size(17.dp).background(bg, CircleShape).padding(2.dp))
    }
}

/** Leave room for the labeled Shizuku pill; the channel can move to the top row on narrow cards. */
@Composable
private fun CompactBetaBadges(showChannel: Boolean, showBetaText: Boolean) {
    val (dependencyBg, dependencyInk) = shizukuBadgeColors("unclassified")
    val dependencyDescription = stringResource(R.string.shizuku_unclassified)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false)
                .clearAndSetSemantics { contentDescription = dependencyDescription }
                .clip(RoundedCornerShape(7.dp))
                .background(dependencyBg)
                .padding(horizontal = 3.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(painterResource(R.drawable.ic_shizuku_dependency),
                contentDescription = null, tint = dependencyInk, modifier = Modifier.size(10.dp))
            Text(stringResource(R.string.catalog_beta_dependency_short), color = dependencyInk,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 13.sp),
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (showChannel) CompactBetaChannel(showBetaText)
    }
}

@Composable
private fun CompactMetric(value: String, icon: ImageVector, label: String) {
    val (background, foreground) = when {
        value == "—" -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.onSurfaceVariant
        icon == Icons.Default.Star -> Color(0xFFFFECC2) to Color(0xFF5C3512)
        else -> Color(0xFFD7ECFF) to Color(0xFF123E60)
    }
    Row(
        modifier = Modifier.clip(CircleShape).background(background)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = foreground,
            modifier = Modifier.size(11.dp))
        Text(value, maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = foreground,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 12.sp),
            softWrap = false)
    }
}
