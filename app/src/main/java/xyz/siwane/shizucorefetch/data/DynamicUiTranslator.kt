package xyz.siwane.shizucorefetch.data

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * تم إزالة ML Kit لتقليل حجم التطبيق.
 * الآن هذه البنية ترجع النص الأصلي مباشرة بدون ترجمة إضافية.
 */
object DynamicUiTranslator {

    /**
     * اللغات المترجمة يدوياً فالتطبيق.
     */
    val manuallyTranslatedLanguages = setOf(
        "ar", "en", "fr", "es", "pt", "ru", "hi", "ja", "zh", "tr", "cs", "de", "it"
    )

    /**
     * دالة الترجمة تم تبسيطها لترجع النص الأصلي مباشرة.
     */
    suspend fun translate(context: Context, text: String, targetLanguageCode: String): String {
        return text
    }
}

/**
 * بديل لـ stringResource — الآن يعيد النص مباشرة بعد إزالة مكتبة الترجمة الضخمة.
 */
@Composable
fun dynamicStringResource(@StringRes id: Int): String {
    return stringResource(id = id)
}
