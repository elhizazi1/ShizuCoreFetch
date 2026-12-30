package xyz.siwane.shizucorefetch.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.siwane.shizucorefetch.R
import xyz.siwane.shizucorefetch.data.CatalogReleaseChoice
import xyz.siwane.shizucorefetch.data.CatalogSourceAction
import xyz.siwane.shizucorefetch.data.InstallUiState

/** Keep the action row's composition and source resolution out of the large details-screen lambda. */
@Composable
internal fun DetailsPrimaryActions(
    app: DummyApp,
    selectedCatalogEdition: CatalogReleaseChoice?,
    installUiState: InstallUiState,
    canGetApk: Boolean,
    playAction: Boolean,
    downloadOnly: Boolean,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onUninstall: () -> Unit
) {
    val context = LocalContext.current
    val sourceDestination = remember(app, selectedCatalogEdition) {
        CatalogSourceAction.resolve(selectedCatalogEdition, app.releaseChoices, app.catalogListingSource,
            app.catalogSourceUrl, app.apkUrl, app.packageName, app.repoOwner, app.repoName, app.htmlUrl)
    }
    val actionAccent = MaterialTheme.colorScheme.primary
    val showApkTint = downloadOnly && !playAction
    val apkButtonTint = actionAccent.copy(alpha = 0.16f)
    val onActionAccent = if (actionAccent.luminance() > 0.179f) Color.Black else Color.White
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isBusy = installUiState is InstallUiState.Downloading || installUiState is InstallUiState.Installing
        // An app that is installed on the device shows Open/Uninstall, even when this catalog entry can only be
        // downloaded (Beta, unconfirmed, or a Play listing). The download stays available as a second button below.
        val actionState = installUiState
        when (actionState) {
            is InstallUiState.Open, is InstallUiState.Update -> {
                val needsUpdate = actionState is InstallUiState.Update
                OutlinedButton(
                    onClick = { onUninstall() },
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(text = stringResource(id = R.string.action_uninstall), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { if (needsUpdate) onInstall() else onOpen() },
                    enabled = !isBusy && (!needsUpdate || canGetApk),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            needsUpdate && showApkTint -> apkButtonTint
                            needsUpdate && !playAction -> MaterialTheme.colorScheme.tertiary
                            else -> actionAccent
                        },
                        contentColor = when {
                            needsUpdate && showApkTint -> MaterialTheme.colorScheme.onSurface
                            needsUpdate && !playAction -> MaterialTheme.colorScheme.onTertiary
                            else -> onActionAccent
                        }
                    )
                ) {
                    Text(text = stringResource(id = if (!needsUpdate) R.string.action_open else if (playAction) R.string.catalog_open_play else if (downloadOnly) R.string.catalog_download_apk else R.string.action_update), fontWeight = FontWeight.Bold)
                }
            }
            is InstallUiState.Downloading -> {
                DownloadProgressButton(
                    progress = actionState.progress,
                    modifier = Modifier.weight(2f).heightIn(min = 48.dp)
                )
            }
            else -> {
                Button(
                    onClick = { onInstall() },
                    enabled = !isBusy && canGetApk,
                    modifier = Modifier.weight(2f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showApkTint) apkButtonTint else actionAccent,
                        contentColor = if (showApkTint) MaterialTheme.colorScheme.onSurface else onActionAccent
                    )
                ) {
                    val label = when (installUiState) {
                        is InstallUiState.Downloading -> "..."
                        is InstallUiState.Installing -> stringResource(R.string.notif_installing)
                        else -> stringResource(id = if (playAction) R.string.catalog_open_play else if (downloadOnly) R.string.catalog_download_apk else R.string.details_install)
                    }
                    Text(text = label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp))
                }
            }
        }

        sourceDestination?.let { destination ->
            OutlinedButton(
                onClick = { openSafeUrl(context, destination.url) },
                modifier = Modifier.size(48.dp),
                contentPadding = PaddingValues(0.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                CatalogSourceIcon(
                    destination.source, stringResource(catalogSourceLabel(destination.source)),
                    Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun DetailsDeveloperLabel(developer: String, onClick: () -> Unit) {
    if (developer.isBlank()) return
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = developer,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    )
}
