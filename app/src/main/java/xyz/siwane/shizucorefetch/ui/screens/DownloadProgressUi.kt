package xyz.siwane.shizucorefetch.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import xyz.siwane.shizucorefetch.R
import kotlin.math.*

@Composable
internal fun WavyDownloadProgress(progress: Float, modifier: Modifier = Modifier) {
    val target = progress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val fraction by animateFloatAsState(target, tween(250), label = "download progress")
    val transition = rememberInfiniteTransition(label = "download wave")
    val phase by transition.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "wave phase")
    val active = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    Canvas(modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f) }) {
        val stroke = 2.5.dp.toPx()
        val amplitude = 1.8.dp.toPx()
        val radius = size.minDimension / 2f - stroke / 2f - amplitude
        if (radius <= 0f) return@Canvas
        drawCircle(track, radius, center, style = Stroke(stroke))
        val sweep = fraction * 2 * PI
        if (sweep > 0) {
            val path = Path()
            val steps = max(1, ceil(sweep * 32).toInt())
            for (i in 0..steps) {
                val angle = sweep * i / steps
                val r = radius + amplitude * sin(angle * 9 + phase).toFloat()
                val x = center.x + r * sin(angle).toFloat()
                val y = center.y - r * cos(angle).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, active, style = Stroke(stroke, cap = StrokeCap.Round))
        }
    }
}

@Composable
internal fun DownloadProgressButton(progress: Float, modifier: Modifier = Modifier) {
    val target = progress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val fraction by animateFloatAsState(target, tween(250), label = "button progress")
    val label = stringResource(R.string.notif_download_progress, (target * 100).toInt())
    val colors = MaterialTheme.colorScheme
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(colors.surfaceVariant)
        .semantics { progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f) }, contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(colors.primaryContainer))
        Text(label, Modifier.align(Alignment.Center), color = colors.onSurface, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, maxLines = 1)
    }
}
