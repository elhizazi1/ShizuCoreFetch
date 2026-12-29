package xyz.siwane.shizucorefetch.data

import android.content.Context

/**
 * تفضيل بسيط (بلا تشفير، ماشي حساس): هل الشرح بالذكاء الاصطناعي يتبع لغة نظام
 * الهاتف الحقيقية (realDeviceLanguage) ولا يبقى مربوط بلغة واجهة التطبيق
 * المحدودة (supportedLanguages فـ SettingsScreen.kt).
 *
 * السبب: Gemini كيفهم عشرات اللغات، كثر بزاف من اللغات المترجمة فـ strings.xml.
 * فمستخدم لغة هاتفو غير مدعومة فالتطبيق (كيرجع تلقائياً للإنجليزية فواجهة
 * التطبيق) يقدر يوصل عندو شرح بلغتو الحقيقية بلا ما يبدل لغة التطبيق كاملة.
 */
class AiPreferences(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("shizu_ai_prefs", Context.MODE_PRIVATE)

    fun useSystemLanguage(): Boolean = prefs.getBoolean(KEY_USE_SYSTEM_LANGUAGE, true)

    fun setUseSystemLanguage(value: Boolean) {
        prefs.edit().putBoolean(KEY_USE_SYSTEM_LANGUAGE, value).apply()
    }

    companion object {
        private const val KEY_USE_SYSTEM_LANGUAGE = "ai_use_system_language"
    }
}

/**
 * لغة الجهاز الحقيقية، بلا تأثر بلغة واجهة التطبيق.
 *
 * المشكل: MainActivity.kt كيدير `Locale.setDefault(locale)` بلغة واجهة
 * التطبيق (اللي مختارة يدوياً من المستخدم) فكل composition — باش يفرض
 * الاتجاه (RTL/LTR) وتنسيق الصفحة. هادشي كيبدل الـ Locale الافتراضي ديال
 * الـ JVM **كامل التطبيق**، فـ `Locale.getDefault()` كيرجع لغة التطبيق ماشي
 * لغة الجهاز الحقيقية بمجرد ما المستخدم يبدل لغة التطبيق يدوياً.
 *
 * الحل: `Resources.getSystem()` هو singleton مستقل، مبني مرة وحدة عند بداية
 * الـ process من الإعدادات الحقيقية ديال النظام، وماكيتأثرش بـ
 * `Locale.setDefault()` ولا بـ `createConfigurationContext()` اللي كيدير
 * التطبيق على الـ Context ديالو الخاص — فكيبقى دايماً كيعكس لغة الجهاز
 * الفعلية (وكيتبدل معه إلا بدل المستخدم لغة الجهاز فعلياً من إعدادات النظام).
 */
fun realDeviceLanguage(): String {
    return try {
        val systemConfig = android.content.res.Resources.getSystem().configuration
        val locale = systemConfig.locales.get(0)
        locale.language.takeIf { it.isNotBlank() } ?: "en"
    } catch (_: Exception) {
        java.util.Locale.getDefault().language
    }
}
