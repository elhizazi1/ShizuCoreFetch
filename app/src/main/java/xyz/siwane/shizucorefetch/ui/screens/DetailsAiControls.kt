package xyz.siwane.shizucorefetch.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import xyz.siwane.shizucorefetch.R

/**
 * يترجم كود الخطأ الداخلي الراجع من AiDescriptionService إلى رسالة مقروءة ومترجمة
 * للمستخدم عبر strings.xml (بدل تسريب رسائل تقنية خام من Gemini API للواجهة).
 * إلا كان الخطأ "الحصة خلصات" وعند المستخدم مجال يزيد مفاتيح آخرين (مازال ماوصلش
 * لـ 5)، كنزيدو تلميح يقترح عليه يزيد مفتاح بدل ما يبقى غير خطأ جاف.
 */
@Composable
internal fun mapAiErrorMessage(code: String, canAddMoreKeys: Boolean = false, genericFallback: Int = R.string.ai_error_generic): String = when (code) {
    "NO_KEY" -> stringResource(id = R.string.ai_error_no_key)
    "INVALID_KEY" -> stringResource(id = R.string.ai_error_invalid_key)
    "QUOTA" -> if (canAddMoreKeys) {
        stringResource(id = R.string.ai_error_quota) + " " + stringResource(id = R.string.ai_error_quota_hint)
    } else {
        stringResource(id = R.string.ai_error_quota)
    }
    "NETWORK" -> stringResource(id = R.string.ai_error_network)
    "NETWORK_DNS", "NETWORK_TLS", "NETWORK_TIMEOUT", "NETWORK_CONNECT" ->
        stringResource(id = R.string.ai_error_network) + " (Gemini: ${code.removePrefix("NETWORK_")})"
    "HTTP_404", "HTTP_410", "SERVER" ->
        stringResource(id = genericFallback) + " (Gemini: ${code.removePrefix("HTTP_")})"
    else -> stringResource(id = genericFallback)
}

/** Shared AI action for app descriptions, current release notes and historical releases. */
@Composable
internal fun AiExplainChip(
    label: String,
    isLoading: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        enabled = !isLoading,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.primary.copy(alpha = if (highlighted) 0.65f else 0.32f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.primary.copy(alpha = if (highlighted) 0.18f else 0.08f),
            contentColor = colors.primary,
            disabledContainerColor = colors.primary.copy(alpha = 0.08f),
            disabledContentColor = colors.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.primary)
        } else {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center)
    }
}

/** الشارة الصغيرة "مولّد بالذكاء الاصطناعي" اللي كتظهر فوق أي نص مولّد، مشتركة بين نفس 3 الأماكن. */
@Composable
internal fun AiGeneratedBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(id = R.string.ai_description_badge),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/** صف الخطأ (رسالة + إعادة محاولة اختيارية) المشترك بعد فشل التوليد، مشترك بين نفس 3 الأماكن. */
@Composable
internal fun AiErrorRow(message: String, showRetry: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.fillMaxWidth()) {
        Text(
            text = message,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f)
        )
        if (showRetry) {
            TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.ai_description_retry), fontWeight = FontWeight.Bold)
            }
        }
    }
}

