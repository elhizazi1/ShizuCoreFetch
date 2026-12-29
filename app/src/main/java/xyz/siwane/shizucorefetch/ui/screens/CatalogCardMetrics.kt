package xyz.siwane.shizucorefetch.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import xyz.siwane.shizucorefetch.data.CatalogGitHubStats

internal data class CatalogCardMetrics(
    val stars: String?,
    val downloads: String?,
    val modifier: Modifier
)

/** Guests fetch metrics only for a card that actually rests inside a clipped viewport. */
@Composable
internal fun rememberCatalogCardMetrics(
    app: DummyApp,
    apkUrl: String = app.apkUrl,
    versionTag: String = app.versionTag
): CatalogCardMetrics {
    val wantStars = !app.starsReported
    val hasExactGitHubApk = remember(apkUrl) { CatalogGitHubStats.assetIdentity(apkUrl) != null }
    val reportedStars = app.stars.takeIf { !wantStars && it.isNotBlank() && it != "-" }
    val exactCount = app.releaseChoices.firstOrNull { apkUrl.isNotBlank() && it.apkUrl == apkUrl }?.apkDownloads
    val reportedDownloads = exactCount?.let { if (it == 0) "0" else formatCompactNumber(it) }
        ?: app.downloads.takeIf { app.downloadsReported && apkUrl == app.apkUrl && it.isNotBlank() && it != "-" }
    val wantDownloads = reportedDownloads == null && hasExactGitHubApk
    if ((!wantStars && !wantDownloads) || app.repoOwner.isBlank() || app.repoName.isBlank()) {
        return CatalogCardMetrics(reportedStars, reportedDownloads, Modifier)
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var foreground by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            foreground = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    var visible by remember(app.appId) { mutableStateOf(false) }
    var fetched by remember(app.repoOwner, app.repoName, versionTag, apkUrl) {
        mutableStateOf(CatalogGitHubStats.peek(app.repoOwner, app.repoName, versionTag, apkUrl))
    }
    LaunchedEffect(visible, foreground, app.repoOwner, app.repoName, versionTag, apkUrl, wantStars, wantDownloads) {
        if (!visible || !foreground) return@LaunchedEffect
        // No requests for lazily precomposed neighbors, or for flings past a card.
        delay(120)
        coroutineScope {
            if (wantDownloads) launch {
                val count = CatalogGitHubStats.read(
                    app.repoOwner, app.repoName, versionTag, apkUrl, wantStars = false, wantDownloads = true
                ).apkDownloads
                if (count != null) fetched = fetched.copy(apkDownloads = count)
            }
            if (wantStars) launch {
                val count = CatalogGitHubStats.read(
                    app.repoOwner, app.repoName, versionTag, apkUrl, wantStars = true, wantDownloads = false
                ).stars
                if (count != null) fetched = fetched.copy(stars = count)
            }
        }
    }

    val watch = Modifier.onGloballyPositioned { coordinates ->
        if (!coordinates.isAttached) {
            visible = false
        } else {
            val bounds = coordinates.boundsInWindow()
            val fullArea = coordinates.size.width.toFloat() * coordinates.size.height
            visible = fullArea > 0f && bounds.width * bounds.height >= fullArea * 0.28f
        }
    }
    return CatalogCardMetrics(
        stars = reportedStars ?: fetched.stars?.let { if (it == 0) "0" else formatCompactNumber(it) },
        downloads = reportedDownloads ?: fetched.apkDownloads?.let { if (it == 0) "0" else formatCompactNumber(it) },
        modifier = watch
    )
}
