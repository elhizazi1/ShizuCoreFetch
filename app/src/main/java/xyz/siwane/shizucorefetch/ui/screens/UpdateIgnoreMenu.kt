package xyz.siwane.shizucorefetch.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import xyz.siwane.shizucorefetch.R
import xyz.siwane.shizucorefetch.data.IgnoredUpdateRule
import xyz.siwane.shizucorefetch.viewmodel.MainViewModel

@Composable
internal fun IgnoredUpdateDescription(rule: IgnoredUpdateRule): String =
    if (rule.allVersions) stringResource(R.string.update_ignored_all)
    else stringResource(R.string.update_ignored_version, rule.versionLabel)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UpdateIgnoreMenu(
    app: DummyApp,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    allowVersion: Boolean = true,
    compact: Boolean = false
) {
    val rules by viewModel.ignoredUpdates.collectAsState()
    val packageRule = viewModel.updateIgnoreRule(app, true) ?: return
    val versionRule = if (allowVersion) viewModel.updateIgnoreRule(app, false) else null
    val saved = rules[packageRule.packageName]
    val ignored = saved != null && (saved.allVersions || saved.versionKey == versionRule?.versionKey)
    var showSheet by remember(app.appId) { mutableStateOf(false) }

    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = {
            if (ignored && saved != null) {
                viewModel.resumeUpdates(saved.packageName)
            } else {
                showSheet = true
            }
        },
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = if (compact) 6.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(if (compact) 32.dp else 40.dp)
                    .background(colors.primary, RoundedCornerShape(if (compact) 10.dp else 12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (ignored) Icons.Default.Refresh else Icons.Default.Tune,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(if (ignored) R.string.update_resume else R.string.update_manage_title),
                    style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (ignored && saved != null) {
                    Text(IgnoredUpdateDescription(saved), style = MaterialTheme.typography.bodySmall)
                } else if (!compact) {
                    Text(stringResource(R.string.update_manage_desc), style = MaterialTheme.typography.bodySmall)
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
        }
    }

    if (showSheet && !ignored) {
        // The modal owns a dialog window. Preserve the app's selected locale,
        // layout direction and UI scale instead of inheriting the system settings.
        val currentContext = LocalContext.current
        val currentConfiguration = LocalConfiguration.current
        val currentLayoutDirection = LocalLayoutDirection.current
        val currentDensity = LocalDensity.current

        // Resolve every label in the app's localized context before the dialog.
        val sheetTitle = currentContext.getString(R.string.update_manage_title)
        val sheetDescription = currentContext.getString(R.string.update_manage_desc)
        val versionTitle = currentContext.getString(R.string.update_ignore_version)
        val versionDescription = versionRule?.let {
            currentContext.getString(R.string.update_ignore_version_desc, it.versionLabel)
        }
        val allTitle = currentContext.getString(R.string.update_ignore_all)
        val allDescription = currentContext.getString(R.string.update_ignore_all_desc)
        val cancelTitle = currentContext.getString(R.string.action_cancel)

        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = colors.surface
        ) {
            CompositionLocalProvider(
                LocalContext provides currentContext,
                LocalConfiguration provides currentConfiguration,
                LocalLayoutDirection provides currentLayoutDirection,
                LocalDensity provides currentDensity
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        sheetTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                    ) {
                        CatalogAppIcon(app, Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                app.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                sheetDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    if (versionRule != null) {
                        UpdatePreferenceOption(
                            icon = Icons.Default.Update,
                            title = versionTitle,
                            description = versionDescription.orEmpty(),
                            onClick = {
                                showSheet = false
                                viewModel.ignoreUpdate(versionRule)
                            }
                        )
                    }
                    UpdatePreferenceOption(
                        icon = Icons.Default.Pause,
                        title = allTitle,
                        description = allDescription,
                        onClick = {
                            showSheet = false
                            viewModel.ignoreUpdate(packageRule)
                        }
                    )
                    TextButton(onClick = { showSheet = false }, modifier = Modifier.fillMaxWidth()) {
                        Text(cancelTitle)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdatePreferenceOption(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceVariant,
        contentColor = colors.onSurface
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(40.dp).background(colors.primaryContainer, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                tint = colors.onSurfaceVariant, modifier = Modifier.size(22.dp))
        }
    }
}
