package xyz.siwane.shizucorefetch.data

import java.util.Locale

/** Preserve legacy one-segment documents; repository IDs can contain a slash. */
internal object AppBanKeys {
    fun normalize(id: String) = id.trim().lowercase(Locale.ROOT)
    fun document(id: String): String {
        val clean = normalize(id)
        return if ('/' !in clean) clean else "cf1~" + clean.encodeToByteArray().joinToString("") {
            (it.toInt() and 255).toString(16).padStart(2, '0')
        }
    }
    fun listingId(docId: String, recordedAppId: String?): String =
        recordedAppId?.takeIf { it.isNotBlank() && document(it) == docId }
            ?.let(::normalize) ?: normalize(docId)
}
