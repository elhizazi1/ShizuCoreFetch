package xyz.siwane.shizucorefetch.data

import xyz.siwane.shizucorefetch.BuildConfig

object StoreConfig {
    val SEARCH_TOPICS = listOf("shizuku", "shizucorefetch")
    const val FASTLANE_METADATA_PATH = "fastlane/metadata/android/en-US"
    const val COMMENTS_ISSUE_LABEL = "shizu-store-comments"
    const val ADMIN_USERNAME = "elhizazi1"

    // المستودع المركزي الوحيد لاستضافة تعليقات وتفاعلات متجر CoreFetch.
    // كل التعليقات/الردود/الريأكشنات تُنشر هنا حصرياً، وليس فـ مستودعات المطورين الخارجية.
    const val CENTRAL_REVIEWS_OWNER = "elhizazi1"
    val CENTRAL_REVIEWS_REPO = BuildConfig.REVIEWS_REPO
    const val REVIEW_ISSUE_LABEL = "App Review"

    // صيغة عنوان الـ issue المركزي: "AppName [packageName]"
    fun reviewIssueTitle(appName: String, packageName: String): String = "$appName [$packageName]"
}
