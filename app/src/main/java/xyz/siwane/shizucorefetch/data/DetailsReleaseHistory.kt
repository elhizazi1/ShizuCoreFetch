package xyz.siwane.shizucorefetch.data

import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray

/** History is descriptive. It never supplies a release to the update/install resolver. */
internal object DetailsReleaseHistory {
    const val PREVIEW_COUNT = 4
    private const val MAX_RELEASES = 24
    private const val REQUEST_RELEASES = 12
    private const val MAX_JSON = 4L * 1024 * 1024
    private const val MAX_APK = 350L * 1024 * 1024
    private val skipAsset = Regex("(?:^|[._+-])(?:debug|unsigned|test(?:[-_.]?only)?|androidtest|split|bundle)(?=[._+-]|$)", RegexOption.IGNORE_CASE)
    private val beta = Regex("(?:^|[^a-z])(?:alpha|beta|pre[-_.]?release|preview|rc|nightly|snapshot|canary|dev|experimental)(?=[^a-z]|$)", RegexOption.IGNORE_CASE)
    private val fileVersion = Regex("(?:^|[._+-])v?[0-9]+(?:[._-][0-9]+)+(?:[-_.]?(?:alpha|beta|rc)[._-]?[0-9]*)?(?=[._+-]|$)")
    private val repoPart = Regex("[A-Za-z0-9_.-]{1,100}")
    private val digestPattern = Regex("sha256:[a-fA-F0-9]{64}")
    private val budget = CatalogGitHubRequestBudget(perHour = 12, perMinute = 4)
    private val cache = CatalogMetricCache<List<Row>>(canStart = budget::tryTake)
    private val http = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .callTimeout(12, TimeUnit.SECONDS).build()

    data class Row(val release: ReleaseInfo, val sha256: String = "", val experimental: Boolean = false)
    private fun fileFamily(file: String): String = file.lowercase(Locale.ROOT).removeSuffix(".apk")
        .replace(fileVersion, "").replace(Regex("[._+-]+"), "-").trim('-')
    private fun repoSlug(part: String) = repoPart.matches(part) && part !in setOf(".", "..")

    fun canonicalTag(tag: String): String = tag.trim().replace(Regex("^[vV](?=[0-9])"), "")
    fun catalogRow(row: Row, current: Row?): Boolean =
        current != null && canonicalTag(row.release.versionTag) == canonicalTag(current.release.versionTag)

    /** Chronology is based on publication, not tag text, commit date or catalog position. */
    private val publishedDate = Regex("""(\d{4}-\d{2}-\d{2})(?:T(\d{2}:\d{2}:\d{2})(?:\.(\d{1,9}))?(Z|[+-](?:[01]\d|2[0-3]):?[0-5]\d)?)?""")

    private fun publicationMillis(value: String): Long? {
        val match = publishedDate.matchEntire(value.trim()) ?: return null
        val (day, time, fraction, zone) = match.destructured
        // Use an API 24-compatible formatter and do not let a device time zone change the order.
        val offset = zone.takeIf { it.startsWith('+') || it.startsWith('-') }?.replace(":", "") ?: "+0000"
        val text = "${day}T${time.ifBlank { "00:00:00" }}.${fraction.take(3).padEnd(3, '0')}$offset"
        return runCatching {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.ROOT).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(text)?.time
        }.getOrNull()
    }

    fun latestPublished(rows: List<Row>): Row? = rows.firstOrNull { publicationMillis(it.release.releasedAt) != null }

    fun experimental(choice: CatalogReleaseChoice): Boolean =
        choice.channel == "beta" || beta.containsMatchIn(choice.versionTag) ||
            beta.containsMatchIn(choice.apkUrl.substringBefore('?').substringAfterLast('/'))

    fun visibleEditions(choices: List<CatalogReleaseChoice>): List<CatalogReleaseChoice> =
        choices.filter { it.apkUrl.isNotBlank() || it.playUrl.isNotBlank() }
            .distinctBy { it.apkUrl.ifBlank { it.playUrl } }.takeIf { it.size > 1 }.orEmpty()

    fun anchor(owner: String, repo: String, packageName: String, active: CatalogReleaseChoice?,
        choices: List<CatalogReleaseChoice>): CatalogReleaseChoice? {
        if (owner.isBlank() || repo.isBlank() || packageName.isBlank()) return null
        if (active != null && (active.source != "github" || active.packageName != packageName)) return null
        return (listOfNotNull(active) + choices).firstOrNull { c ->
            val id = CatalogGitHubStats.assetIdentity(c.apkUrl)
            val sameDevice = active == null || CatalogEditionPolicy.device(c) == CatalogEditionPolicy.device(active)
            c.source == "github" && sameDevice && c.packageName == packageName &&
                id?.owner.equals(owner, true) && id?.repo.equals(repo, true)
        }
    }

    private fun trustedAsset(owner: String, repo: String, tag: String, url: String): CatalogGitHubStats.Asset? =
        CatalogGitHubStats.assetIdentity(url)?.takeIf {
            it.owner.equals(owner, true) && it.repo.equals(repo, true) && it.tag == tag &&
                !skipAsset.containsMatchIn(it.file)
        }

    fun eligibleDownload(owner: String, repo: String, item: Row, anchor: CatalogReleaseChoice): Boolean {
        val asset = trustedAsset(owner, repo, item.release.versionTag, item.release.apkUrl) ?: return false
        val reference = CatalogGitHubStats.assetIdentity(anchor.apkUrl) ?: return false
        return anchor.source == "github" && reference.owner.equals(owner, true) && reference.repo.equals(repo, true) &&
            fileFamily(reference.file) == fileFamily(asset.file) && item.release.apkSize in 1..MAX_APK &&
            (experimental(anchor) || !(item.experimental || beta.containsMatchIn(asset.file) || beta.containsMatchIn(asset.tag)))
    }

    // Legacy CoreFetch metadata can recover a historical APK during GitHub throttling,
    // but only its package-matched, same-repository, same-file-family URL can be saved.
    fun legacyRows(owner: String, repo: String, packageName: String, anchor: CatalogReleaseChoice?,
        metadata: AppFullMetadata?, allowPreview: Boolean): List<Row> {
        if (packageName.isBlank() || metadata?.packageName != packageName) return emptyList()
        return metadata.previousReleases.take(MAX_RELEASES).mapNotNull { release ->
            val tag = release.versionTag
            if (tag.isBlank() || tag.length > 128 || tag.any(Char::isISOControl)) return@mapNotNull null
            val candidate = Row(release, experimental = beta.containsMatchIn(tag) ||
                beta.containsMatchIn(release.apkUrl.substringAfterLast('/')))
            if (candidate.experimental && !allowPreview) return@mapNotNull null
            if (anchor?.packageName == packageName && eligibleDownload(owner, repo, candidate, anchor)) candidate
            else candidate.copy(release = release.copy(apkUrl = "", apkSize = 0))
        }
    }

    fun merge(current: Row?, remote: List<Row>, legacy: List<ReleaseInfo>, legacyVerified: List<Row> = emptyList()): List<Row> {
        val rows = LinkedHashMap<String,Row>()
        val currentKey = current?.release?.versionTag?.let(::canonicalTag)
        // The matching GitHub release is authoritative for this tag's publication date.
        val remoteDates = remote.mapNotNull { row ->
            val date = row.release.releasedAt
            if (publicationMillis(date) != null) canonicalTag(row.release.versionTag) to date else null
        }.toMap()
        (listOfNotNull(current) + remote + legacyVerified + legacy.map { Row(it.copy(apkUrl = "", apkSize = 0)) }).forEach { row ->
            val k = canonicalTag(row.release.versionTag)
            if (k.isBlank()) return@forEach
            val prior = rows[k]
            if (prior == null) {
                rows[k] = row
            } else {
                val primary = if (k != currentKey && prior.release.apkUrl.isBlank() && row.release.apkUrl.isNotBlank()) row else prior
                rows[k] = primary.copy(release = primary.release.copy(
                    releaseNotes = prior.release.releaseNotes.ifBlank { row.release.releaseNotes },
                    releasedAt = remoteDates[k] ?: prior.release.releasedAt.takeIf { publicationMillis(it) != null }
                        ?: row.release.releasedAt.ifBlank { prior.release.releasedAt }
                ))
            }
        }
        return rows.values.sortedByDescending { publicationMillis(it.release.releasedAt) ?: Long.MIN_VALUE }.take(MAX_RELEASES)
    }

    internal fun decode(data: JSONArray, owner: String, repo: String, anchor: CatalogReleaseChoice): List<Row> {
        val rows = buildList {
            for (i in 0 until minOf(data.length(), MAX_RELEASES)) {
                val release = data.optJSONObject(i) ?: continue
                val tag = (release.opt("tag_name") as? String).orEmpty()
                if (release.optBoolean("draft") || tag.isBlank() || tag.length > 128 || tag.any(Char::isISOControl)) continue
                val preview = release.optBoolean("prerelease") || beta.containsMatchIn(tag)
                if (preview && !experimental(anchor)) continue
                val text = (release.opt("body") as? String).orEmpty().take(10_000)
                val time = (release.opt("published_at") as? String).orEmpty().take(40)
                val skeleton = Row(ReleaseInfo(versionTag = tag, releasedAt = time, releaseNotes = text), experimental = preview)
                val assets = release.optJSONArray("assets")
                if (assets != null && assets.length() > 0 && (0 until minOf(assets.length(), 250)).none {
                    assets.optJSONObject(it)?.optString("name")?.endsWith(".apk", true) == true
                }) continue
                val matching = buildList {
                    for (j in 0 until minOf(assets?.length() ?: 0, 100)) {
                        val item = assets?.optJSONObject(j) ?: continue
                        if (item.optString("state") != "uploaded") continue
                        val name = item.optString("name")
                        val url = item.optString("browser_download_url")
                        val id = trustedAsset(owner, repo, tag, url) ?: continue
                        if (id.file != name) continue
                        val apk = skeleton.copy(
                            release = skeleton.release.copy(apkUrl = url, apkSize = item.optLong("size", 0)),
                            sha256 = item.optString("digest").takeIf(digestPattern::matches)?.substringAfter(':')
                                ?.lowercase(Locale.ROOT).orEmpty(),
                            experimental = preview || beta.containsMatchIn(name)
                        )
                        if (eligibleDownload(owner, repo, apk, anchor)) add(apk)
                    }
                }
                // Don't guess if release assets have indistinguishable names.
                add(matching.distinctBy { it.release.apkUrl }.singleOrNull() ?: skeleton)
            }
        }
        return rows.sortedByDescending { publicationMillis(it.release.releasedAt) ?: Long.MIN_VALUE }.distinctBy { canonicalTag(it.release.versionTag) }
    }

    private fun key(owner: String, repo: String, anchor: CatalogReleaseChoice) =
        "${owner.lowercase(Locale.ROOT)}/${repo.lowercase(Locale.ROOT)}|${anchor.id}|${anchor.apkUrl}|${anchor.channel}"

    fun peek(owner: String, repo: String, anchor: CatalogReleaseChoice): List<Row>? =
        cache.peek(key(owner, repo, anchor))

    suspend fun read(owner: String, repo: String, anchor: CatalogReleaseChoice): List<Row>? {
        if (!repoSlug(owner) || !repoSlug(repo) || DetailsReleaseHistory.anchor(owner, repo, anchor.packageName, anchor, emptyList()) == null) return null
        val url = HttpUrl.Builder().scheme("https").host("api.github.com")
            .addPathSegment("repos").addPathSegment(owner).addPathSegment(repo).addPathSegment("releases")
            .addQueryParameter("per_page", REQUEST_RELEASES.toString()).build()
        return cache.load(key(owner, repo, anchor)) {
            suspendCancellableCoroutine { continuation ->
                val call = http.newCall(Request.Builder().url(url)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "CoreFetch Android").build())
                continuation.invokeOnCancellation { call.cancel() }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        if (continuation.isActive) continuation.resume(null)
                    }
                    override fun onResponse(call: Call, response: Response) {
                        val result = runCatching {
                            response.use {
                                budget.observe(it.code, it.header("x-ratelimit-remaining")?.toIntOrNull(),
                                    it.header("x-ratelimit-reset")?.toLongOrNull(), it.header("retry-after")?.toLongOrNull())
                                if (!it.isSuccessful) return@use null
                                val body = it.body ?: return@use null
                                val source = body.source()
                                if (body.contentLength() > MAX_JSON || source.request(MAX_JSON + 1)) return@use null
                                decode(JSONArray(source.readUtf8()), owner, repo, anchor)
                            }
                        }.getOrNull()
                        if (continuation.isActive) continuation.resume(result)
                    }
                })
            }
        }
    }
}
