package xyz.siwane.shizucorefetch.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import xyz.siwane.shizucorefetch.R
import xyz.siwane.shizucorefetch.data.IgnoredUpdateRule
import xyz.siwane.shizucorefetch.viewmodel.MainViewModel

@Composable
internal fun IgnoredUpdateDescription(rule: IgnoredUpdateRule): String =
    if (rule.allVersions) stringResource(R.string.update_ignored_all)
    else stringResource(R.string.update_ignored_version, rule.versionLabel)

@Composable
internal fun UpdateIgnoreMenu(
    app: DummyApp, viewModel: MainViewModel, modifier: Modifier = Modifier, allowVersion: Boolean = true
) {
    val rules by viewModel.ignoredUpdates.collectAsState()
    val packageRule = viewModel.updateIgnoreRule(app, true) ?: return
    val versionRule = if (allowVersion) viewModel.updateIgnoreRule(app, false) else null
    val saved = rules[packageRule.packageName]
    val ignored = saved != null && (saved.allVersions || saved.versionKey == versionRule?.versionKey)
    var expanded by remember(app.appId) { mutableStateOf(false) }

    if (ignored && saved != null) {
        Column(modifier) {
            Text(
                text = IgnoredUpdateDescription(saved),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = { viewModel.resumeUpdates(saved.packageName) }) {
                Text(stringResource(R.string.update_resume))
            }
        }
    } else {
        Box(modifier) {
            TextButton(onClick = { expanded = true }) {
                Text(stringResource(R.string.update_ignore_menu))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                if (allowVersion) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.update_ignore_version)) },
                        enabled = versionRule != null,
                        onClick = {
                            expanded = false
                            versionRule?.let(viewModel::ignoreUpdate)
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.update_ignore_all)) },
                    onClick = {
                        expanded = false
                        viewModel.ignoreUpdate(packageRule)
                    }
                )
            }
        }
    }
}
