package xyz.siwane.shizucorefetch.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import xyz.siwane.shizucorefetch.R
import xyz.siwane.shizucorefetch.data.InstallUiState
import xyz.siwane.shizucorefetch.data.LibraryInstalledPolicy
import xyz.siwane.shizucorefetch.viewmodel.MainViewModel

@Composable
fun LibraryScreen(
    mainViewModel: MainViewModel,
    onOpenApkManager: () -> Unit,
    onAppClick: (DummyApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val bookmarkedNames by mainViewModel.bookmarkedApps.collectAsState()
    val allApps by mainViewModel.allStoreApps.collectAsState()

    LaunchedEffect(Unit) {
        if (allApps.isEmpty()) mainViewModel.loadStoreApps()
    }

    val updateApps by mainViewModel.libraryUpdates.collectAsState()
    val ignoredUpdates by mainViewModel.ignoredUpdates.collectAsState()
    val settledStates by mainViewModel.settledInstallStates.collectAsState()

    val installedApps = remember(allApps, settledStates, updateApps) {
        // كل حزمة مرة وحدة فالمكتبة كاملة: لا تكرار داخل «المثبتة» ولا بينها وبين «التحديثات» (issue #42).
        LibraryInstalledPolicy.unique(
            allApps,
            isInstalled = { app ->
                val state = settledStates[app.appId]
                state is InstallUiState.Open || state is InstallUiState.Update
            },
            packageName = mainViewModel::libraryPackageOf,
            id = { it.appId },
            kind = { it.sectionKind },
            listedInUpdates = updateApps
        )
    }

    val bookmarkedAppsList = allApps.filter { bookmarkedNames.contains(it.name) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        
        // 1. مدير ملفات APK
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenApkManager() },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.InstallMobile, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = stringResource(id = R.string.apk_manager_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.apk_manager_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        // 2. التطبيقات التي تتطلب تحديث
        if (updateApps.isNotEmpty()) {
            item {
                SectionTitle(title = stringResource(id = R.string.lib_updates_title))
            }
            items(updateApps) { app ->
                AppListItem(
                    app = app,
                    mainViewModel = mainViewModel,
                    showUpdateManagement = true,
                    onClick = { onAppClick(app) }
                )
            }
        }

        if (ignoredUpdates.isNotEmpty()) {
            item { SectionTitle(title = stringResource(R.string.update_ignored_section)) }
            items(ignoredUpdates.values.sortedBy { it.packageName }, key = { "ignored:${it.packageName}" }) { rule ->
                val listedApp = allApps.firstOrNull { mainViewModel.libraryPackageOf(it) == rule.packageName }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (listedApp != null) {
                                CatalogAppIcon(listedApp, Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)))
                            } else {
                                Box(
                                    Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Update, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(listedApp?.name ?: rule.packageName, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold)
                                Text(IgnoredUpdateDescription(rule), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        OutlinedButton(
                            onClick = { mainViewModel.resumeUpdates(rule.packageName) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.update_resume), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // 3. التطبيقات المثبتة
        if (installedApps.isNotEmpty()) {
            item {
                SectionTitle(title = stringResource(id = R.string.lib_installed_title))
            }
            items(installedApps) { app ->
                AppListItem(app = app, mainViewModel = mainViewModel, onClick = { onAppClick(app) })
            }
        }

        // 4. المفضلة
        item {
            SectionTitle(title = stringResource(id = R.string.lib_bookmarks_title))
        }
        
        if (bookmarkedAppsList.isNotEmpty()) {
            items(bookmarkedAppsList) { app ->
                AppListItem(app = app, mainViewModel = mainViewModel, onClick = { onAppClick(app) })
            }
        } else {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(id = R.string.library_empty_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}
