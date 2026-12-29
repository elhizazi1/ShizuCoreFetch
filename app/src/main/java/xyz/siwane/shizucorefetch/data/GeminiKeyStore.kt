package xyz.siwane.shizucorefetch.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * تخزين آمن ومشفّر لمفاتيح Gemini API الشخصية للمستخدم (نفس نمط TokenStore.kt).
 * تدعم حتى 5 مفاتيح (من حسابات Google مختلفة)، مخزّنة كسلسلة واحدة مفصولة
 * بفاصلة داخل نفس entry المشفّر — بلا ما نزيد entries جداد فالـ prefs.
 *
 * المفاتيح لا تغادر الجهاز إلا فـ طلب مباشر بين هاتف المستخدم و Google، ولا
 * تمر عبر أي باكند أو سيرفر تابع للتطبيق.
 *
 * توافق مع النسخة القديمة: مفتاح واحد محفوظ من قبل (بلا فاصلة) كيتقرا تلقائياً
 * كـ "لائحة من عنصر واحد" بلا أي migration خاص.
 */
class GeminiKeyStore(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "shizu_secure_ai",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    /** لائحة المفاتيح المحفوظة حالياً (بدون تكرار، بحد أقصى MAX_KEYS). */
    fun getKeys(): List<String> {
        val raw = prefs.getString(KEY_GEMINI, null) ?: return emptyList()
        return raw.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(MAX_KEYS)
    }

    private fun saveKeys(keys: List<String>) {
        val cleaned = keys.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(MAX_KEYS)
        prefs.edit().putString(KEY_GEMINI, cleaned.joinToString(",")).apply()
    }

    /**
     * كتزيد مفتاح ولا بزاف ديال المفاتيح دفعة وحدة (مثلاً نص مفصول بفواصل من
     * المستخدم). كتتجاهل التكرار وكتوقف عند بلوغ MAX_KEYS.
     * @return عدد المفاتيح اللي تزادو فعلاً (يقدر يكون أقل من عدد اللي دخلهم
     * المستخدم إلا كان فيهم تكرار أو الحد وصل).
     */
    fun addKeys(newKeys: List<String>): Int {
        val current = getKeys().toMutableList()
        var added = 0
        for (raw in newKeys) {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) continue
            if (current.size >= MAX_KEYS) break
            if (current.contains(trimmed)) continue
            current.add(trimmed)
            added++
        }
        if (added > 0) saveKeys(current)
        return added
    }

    fun removeKey(key: String) {
        saveKeys(getKeys().filterNot { it == key })
    }

    fun clearAllKeys() {
        prefs.edit().remove(KEY_GEMINI).apply()
    }

    fun keyCount(): Int = getKeys().size

    fun hasKey(): Boolean = getKeys().isNotEmpty()

    fun hasReachedMax(): Boolean = keyCount() >= MAX_KEYS

    /**
     * كتعطي ترتيب المفاتيح بادئاً بمؤشر "دوّار" (round-robin) كيتحرك مع كل نداء،
     * باش الطلبات تتوزع على المفاتيح المتوفرة بدل ما يتصيفط دايماً غير للأول
     * حتى تخلص الحصة ديالو — هادشي كيحسّن استغلال الحصص الإجمالية.
     */
    fun rotatedKeyOrder(): List<String> {
        val keys = getKeys()
        if (keys.size <= 1) return keys
        val current = prefs.getInt(KEY_ROTATION_INDEX, 0).mod(keys.size)
        prefs.edit().putInt(KEY_ROTATION_INDEX, (current + 1).mod(keys.size)).apply()
        return (0 until keys.size).map { keys[(current + it) % keys.size] }
    }

    companion object {
        private const val KEY_GEMINI = "gemini_api_key"
        private const val KEY_ROTATION_INDEX = "gemini_key_rotation_index"
        const val MAX_KEYS = 5
    }
}
