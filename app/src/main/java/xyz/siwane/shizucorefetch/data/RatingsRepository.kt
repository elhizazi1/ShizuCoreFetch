package xyz.siwane.shizucorefetch.data

/** ملخّص تقييم تطبيق واحد: المعدل الحقيقي من 5 نجوم، العدد الكلي، وتوزيع النجوم 1..5 */
data class AppRatingSummary(
    val average: Double = 0.0,
    val count: Int = 0,
    val distribution: Map<Int, Int> = emptyMap()
)
