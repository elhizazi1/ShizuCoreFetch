package xyz.siwane.shizucorefetch.data

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Android adapter for the same public snapshot read by the CoreFetch web storefront. */
internal object CoreFetchCatalog {
    const val ORIGIN = xyz.siwane.shizucorefetch.BuildConfig.COREFETCH_ORIGIN
    const val ENDPOINT = "$ORIGIN/catalog.json"
    const val SUPPLEMENT = "$ORIGIN/"
    private val pendingMarker = Regex("""<script\s+type="application/json"\s+id="cfPendingData"\s*>([^<]*)</script>""")
    private val appId = Regex("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z0-9_]+)+")
    private val repoId = Regex("[A-Za-z0-9-]+/[A-Za-z0-9_.-]+")
    private val digest = Regex("[0-9a-f]{64}")
    private val gitlabPath = Regex("/[A-Za-z0-9_.-]+(?:/[A-Za-z0-9_.-]+)+")
    private val prices = setOf("free", "iap", "paid")
    private val editions = setOf("tv", "phone", "mobile", "play", "github", "fdroid", "foss", "rustore", "home", "nolicense", "licensed")
    private val titleEdition = Regex(" (?:android tv|smart tv|tv|phone|mobile|google play|play|git ?hub|f droid|fdroid|foss|rustore)$")
    private val tv = Regex("(?:^|[._-])(?:tv|androidtv|leanback)(?=[._-]|$)", RegexOption.IGNORE_CASE)
    private val phone = Regex("(?:^|[._-])(?:phone|mobile|handheld)(?=[._-]|$)", RegexOption.IGNORE_CASE)
    private val prerelease = Regex("(?:^|[^a-z])(?:alpha|beta|rc|preview|nightly|canary|snapshot|experimental|dev)(?=[^a-z]|$)", RegexOption.IGNORE_CASE)
    private val invalidAsset = Regex("(?:^|[._-])(?:debug|unsigned|test-only)(?=[._-]|$)", RegexOption.IGNORE_CASE)

    data class Snapshot(val generatedAt: String, val apps: List<StoreAppDto>, val hasSupplement: Boolean)
    data class Base(val generatedAt: String, val apps: List<StoreAppDto>, val publishedPackages: Set<String>,
        val blockedAppIds: Set<String> = emptySet())

    private fun supplemental(html: String?, generation: String): JSONObject? = if (generation.isEmpty()) null else html?.let {
        pendingMarker.find(it)?.groupValues?.get(1)?.let { body -> runCatching { JSONObject(body) }.getOrNull() }
    }?.takeIf { reviewNotNewer(it.str("generatedAt"), generation) }

    private val isoTime = Regex("""(\d{4})-(\d\d)-(\d\d)T(\d\d):(\d\d):(\d\d)(?:\.(\d{1,9}))?(Z|[+-]\d\d:\d\d)""")

    // Epoch milliseconds of an ISO-8601 timestamp, or null. Does not use java.time (minSdk 24).
    private fun epochMillis(text: String): Long? {
        val m = isoTime.matchEntire(text) ?: return null
        val g = m.groupValues
        val cal = java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC")).apply {
            isLenient = false
            clear()
            set(g[1].toInt(), g[2].toInt() - 1, g[3].toInt(), g[4].toInt(), g[5].toInt(), g[6].toInt())
        }
        val base = runCatching { cal.timeInMillis }.getOrNull() ?: return null
        val offset = g[8].takeIf { it != "Z" }?.let {
            (if (it[0] == '-') -1 else 1) * (it.substring(1, 3).toLong() * 60 + it.substring(4, 6).toLong()) * 60_000
        } ?: 0L
        return base - offset
    }

    // Same rule as the web store: the review lists must not be newer than the catalog. Fast release batches
    // refresh catalog.json between full scans, so the two timestamps are normally not identical.
    private fun reviewNotNewer(review: String, catalog: String): Boolean {
        if (review == catalog) return true
        val reviewed = epochMillis(review) ?: return false
        val current = epochMillis(catalog) ?: return false
        return reviewed <= current
    }

    fun decode(catalog: String, companionHtml: String?): Snapshot =
        mergeSupplement(decodeBase(catalog), companionHtml)

    fun decodeBase(catalog: String, requireModeration: Boolean = false): Base {
        val data = JSONObject(catalog)
        require(data.optInt("schemaVersion") == 1) { "Unsupported CoreFetch catalog" }
        val generation = data.str("generatedAt")
        val blocked = if (requireModeration) FossCatalogPolicy.blockedAppIds(data) else emptySet()
        val rawApps = data.getJSONArray("apps")
        val providers = data.optJSONArray("providers").objects(100).mapNotNull { card(it, "provider") }
            .distinctBy { it.id }.sortedBy { if (it.providerKind == "official") 0 else 1 }
        val providerIds = providers.map { it.repository.lowercase(Locale.ROOT) to it.packageName }.toSet()
        val stable = rawApps.objects(20_000).mapNotNull { card(it, "stable") }
            .filterNot { (it.repository.lowercase(Locale.ROOT) to it.packageName) in providerIds }
        require(rawApps.length() == 0 || stable.isNotEmpty() || providers.isNotEmpty()) { "Invalid CoreFetch catalog entries" }
        val pulseAnchors = stable.filter { it.packageName == "com.umutk.pulse" }
            .mapNotNull(::pulseSignature).toSet()
        val groups = stable.groupBy { app ->
            pulseSignature(app)?.takeIf { it in pulseAnchors }?.let { listOf("xumutkx/pulse", "verified-pulse-family", it) }
                ?: family(app)
        }
        val repos = HashSet<String>()
        val stableApps = groups.values.map { rows ->
            val ordered = rows.sortedWith(compareBy({ edition(it.packageName).second?.let { e -> if (e in setOf("home", "nolicense", "licensed")) 5 else if (e=="tv") 4 else if (e in setOf("phone", "mobile")) 1 else 2 } ?: 0 }, { it.packageName }))
            val first = ordered.first()
            val id = if (first.repository.isNotBlank() && repos.add(first.repository.lowercase(Locale.ROOT))) first.id
                else if (first.repository.isBlank()) first.id else first.id + ":" + first.packageName
            first.copy(id = id, releaseChoices = ordered.flatMap { it.releaseChoices }.distinctBy { it.id })
        }
        return Base(generation, FossCatalogPolicy.filter((stableApps + providers).distinctBy { it.id }, blocked),
            stable.map { it.packageName }.toHashSet(), blocked)
    }

    fun mergeSupplement(base: Base, companionHtml: String?): Snapshot {
        val supplement = supplemental(companionHtml, base.generatedAt)
            ?: return Snapshot(base.generatedAt, base.apps, false)
        val pending = supplement.optJSONArray("apps").objects(1_000)
            .filter { it.optBoolean("pendingReview") }
            .mapNotNull { card(it, "pending") }.filterNot { it.packageName in base.publishedPackages }
        // Apps with the Shizuku topic and an APK whose dependency type is not confirmed yet. Same "pending"
        // presentation (download to library, never a silent install) with their own icon, data and download.
        val unconfirmed = supplement.optJSONArray("unconfirmedApps").objects(600)
            .mapNotNull { card(it.put("pendingReview", true).put("unconfirmed", true), "pending") }
            .filterNot { it.packageName in base.publishedPackages }
        val beta = supplement.optJSONArray("betaApps").objects(300)
            .filter { it.optBoolean("betaRelease") }
            .mapNotNull { card(it, "beta") }.filter { it.apkUrl.isNotEmpty() }
        // A project whose only APK is a pre-release also arrives as an unconfirmed row with nothing to
        // download. The beta card already covers it, so drop the empty duplicate.
        val betaPackages = beta.map { it.repository.lowercase(Locale.ROOT) to it.packageName }.toSet()
        val waiting = (pending + unconfirmed).filterNot { card ->
            card.releaseChoices.isEmpty() &&
                (card.repository.lowercase(Locale.ROOT) to card.packageName) in betaPackages
        }
        val rows = (base.apps + waiting + beta).distinctBy { it.id }
            .distinctBy { if (it.sectionKind == "pending") "p:" + it.packageName else it.id }
        return Snapshot(base.generatedAt, FossCatalogPolicy.filter(rows, base.blockedAppIds), true)
    }

    /** (status, source, proof url) of an optional `reproducible` object, or null. Only "verified" and "declared" are accepted. */
    internal fun reproducible(obj: JSONObject?): Triple<String, String, String>? {
        obj ?: return null
        val status = obj.str("status").takeIf { it == "verified" || it == "declared" } ?: return null
        val source = obj.str("source").trim().takeIf { it.length in 1..40 && it.none(Char::isISOControl) } ?: return null
        val url = obj.str("url").takeIf { it.startsWith("https://") && it.length <= 300 && it.none(Char::isWhitespace) }.orEmpty()
        return Triple(status, source, url)
    }

    private fun card(row: JSONObject, section: String): StoreAppDto? {
        val pkg = row.str("package").takeIf(appId::matches) ?: return null
        val repo = row.str("repository").takeIf { repoId.matches(it) && it.substringAfterLast('/') !in listOf(".", "..") }.orEmpty()
        val repro = reproducible(row.optJSONObject("reproducible"))
        val providerKind = row.str("providerKind").takeIf { it in listOf("official", "fork") }.orEmpty()
        if (section == "provider" && (providerKind.isEmpty() || repo.isEmpty())) return null
        val key = repo.lowercase(Locale.ROOT).ifBlank { "package:$pkg" }
        val id = if (section == "stable") key else "$section:$key:$pkg"
        val source = row.str("distribution").takeIf { it in setOf("fdroid", "izzy", "google_play", "gitlab") } ?: "github"
        val role = when (row.str("shizukuRole")) {
            "mandatory", "primary" -> "primary"
            "optional" -> "optional"
            "secondary" -> "secondary"
            else -> ""
        }
        val developerVerified = row.optBoolean("publisherMetadataMatched")
        val taggedVersion = row.first("releaseTag", "versionName", "version")
        val versionName = row.first("versionName", "version", "releaseTag")
        val published = row.str("publishedAt")
        val channel = if (section == "provider" && row.str("providerChannel") == "rc") "beta"
            else if (section in listOf("pending", "beta")) section else "stable"
        val choices = buildList {
            if (!row.optBoolean("downloadReview")) {
                asset(row.optJSONObject("apk"), pkg, repo, source, channel, taggedVersion, versionName, row.num("versionCode"))?.let { add(it) }
                for (variant in row.optJSONArray("variants").objects(40)) {
                    asset(variant, pkg, repo, source, channel, taggedVersion, versionName, row.num("versionCode"))?.let { add(it) }
                }
                for (alt in row.optJSONArray("otherDistributions").objects(4)) {
                    val store = alt.str("distribution")
                    if (store in setOf("fdroid", "izzy") && store != source) {
                        asset(alt.optJSONObject("apk"), pkg, repo, store, channel, alt.str("versionName"), alt.str("versionName"), alt.num("versionCode"))?.let { add(it) }
                    }
                }
            }
            if (section == "stable") row.optJSONObject("googlePlay")?.let { play ->
                val listing = play.str("package").takeIf(appId::matches).orEmpty()
                val playUrl = play.str("url").takeIf { listing.isNotEmpty() && it == "https://play.google.com/store/apps/details?id=$listing" }.orEmpty()
                if (playUrl.isNotEmpty()) add(CatalogReleaseChoice(id = "play:$listing", packageName = listing,
                    label = "Google Play", source = "google_play", device = device(listing, ""), channel = "stable", playUrl = playUrl))
            }
        }.distinctBy { it.id }
        val primary = choices.firstOrNull { it.source == source && it.apkUrl.isNotEmpty() }
        val repoUrl = if (repo.isNotBlank()) "https://github.com/$repo" else ""
        val webLink = uri(row.str("releaseUrl"))?.takeIf { u ->
            u.host in setOf("github.com", "f-droid.org", "apt.izzysoft.de", "play.google.com", "gitlab.com")
        }?.toString().orEmpty()
        val apkArt = uri(row.str("icon"))?.toString().orEmpty()
        val embedded = row.str("embeddedIcon").takeIf { it.length <= 16406 && it.startsWith("data:image/webp;base64,UklGR")
            && it.substringAfter(',').all { char -> char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9' || char in "+/=" } }.orEmpty()
        val stars = row.count("githubStars", "stargazers_count")
        val downloads = primary?.apkDownloads
        return StoreAppDto(id = id, name = row.first("name").ifBlank { pkg },
            added_at = timestamp(published), developer = row.first("providerPublisher").ifBlank { repo.substringBefore('/') },
            description = row.str("shortDescription"), category = row.str("category"), iconUrl = apkArt, embeddedIconUrl = embedded,
            bannerUrl = uri(row.str("banner"))?.toString().orEmpty(), downloadUrl = repoUrl.ifBlank { webLink.ifBlank { choices.firstOrNull()?.playUrl.orEmpty() } },
            stars = stars ?: 0, downloads = downloads ?: 0, starsReported = stars != null, downloadsReported = downloads != null,
            adApproved = false, hasJsonStore = developerVerified, updated_at = published,
            data_source = if (developerVerified) "corefetch_publisher" else "corefetch",
            longDescription = row.str("longDescription"), descriptionFormat = "md", packageName = pkg,
            topics = row.optJSONArray("topics")?.let { list ->
                (0 until minOf(list.length(), 12)).mapNotNull { i -> list.optString(i).takeIf { it.isNotBlank() && it.length <= 50 } }.distinct()
            }.orEmpty(),
            reproStatus = repro?.first.orEmpty(), reproSource = repro?.second.orEmpty(), reproUrl = repro?.third.orEmpty(),
            featuredTier = if (developerVerified && section == "stable") 1 else null,
            shizukuKind = role, shizukuVerification = if (section in listOf("pending","beta")) "pending" else "",
            requiresShizuku = role.isNotEmpty(), apkUrl = primary?.apkUrl.orEmpty(), apkSize = primary?.apkSize ?: 0,
            versionCode = primary?.versionCode ?: row.num("versionCode"), versionName = primary?.versionName.orEmpty().ifBlank { versionName },
            versionTag = taggedVersion, releasedAt = published, releaseNotes = row.str("changelog"),
            catalogScreenshots = row.optJSONArray("screenshots")?.let { screenshots ->
                (0 until minOf(screenshots.length(), 20)).mapNotNull { i ->
                    (screenshots.opt(i) as? String)?.let(::uri)?.toString()
                }.distinct()
            }.orEmpty(),
            publisherDetails = if (developerVerified) publisherDetails(row.optJSONObject("publisherDetails")) else emptyMap(),
            sectionKind = section, releaseChoices = choices, repository = repo, providerKind = providerKind,
            fastlaneDescriptions = fastlaneDescriptions(row.optJSONObject("fastlaneDescriptions")),
            catalogSourceType = row.str("sourceType"), catalogPrice = price(row),
            catalogListingSource = CatalogSourceFilters.listingSource(webLink), catalogSourceUrl = webLink,
            catalogLicense = row.str("license").take(120),
            catalogDeveloperProfile = if (developerVerified) developerProfile(row.optJSONObject("developerProfile")) else null)
    }

    private fun asset(value: JSONObject?, pkg: String, repo: String, source: String, channel: String,
        tag: String, versionName: String, code: Long): CatalogReleaseChoice? {
        val asset = value ?: return null
        val url = asset.str("download")
        val parsed = uri(url) ?: return null
        val name = parsed.path.substringAfterLast('/')
        if (!name.endsWith(".apk", true) || invalidAsset.containsMatchIn(name)) return null
        val path = parsed.path
        val allowed = when (source) {
            "github" -> parsed.host in setOf("objects.githubusercontent.com", "release-assets.githubusercontent.com") ||
                (parsed.host == "github.com" && repo.isNotBlank() && path.startsWith("/$repo/releases/download/", true)
                 && path.removePrefix("/").split('/').size == 6)
            "fdroid" -> parsed.host == "f-droid.org" && parsed.rawQuery == null &&
                Regex("/repo/${Regex.escape(pkg)}_[0-9]+\\.apk").matches(path)
            "izzy" -> parsed.host == "apt.izzysoft.de" && parsed.rawQuery == null &&
                Regex("/fdroid/repo/${Regex.escape(pkg)}_[0-9]+\\.apk").matches(path)
            "gitlab" -> parsed.host == "gitlab.com" && parsed.rawQuery == null && parsed.rawFragment == null &&
                parsed.port == -1 && !path.contains("..") && !path.contains("//") && gitlabPath.matches(path)
            else -> false
        }
        if (!allowed) return null
        val signatures = if (asset.str("signatureStatus") == "verified") {
            val set = asset.optJSONArray("signerSha256Set")
            List(minOf(set?.length() ?: 0, 8)) { set?.optString(it).orEmpty().lowercase(Locale.ROOT) }
                .filter(digest::matches).ifEmpty { listOf(asset.str("signerSha256")).filter(digest::matches) }.distinct()
        } else emptyList()
        val (minSdk, targetSdk) = DetailsData.sdkLevels(asset.opt("minSdkVersion"), asset.opt("targetSdkVersion"))
        return CatalogReleaseChoice(id = "$source:$pkg:$url", packageName = pkg, label = name, source = source,
            device = device(pkg, name), channel = if (channel == "stable" && (prerelease.containsMatchIn(tag) || prerelease.containsMatchIn(name))) "beta" else channel,
            apkUrl = url, versionTag = tag,
            versionName = asset.str("versionName").ifBlank { versionName }, versionCode = asset.num("versionCode").takeIf { it > 0 } ?: code,
            apkSize = asset.num("size"), signerSha256 = signatures,
            apkDownloads = if (source == "github") asset.count("downloadCount", "download_count") else null,
            manifestPermissions = parsePermissions(asset.optJSONArray("manifestPermissions")),
            minSdkVersion = minSdk, targetSdkVersion = targetSdk)
    }

    private fun parsePermissions(array: JSONArray?): List<ManifestPermission>? {
        if (array == null || array.length() > 256) return null
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: return null
                val name = item.str("name")
                if (!DetailsData.permissionName.matches(name)) return null
                val min = item.optInt("minSdk", 0)
                val max = item.optInt("maxSdk", 0)
                if (min !in setOf(0, 23) || max !in 0..65535) return null
                add(ManifestPermission(name, min, max))
            }
        }.distinct()
    }

    private fun publisherDetails(value: JSONObject?): Map<String, StoreLocaleOverride> {
        val obj = value ?: return emptyMap()
        return obj.keys().asSequence().take(24).mapNotNull { key ->
            if (!DetailsData.localeKey.matches(key)) return@mapNotNull null
            val item = obj.optJSONObject(key) ?: return@mapNotNull null
            key to StoreLocaleOverride(
                detailed_description = item.str("detailed_description").take(6000),
                short_description = item.str("short_description").take(280),
                banner_url = uri(item.str("banner_url"))?.toString(),
                icon_url = uri(item.str("icon_url"))?.toString(),
                developer_message = item.str("developer_message").take(1000),
                developer_name = item.str("developer_name").take(100),
                app_website = uri(item.str("app_website"))?.toString(),
                category = item.str("category").take(100),
                changelog = item.str("changelog").take(6000),
                changelog_version_name = item.str("changelog_version_name").take(100),
                changelog_version_code = item.num("changelog_version_code")
            )
        }.toMap()
    }

    private fun fastlaneDescriptions(value: JSONObject?): Map<String, StoreLocaleOverride> {
        val obj = value ?: return emptyMap()
        return obj.keys().asSequence().filter { it != "default" && DetailsData.localeKey.matches(it) }.take(36).mapNotNull { key ->
            val item = obj.optJSONObject(key) ?: return@mapNotNull null
            val short = item.str("shortDescription").take(280)
            val long = item.str("longDescription").take(6000)
            if (short.isEmpty() && long.isEmpty()) null
            else key to StoreLocaleOverride(short_description = short, detailed_description = long)
        }.toMap()
    }

    private fun developerProfile(value: JSONObject?): StoreDeveloperInfo? {
        val profile = value ?: return null
        fun url(key: String) = uri(profile.str(key))?.toString().orEmpty()
        val socialKeys = setOf("facebook", "instagram", "x", "twitter", "youtube", "github", "telegram")
        val declared = profile.optJSONObject("socials")
        val socials = if (declared == null) emptyMap() else socialKeys.mapNotNull { key ->
            uri(declared.str(key))?.let { key to it.toString() }
        }.toMap()
        return StoreDeveloperInfo(
            name = profile.str("name").take(100), banner_url = url("banner_url"),
            account_url = url("account_url"), website = url("website"),
            email = profile.str("email").takeIf { it.length <= 254 &&
                Regex("[A-Za-z0-9._+%-]+@[A-Za-z0-9.-]+[.][A-Za-z]{2,63}").matches(it) }.orEmpty(),
            portfolio = url("portfolio"), donate_url = url("donate_url"), socials = socials
        ).takeUnless { it == StoreDeveloperInfo() }
    }

    /** Developer-declared price wins over the automatically detected one. Anything else is "no label". */
    private fun price(row: JSONObject): String {
        val declared = row.optJSONObject("publisherDetails")?.optJSONObject("default")?.str("price").orEmpty()
        return declared.takeIf { it in prices } ?: row.str("detectedPrice").takeIf { it in prices }.orEmpty()
    }

    private fun uri(url: String): URI? {
        if (url.length !in 9..4096 || url.any { it.isWhitespace() || it == '\\' }) return null
        return runCatching { URI(url) }.getOrNull()?.takeIf { it.scheme == "https" && !it.host.isNullOrBlank()
            && it.rawUserInfo == null && it.port in listOf(-1, 443) && it.rawFragment == null }
    }

    private fun device(pkg: String, filename: String): String = when {
        pkg.substringAfterLast('.') in setOf("tv", "androidtv", "leanback") || tv.containsMatchIn(filename) -> "tv"
        pkg.substringAfterLast('.') in setOf("phone", "mobile", "handheld") || phone.containsMatchIn(filename) -> "phone"
        else -> "unknown"
    }

    private fun edition(pkg: String): Pair<String, String?> {
        val tail = pkg.substringAfterLast('.')
        var base = pkg.substringBeforeLast('.', "")
        if ('.' !in base || tail !in editions) return pkg to null
        // Strip stacked edition suffixes too (agency.carpediem.tv.home and agency.carpediem.tv share one base).
        while ('.' in base && base.substringAfterLast('.') in editions) base = base.substringBeforeLast('.')
        return base to tail
    }
    private fun pulseSignature(a: StoreAppDto): String? {
        if (!a.repository.equals("xumutkx/pulse", true)) return null
        val primary = a.releaseChoices.firstOrNull { it.apkUrl == a.apkUrl } ?: return null
        if (primary.signerSha256.isEmpty()) return null
        if (a.packageName !in setOf("com.umutk.pulse", "com.umutk.pulse.ai", "com.umutk.pulse.blackout")) {
            val module = Regex("com\\.umutk\\.pulse\\.([a-z][a-z0-9]{0,31})")
                .matchEntire(a.packageName)?.groupValues?.get(1) ?: return null
            if (module in setOf("test", "debug", "unsigned", "nightly", "snapshot") || a.versionTag.isBlank()) return null
            if (!Regex("Pulse-$module-[0-9]+(?:[.][0-9]+){1,5}[.]apk", RegexOption.IGNORE_CASE).matches(primary.label)) return null
            if (!primary.apkUrl.equals("https://github.com/xumutkx/pulse/releases/download/${a.versionTag}/${primary.label}", true)) return null
        }
        return primary.signerSha256.sorted().joinToString(",")
    }
    private fun family(a: StoreAppDto): List<String> {
        val repo = a.repository.lowercase(Locale.ROOT)
        val name = Normalizer.normalize(a.name, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
            .replace(Regex("[\\s\\[\\]():_–—-]+"), " ").trim().replace(titleEdition, "").trim()
        return if (repo.isNotEmpty() && name.isNotEmpty()) listOf(repo, edition(a.packageName).first, name)
        else listOf(a.packageName)
    }
    private fun JSONObject.count(vararg keys: String): Int? = keys.firstNotNullOfOrNull { key ->
        (opt(key) as? Number)?.toString()?.toLongOrNull()?.takeIf { it >= 0 }
            ?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt()
    }

    private fun JSONObject.str(key: String): String = (opt(key) as? String).orEmpty()
    private fun JSONObject.first(vararg keys: String): String = keys.firstNotNullOfOrNull { str(it).takeIf(String::isNotBlank) }.orEmpty()
    private fun JSONObject.num(key: String): Long = when (val v = opt(key)) {
        is Number -> v.toLong().coerceAtLeast(0)
        is String -> v.toLongOrNull()?.coerceAtLeast(0) ?: 0
        else -> 0
    }
    private fun JSONArray?.objects(limit: Int): List<JSONObject> = if (this == null) emptyList() else
        (0 until minOf(length(), limit)).mapNotNull(::optJSONObject)
    private fun timestamp(value: String): Long = if (value.length < 19) 0 else runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }.parse(value.take(19))?.time ?: 0
    }.getOrDefault(0)
}
