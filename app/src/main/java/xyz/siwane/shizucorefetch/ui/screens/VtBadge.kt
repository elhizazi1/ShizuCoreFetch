package xyz.siwane.shizucorefetch.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.siwane.shizucorefetch.R
import xyz.siwane.shizucorefetch.data.VirusTotalScan
import xyz.siwane.shizucorefetch.data.VtResult

/** VirusTotal results from the CoreFetch Scanner, keyed by APK URL. Empty until downloaded or if unavailable. */
val LocalVtResults = compositionLocalOf<Map<String, VtResult>> { emptyMap() }

/** The scanner result for this app's current APK or one of its editions, or null when it was not scanned. */
@Composable
fun rememberVtResult(app: DummyApp): VtResult? {
    val all = LocalVtResults.current
    return remember(all, app.apkUrl, app.releaseChoices) {
        if (all.isEmpty()) null
        else VirusTotalScan.lookup(all, app.apkUrl, *app.releaseChoices.map { it.apkUrl }.toTypedArray())
    }
}

@Composable
fun vtLevelLabel(level: String): String = stringResource(when (level) {
    "clean" -> R.string.vt_level_clean
    "low" -> R.string.vt_level_low
    "medium" -> R.string.vt_level_medium
    else -> R.string.vt_level_high
})

/** Soft background and readable foreground, for banners and chips in the details page. */
@Composable
fun vtLevelColors(level: String): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return when (level) {
        "clean" -> if (dark) Color(0xFF0F3D2A) to Color(0xFF8FE3B8) else Color(0xFFD7F5E5) to Color(0xFF0B4A2E)
        "low" -> if (dark) Color(0xFF4A3B00) to Color(0xFFFFD54F) else Color(0xFFFFF0C2) to Color(0xFF6B4F00)
        "medium" -> if (dark) Color(0xFF4F2A00) to Color(0xFFFFB347) else Color(0xFFFFE0B8) to Color(0xFF7A3E00)
        else -> if (dark) Color(0xFF55120F) to Color(0xFFFF9C94) else Color(0xFFFFD9D5) to Color(0xFF8C1710)
    }
}

/** Solid, saturated colors for the card mark: the same bright hue reads on both dark and light cards. */
private fun vtSolidColors(level: String): Pair<Color, Color> = when (level) {
    "clean" -> Color(0xFF12B76A) to Color.White
    "low" -> Color(0xFFFFC21A) to Color(0xFF3D2A00)
    "medium" -> Color(0xFFFF8A1F) to Color(0xFF3D1E00)
    else -> Color(0xFFF0443A) to Color.White
}

/**
 * The same mark inside a badge row. It copies the padding, icon size and text style of the neighbouring badges so
 * its height matches theirs at any font scale: no ring, and the text slot is kept even when there is no number.
 */
@Composable
fun VtRowBadge(result: VtResult, corner: Dp, modifier: Modifier = Modifier, labeled: Boolean = false) {
    val (bg, ink) = vtSolidColors(result.level)
    val description = stringResource(R.string.vt_badge_description, result.flagged, result.total)
    val clean = result.flagged == 0
    val count = when {
        clean -> "\u200B"
        labeled -> stringResource(R.string.vt_badge_alerts, result.flagged)
        else -> result.flagged.toString()
    }
    Row(
        modifier = modifier
            .clearAndSetSemantics { contentDescription = description }
            .background(bg, RoundedCornerShape(corner))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(if (clean) Icons.Default.VerifiedUser else Icons.Default.Shield, contentDescription = null, tint = ink,
            modifier = Modifier.size(12.dp))
        if (!clean) Spacer(Modifier.width(4.dp))
        Text(count, color = ink, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

/**
 * Mark for a corner of the app card: a solid bright circle with a ring in the card color so it stands out on any
 * icon and in both themes. A clean file shows a check shield only (a "0" next to an icon was unclear); a flagged
 * file shows a shield with the number of engines that flagged it.
 */
@Composable
fun VtBadge(result: VtResult, modifier: Modifier = Modifier) {
    val (bg, ink) = vtSolidColors(result.level)
    val ring = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
    val description = stringResource(R.string.vt_badge_description, result.flagged, result.total)
    val clean = result.flagged == 0
    Row(
        modifier = modifier
            .clearAndSetSemantics { contentDescription = description }
            .background(ring, RoundedCornerShape(12.dp))
            .padding(2.dp)
            .background(bg, RoundedCornerShape(10.dp))
            .padding(horizontal = if (clean) 3.dp else 5.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(if (clean) Icons.Default.VerifiedUser else Icons.Default.Shield, contentDescription = null, tint = ink,
            modifier = Modifier.size(if (clean) 15.dp else 13.dp))
        if (!clean) {
            Spacer(Modifier.width(2.dp))
            Text(result.flagged.toString(), color = ink, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}
