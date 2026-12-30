package xyz.siwane.shizucorefetch.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import xyz.siwane.shizucorefetch.R
import xyz.siwane.shizucorefetch.apkmanager.ApkFileInfo
import xyz.siwane.shizucorefetch.apkmanager.ApkFileManager
import xyz.siwane.shizucorefetch.apkmanager.SavedApkAction
import xyz.siwane.shizucorefetch.apkmanager.savedApkAction

@Composable
fun ApkManagerScreen(
    onBackClick: () -> Unit,
    onOpenFolder: () -> Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val apkFiles = remember { mutableStateListOf<ApkFileInfo>() }
    var isLoading by remember { mutableStateOf(true) }

    var reloadGeneration by remember { mutableStateOf(0) }
    fun reloadFiles() { reloadGeneration++ }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) reloadFiles()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(reloadGeneration) {
        isLoading = true
        val files = withContext(Dispatchers.IO) { ApkFileManager.listApkFiles(context) }
        apkFiles.clear()
        apkFiles.addAll(files)
        isLoading = false
    }

    BackHandler {
        onBackClick()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    if (kotlin.math.abs(dragAmount) > 40f) {
                        onBackClick()
                    }
                }
            }
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { onBackClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack, 
                        contentDescription = stringResource(id = R.string.action_back),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.apk_manager_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Download/ShizuCoreFetch",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        maxLines = 1
                    )
                }
                if (apkFiles.isEmpty()) OpenApkFolderButton(onOpenFolder)
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (apkFiles.isEmpty()) {
            // حالة فارغة جمالية: أيقونة + نص فوسط الصفحة، بدل نص مجرد وسط فراغ —
            // كسر الفراغ البصري وتحسين الطابع الاحترافي للتطبيق.
            Box(modifier = Modifier.fillMaxWidth().padding(top = 80.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(id = R.string.apk_manager_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp), 
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(apkFiles, key = { it.key }) { apk ->
                    ApkFileCard(
                        apk = apk,
                        onOpenFolder = onOpenFolder,
                        onDeleted = { reloadFiles() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ApkFileCard(apk: ApkFileInfo, onOpenFolder: () -> Boolean, onDeleted: () -> Unit) {
    val context = LocalContext.current
    var currentApk by remember(apk) { mutableStateOf(apk) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val shareApkTitle = stringResource(id = R.string.chooser_share_apk)
    val action = savedApkAction(currentApk.isInstalled, currentApk.versionCode, currentApk.installedVersionCode)
    val installText = stringResource(id = when (action) {
        SavedApkAction.OPEN -> R.string.apk_manager_open
        SavedApkAction.UPDATE -> R.string.action_update
        SavedApkAction.INSTALL -> R.string.apk_manager_install
    })

    val deleteDialogTitle = stringResource(id = R.string.apk_delete_dialog_title)
    val deleteDialogMsg = stringResource(id = R.string.apk_delete_dialog_msg, currentApk.appLabel ?: currentApk.fileName)
    val confirmText = stringResource(id = R.string.comment_delete)
    val cancelText = stringResource(id = R.string.action_cancel)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.InstallMobile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentApk.appLabel ?: currentApk.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentApk.packageName ?: currentApk.fileName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val savedVersion = currentApk.versionName ?: currentApk.versionCode?.toString()
                    if (!savedVersion.isNullOrBlank()) {
                        Text(stringResource(R.string.apk_saved_version, savedVersion),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val installedVersion = currentApk.installedVersionName ?: currentApk.installedVersionCode?.toString()
                    if (currentApk.isInstalled && !installedVersion.isNullOrBlank()) {
                        Text(stringResource(R.string.apk_installed_version, installedVersion),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))
                
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = currentApk.sizeDisplay,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        val pkg = currentApk.packageName
                        try {
                            if (action == SavedApkAction.OPEN && pkg != null) {
                                val launch = ApkFileManager.buildLaunchIntent(context, pkg)
                                if (launch != null) context.startActivity(launch)
                                else Toast.makeText(context, R.string.apk_manager_open_failed, Toast.LENGTH_SHORT).show()
                            } else {
                                // Android's package installer owns confirmation and verifies signer
                                // and downgrade rules. This also works without Shizuku.
                                context.startActivity(ApkFileManager.buildInstallIntent(context, currentApk))
                            }
                        } catch (_: Exception) {
                            Toast.makeText(context, R.string.apk_manager_open_failed, Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(
                        imageVector = if (action == SavedApkAction.OPEN) Icons.AutoMirrored.Filled.OpenInNew else Icons.Default.InstallMobile,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = installText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically, 
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OpenApkFolderButton(onOpenFolder)


                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            .clickable { 
                                val uri = ApkFileManager.contentUri(context, currentApk)
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/vnd.android.package-archive"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                val chooser = Intent.createChooser(shareIntent, shareApkTitle).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(chooser)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share, 
                            contentDescription = stringResource(id = R.string.action_share),
                            tint = MaterialTheme.colorScheme.primary, 
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f))
                            .clickable { showDeleteConfirmDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete, 
                            contentDescription = stringResource(id = R.string.comment_delete), 
                            tint = MaterialTheme.colorScheme.error, 
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(text = deleteDialogTitle, fontWeight = FontWeight.Bold) },
            text = { Text(text = deleteDialogMsg) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmDialog = false
                    if (ApkFileManager.deleteApk(context, currentApk)) {
                        onDeleted()
                    }
                }) {
                    Text(text = confirmText, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(text = cancelText)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}


@Composable
private fun OpenApkFolderButton(onOpenFolder: () -> Boolean) {
    var showPath by remember { mutableStateOf(false) }

    IconButton(onClick = { if (!onOpenFolder()) showPath = true }) {
        Icon(Icons.Default.FolderOpen, contentDescription = stringResource(R.string.action_open_folder),
            tint = MaterialTheme.colorScheme.primary)
    }

    if (showPath) {
        AlertDialog(
            onDismissRequest = { showPath = false },
            title = { Text(stringResource(R.string.error_open_folder)) },
            text = {
                SelectionContainer { Text("Download/ShizuCoreFetch") }
            },
            confirmButton = {
                TextButton(onClick = { showPath = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        )
    }
}
