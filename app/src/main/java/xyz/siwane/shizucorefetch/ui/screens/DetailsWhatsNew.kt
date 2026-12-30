package xyz.siwane.shizucorefetch.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import xyz.siwane.shizucorefetch.R
import xyz.siwane.shizucorefetch.data.AiDescriptionService

/** The selected catalog release, separated from the historical list. */
@Composable
internal fun DetailsWhatsNew(
    tag: String,
    notes: String,
    app: DummyApp,
    developerName: String,
    aiLanguageCode: String,
    hasGeminiKey: Boolean,
    canAddMoreGeminiKeys: Boolean
) {
    if (tag.isBlank() || notes.isBlank()) return
    if (remember(notes) { formatAppDescription(notes, "auto") }.isBlank()) return
    Spacer(Modifier.height(32.dp))
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.NewReleases, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.details_changelog_title), style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                DetailsReleaseNotes(app, tag, notes, developerName, aiLanguageCode, hasGeminiKey,
                    canAddMoreGeminiKeys, preview = true)
            }
        }
    }
}

/**
 * One renderer and on-demand AI flow for current and historical release notes.
 * Keep a collapsed history row's state, but never launch a request on expansion.
 * Scope both state and coroutine to the actual source text, release and language.
 */
@Composable
internal fun DetailsReleaseNotes(
    app: DummyApp,
    tag: String,
    notes: String,
    developerName: String,
    aiLanguageCode: String,
    hasGeminiKey: Boolean,
    canAddMoreGeminiKeys: Boolean,
    preview: Boolean,
    visible: Boolean = true,
    onCollapse: (() -> Unit)? = null
) {
    if (tag.isBlank() || notes.isBlank()) return
    key(app.appId, tag, notes, aiLanguageCode) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val original = remember(notes) { formatAppDescription(notes, "auto") }
        var expanded by remember { mutableStateOf(false) }
        var overflow by remember { mutableStateOf(false) }
        var result by remember { mutableStateOf<AiDescriptionService.AiResult?>(null) }
        var loading by remember { mutableStateOf(false) }
        var showExplanation by remember { mutableStateOf(false) }

        fun requestExplanation(forceRefresh: Boolean = false) {
            if (!hasGeminiKey || loading || original.isBlank()) return
            loading = true
            scope.launch {
                try {
                    val response = AiDescriptionService.generateChangelogExplanation(
                        context = context,
                        appId = app.appId,
                        appName = app.name,
                        developer = developerName,
                        category = app.category,
                        versionLabel = tag,
                        changelogText = notes,
                        languageCode = aiLanguageCode,
                        forceRefresh = forceRefresh
                    )
                    result = response
                    showExplanation = response is AiDescriptionService.AiResult.Success
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    result = AiDescriptionService.AiResult.Error("UNKNOWN")
                    showExplanation = false
                } finally {
                    loading = false
                }
            }
        }
        if (visible) {
            val explanation = (result as? AiDescriptionService.AiResult.Success)?.text
                ?.takeIf { hasGeminiKey && showExplanation && it.isNotBlank() }
            val showingAi = explanation != null
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (preview) {
                    Box(Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            Text(tag, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr),
                                fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (onCollapse != null) {
                    Row(
                        modifier = Modifier.weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button, onClick = onCollapse),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(stringResource(R.string.details_history_hide_notes),
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface)
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (hasGeminiKey && original.isNotBlank()) {
                    Box(Modifier.weight(1.2f), contentAlignment = Alignment.CenterEnd) {
                        AiExplainChip(
                            label = stringResource(when {
                                loading -> R.string.ai_generating
                                showingAi -> R.string.ai_description_show_original
                                else -> R.string.ai_explain_changes_action
                            }),
                            isLoading = loading,
                            highlighted = showingAi,
                            onClick = {
                                if (showingAi) showExplanation = false
                                else if (result is AiDescriptionService.AiResult.Success) showExplanation = true
                                else requestExplanation()
                            }
                        )
                    }
                }
            }
            if (original.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                if (showingAi) {
                    AiGeneratedBadge()
                    Spacer(Modifier.height(8.dp))
                }
                val compact = preview && !expanded && !showingAi
                Text(
                    text = explanation ?: original,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                    textAlign = TextAlign.Start,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 22.sp,
                    maxLines = if (compact) 7 else Int.MAX_VALUE,
                    overflow = if (compact) TextOverflow.Ellipsis else TextOverflow.Clip,
                    onTextLayout = { if (compact) overflow = it.hasVisualOverflow }
                )
                if (preview && !showingAi && (overflow || expanded)) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(if (expanded) R.string.details_note_read_less else R.string.details_note_read_more),
                            style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.size(6.dp))
                        Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                val error = result as? AiDescriptionService.AiResult.Error
                if (hasGeminiKey && !showingAi && error != null && !loading) {
                    Spacer(Modifier.height(8.dp))
                    AiErrorRow(
                        message = mapAiErrorMessage(error.message, canAddMoreGeminiKeys, R.string.ai_error_generic_changelog),
                        showRetry = error.message != "NO_KEY",
                        onRetry = { requestExplanation(forceRefresh = true) }
                    )
                }
            }
        }
    }
}
