package xyz.siwane.shizucorefetch.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import coil.size.Size
import coil.transform.Transformation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import xyz.siwane.shizucorefetch.R

/** Keeps the icon box stable while remote artwork falls back to a verified bundled thumbnail. */
@Composable
internal fun CatalogAppIcon(app: DummyApp, modifier: Modifier = Modifier, normalizeIconPadding: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val rim = remember(colors.primary, colors.secondary) {
        Brush.linearGradient(listOf(colors.primary.copy(alpha = .78f), colors.secondary.copy(alpha = .42f)))
    }
    // Keep the caller's icon bounds; this styling never reaches its parent card or banners.
    val outerShape = RoundedCornerShape(percent = 22)
    val innerShape = RoundedCornerShape(percent = 20)
    val framed = modifier
        .clip(outerShape)
        .background(colors.primaryContainer.copy(alpha = .36f))
        .border(width = 1.dp, brush = rim, shape = outerShape)
        .padding(2.dp)
        .clip(innerShape)
    CatalogArtwork(app.iconUrl, app.embeddedIconUrl, framed, normalizeIconPadding = normalizeIconPadding)
}

@Composable
internal fun CatalogArtwork(
    primary: String,
    fallback: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    normalizeIconPadding: Boolean = false
) {
    var failed by remember(primary) { mutableStateOf(false) }
    val source = if (primary.isNotBlank() && !failed) primary else fallback
    val placeholder = painterResource(R.drawable.ic_app_placeholder)
    when {
        source.startsWith("data:image/webp;base64,") -> key(source) {
            val bitmap by produceState<ImageBitmap?>(null, source, normalizeIconPadding) {
                value = withContext(Dispatchers.Default) {
                    runCatching {
                        if (source.length > 16_406) return@runCatching null
                        val bytes = Base64.decode(source.substringAfter(','), Base64.DEFAULT)
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        if (bounds.outWidth !in 1..512 || bounds.outHeight !in 1..512) return@runCatching null
                        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        bitmap?.let { if (normalizeIconPadding) trimCatalogIconPadding(it) else it }?.asImageBitmap()
                    }.getOrNull()
                }
            }
            val ready = bitmap
            if (ready != null) Image(ready, null, modifier = modifier, alignment = Alignment.Center, contentScale = contentScale)
            else Image(placeholder, null, modifier = modifier, contentScale = ContentScale.Fit)
        }
        source.isBlank() -> Image(placeholder, null, modifier = modifier, contentScale = ContentScale.Fit)
        else -> {
            val context = LocalContext.current
            val request = remember(context, source, normalizeIconPadding) {
                ImageRequest.Builder(context).data(source).apply {
                    if (source.substringBefore('?').substringBefore('#').endsWith(".svg", ignoreCase = true)) {
                        decoderFactory(SvgDecoder.Factory())
                    }
                    if (normalizeIconPadding) {
                        allowHardware(false)
                        transformations(CatalogIconPaddingTransformation)
                    }
                }.build()
            }
            AsyncImage(
                model = request, contentDescription = null, modifier = modifier,
                placeholder = placeholder, error = placeholder, alignment = Alignment.Center, contentScale = contentScale,
                onError = { if (!failed && source == primary && fallback.isNotBlank() && fallback != primary) failed = true }
            )
        }
    }
}

/** Normalize unused canvas around compact icons, while keeping colored backgrounds and aspect ratio. */
private object CatalogIconPaddingTransformation : Transformation {
    override val cacheKey: String = "corefetch-catalog-icon-padding-v2"
    override suspend fun transform(input: Bitmap, size: Size): Bitmap = trimCatalogIconPadding(input)
}

private fun trimCatalogIconPadding(bitmap: Bitmap): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    if (width < 12 || height < 12 || width.toLong() * height > 262_144L) return bitmap
    fun isWhite(pixel: Int) = (pixel ushr 24) >= 245 && (pixel ushr 16 and 255) >= 248 &&
        (pixel ushr 8 and 255) >= 248 && (pixel and 255) >= 248
    val samples = intArrayOf(
        bitmap.getPixel(0, 0), bitmap.getPixel(width - 1, 0),
        bitmap.getPixel(0, height - 1), bitmap.getPixel(width - 1, height - 1),
        bitmap.getPixel(width / 2, 0), bitmap.getPixel(width / 2, height - 1),
        bitmap.getPixel(0, height / 2), bitmap.getPixel(width - 1, height / 2)
    )
    val whitePadding = samples.all(::isWhite)
    if (!bitmap.hasAlpha() && !whitePadding) return bitmap
    val row = IntArray(width)
    var left = width
    var top = height
    var right = -1
    var bottom = -1
    for (y in 0 until height) {
        bitmap.getPixels(row, 0, width, 0, y, width, 1)
        for (x in row.indices) {
            if ((row[x] ushr 24) < 32 || (whitePadding && isWhite(row[x]))) continue
            left = minOf(left, x)
            right = maxOf(right, x)
            top = minOf(top, y)
            bottom = maxOf(bottom, y)
        }
    }
    val usedWidth = right - left + 1
    val usedHeight = bottom - top + 1
    if (usedWidth < 4 || usedHeight < 4) return bitmap
    if (whitePadding && (usedWidth * 100 >= width * 74 || usedHeight * 100 >= height * 74)) return bitmap
    if (usedWidth * 100 >= width * 88 && usedHeight * 100 >= height * 88 &&
        kotlin.math.abs(left - (width - 1 - right)) <= width / 12 &&
        kotlin.math.abs(top - (height - 1 - bottom)) <= height / 12) return bitmap
    val margin = (maxOf(usedWidth, usedHeight) / 14).coerceAtLeast(1)
    val x = (left - margin).coerceAtLeast(0)
    val y = (top - margin).coerceAtLeast(0)
    val trimWidth = (right + margin + 1).coerceAtMost(width) - x
    val trimHeight = (bottom + margin + 1).coerceAtMost(height) - y
    return Bitmap.createBitmap(bitmap, x, y, trimWidth, trimHeight)
}
