package xyz.siwane.shizucorefetch.data

import android.content.Context

/** No AI key storage or key access exists in the FOSS edition. */
@Suppress("UNUSED_PARAMETER")
class GeminiKeyStore(context: Context) {
    fun getKeys(): List<String> = emptyList()
    fun addKeys(newKeys: List<String>): Int = 0
    fun removeKey(key: String) = Unit
    fun clearAllKeys() = Unit
    fun hasKey(): Boolean = false
    fun hasReachedMax(): Boolean = true
    companion object { const val MAX_KEYS = 0 }
}
