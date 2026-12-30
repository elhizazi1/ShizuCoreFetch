package xyz.siwane.shizucorefetch.data

import com.squareup.moshi.JsonClass

/**
 * إصدار واحد من إصدارات التطبيق (يُستخدم لأحدث إصدار وللسجل السابق).
 * يطابق بنية release_history المبنية في GAS من نفس استجابة /releases (بدون طلبات إضافية).
 */
@JsonClass(generateAdapter = true)
data class ReleaseInfo(
    val versionCode: Long = 0,
    val versionName: String = "",
    val versionTag: String = "",
    val apkUrl: String = "",
    val apkSize: Long = 0,
    val releasedAt: String = "",
    val releaseNotes: String = ""
)

/**
 * يطابق تمامًا كل حقل يُخرجه GAS (updateStoreData -> buildAppsList) في shizuku_pro_store_data.json
 * الذي يعرضه الوركر على corefetch.siwane.xyz. التطبيق هنا "مرآة" لهذا الملف: لا يُعاد حساب أو تخمين
 * أي شيء لم يصرّح به الباكند صراحة.
 *
 * كل الحقول لها قيمة افتراضية آمنة حتى لا ينهار التحليل (parsing) إن غاب حقل ما مستقبلاً.
 */
@JsonClass(generateAdapter = true)
data class StoreAppDto(
    val id: String = "",
    val name: String = "",
    val added_at: Long? = 0L, // 👈 هذا هو السطر المطلوب إضافته
    val developer: String = "",
    val description: String = "",
    val descriptionAr: String = "",
    val category: String = "",
    val categoryAr: String = "",
    val iconUrl: String = "",
    val bannerUrl: String = "",
    val bannerUrlAr: String = "",
    val downloadUrl: String = "",
    val appWebsite: String = "",
    val developerBanner: String = "",
    val developerMessage: String = "",
    val developerNameAr: String = "",
    val developerMessageAr: String = "",
    val has_ads_flag: Boolean = false,
    val adApproved: Boolean = true,
    val hasJsonStore: Boolean = false,
    val stars: Int = 0,
    val downloads: Int = 0,
    val updated_at: String = "",
    val data_source: String = "readme",
    // ==================== حقول أُضيفت لاحقًا في GAS (اختيارية بالكامل) ====================
    val longDescription: String = "",
    val descriptionFormat: String = "txt", // txt | md | html
    val packageName: String = "",
    val featuredTier: Int? = null, // 0 = json+توبيك shizucorefetch، 1 = json فقط، null = بدون بانر مميز
    val shizukuKind: String = "",
    val shizukuVerification: String = "",
    val requiresShizuku: Boolean = false, // <-- تمت الإضافة هنا لتطابق الباكند
    val apkUrl: String = "",
    val apkSize: Long = 0,
    val versionCode: Long = 0,
    val versionName: String = "",
    val versionTag: String = "",
    val releasedAt: String = "",
    val releaseNotes: String = "",
    val sectionKind: String = "stable",
    val catalogPrice: String = "",
    val topics: List<String> = emptyList(),
    val reproStatus: String = "",
    val reproSource: String = "",
    val reproUrl: String = "",
    val releaseChoices: List<CatalogReleaseChoice> = emptyList(),
    val repository: String = "",
    val providerKind: String = "",
    val embeddedIconUrl: String = "",
    val starsReported: Boolean = false,
    val downloadsReported: Boolean = false,
    val catalogScreenshots: List<String> = emptyList(),
    val publisherDetails: Map<String, StoreLocaleOverride> = emptyMap(),
    val fastlaneDescriptions: Map<String, StoreLocaleOverride> = emptyMap(),
    val catalogSourceType: String = "",
    val catalogListingSource: String = "",
    val catalogLicense: String = "",
    val catalogDeveloperProfile: StoreDeveloperInfo? = null,
    val catalogSourceUrl: String = ""
    // previousReleases انتقل إلى AppFullMetadata (?action=details) لتخفيف حجم
    // shizu_store_list.json (كان مكرر بلا داعي فالشاشة الرئيسية).
)


/** A package/source/device-specific release, independent from the card's primary edition. */
@JsonClass(generateAdapter = true)
data class CatalogReleaseChoice(
    val id: String = "",
    val packageName: String = "",
    val label: String = "",
    val source: String = "",
    val device: String = "unknown",
    val channel: String = "stable",
    val apkUrl: String = "",
    val playUrl: String = "",
    val versionTag: String = "",
    val versionName: String = "",
    val versionCode: Long = 0,
    val apkSize: Long = 0,
    val signerSha256: List<String> = emptyList(),
    val apkDownloads: Int? = null,
    val manifestPermissions: List<ManifestPermission>? = null,
    val minSdkVersion: Int = 0,
    val targetSdkVersion: Int = 0
)
