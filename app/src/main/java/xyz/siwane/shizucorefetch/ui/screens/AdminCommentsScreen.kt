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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import xyz.siwane.shizucorefetch.R
import coil.compose.AsyncImage
import xyz.siwane.shizucorefetch.network.GitHubComment
import xyz.siwane.shizucorefetch.viewmodel.MainViewModel

/** Shared Worker moderation; a prior account name is never proof of access. */
@Composable
fun AdminCommentsScreen(
    mainViewModel: MainViewModel,
    currentUsername: String = "",
    onOpenComment: (appTitle: String, commentId: Long) -> Unit = { _, _ -> },
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allComments by mainViewModel.allComments.collectAsState()
    val isLoading by mainViewModel.isLoadingAllComments.collectAsState()
    val error by mainViewModel.allCommentsError.collectAsState()
    val bans by mainViewModel.adminBans.collectAsState()
    val permissions by mainViewModel.commentPermissions.collectAsState()
    val busy by mainViewModel.isModerating.collectAsState()
    val bannedUserLogins = remember(bans) { bans.mapTo(mutableSetOf()) { it.login } }

    var commentPendingDelete by remember { mutableStateOf<GitHubComment?>(null) }
    var commentPendingBan by remember { mutableStateOf<GitHubComment?>(null) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(0) } // 0 all, 1 hidden, 2 banned authors
    // Search and filter run on the list already returned by the worker; nothing here grants any permission.
    val visibleComments = remember(allComments, query, filter, bannedUserLogins, currentUsername) {
        val needle = query.trim().lowercase()
        allComments.filter { entry ->
            val login = (entry.comment.user?.login ?: "").lowercase()
            // The moderator's own comments are not moderated from here.
            if (currentUsername.isNotBlank() && login == currentUsername.lowercase()) return@filter false
            val passes = when (filter) {
                1 -> entry.hidden
                2 -> login.isNotBlank() && bannedUserLogins.contains(login)
                else -> true
            }
            passes && (needle.isEmpty() || login.contains(needle) ||
                entry.appTitle.lowercase().contains(needle) || entry.comment.body.lowercase().contains(needle))
        }
    }

    LaunchedEffect(Unit) { mainViewModel.refreshCommentPermissions() }
    LaunchedEffect(permissions) {
        if (permissions.isNotEmpty()) mainViewModel.loadAllCentralReviewComments()
    }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            }
            Text(
                text = stringResource(R.string.moderation_comments),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(enabled = !busy && !isLoading, onClick = {
                mainViewModel.refreshCommentPermissions()
                mainViewModel.loadAllCentralReviewComments()
            }) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
            }
        }

        if (permissions.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.moderation_access_unavailable))
            }
        } else if (isLoading && allComments.isEmpty() && bans.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                error?.let { message ->
                    item(key = "error") { Text(message, color = MaterialTheme.colorScheme.error) }
                }
                if (bans.isNotEmpty()) {
                    item(key = "ban-heading") {
                        Text(stringResource(R.string.moderation_banned_users_list), style = MaterialTheme.typography.titleMedium)
                    }
                    items(bans, key = { "user-" + it.login }) { ban ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("@${ban.login}", fontWeight = FontWeight.Bold)
                                if (ban.reason.isNotBlank()) Text(ban.reason, style = MaterialTheme.typography.bodySmall)
                            }
                            if ("users.unban" in permissions) {
                                TextButton(onClick = { mainViewModel.adminUnbanUser(ban.login) }, enabled = !busy) {
                                    Text(stringResource(R.string.moderation_unban_author))
                                }
                            }
                        }
                    }
                }
                item(key = "search") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.OutlinedTextField(
                            value = query,
                            onValueChange = { query = it.take(80) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium,
                            placeholder = { Text(stringResource(R.string.moderation_search)) },
                            shape = RoundedCornerShape(14.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(R.string.moderation_filter_all, R.string.moderation_filter_hidden, R.string.moderation_filter_banned)
                                .forEachIndexed { index, label ->
                                    androidx.compose.material3.FilterChip(
                                        selected = filter == index,
                                        onClick = { filter = index },
                                        label = { Text(stringResource(label), style = MaterialTheme.typography.labelMedium) }
                                    )
                                }
                        }
                    }
                }
                if (allComments.isEmpty() && error == null) {
                    item(key = "empty-comments") { Text(stringResource(R.string.moderation_no_comments)) }
                } else if (visibleComments.isEmpty() && error == null) {
                    item(key = "no-results") { Text(stringResource(R.string.moderation_no_results)) }
                }
                items(visibleComments, key = { "comment-" + it.comment.id }) { entry ->
                    val comment = entry.comment
                    val login = (comment.user?.login ?: "").lowercase()
                    val isBanned = login.isNotBlank() && bannedUserLogins.contains(login)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .clickable { onOpenComment(entry.appTitle, comment.id) }
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val avatarUrl = comment.user?.avatar_url
                            if (!avatarUrl.isNullOrEmpty()) {
                                AsyncImage(
                                    model = avatarUrl,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp).clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier.size(32.dp).clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text((comment.user?.login ?: "?").take(1).uppercase(), fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = comment.user?.login ?: "unknown",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (isBanned) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.moderation_banned),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                if (entry.appTitle.isNotBlank()) {
                                    Text(
                                        text = entry.appTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = comment.created_at.take(10),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = comment.body, style = MaterialTheme.typography.bodyMedium)

                        Spacer(modifier = Modifier.height(10.dp))
                        if (entry.hidden) {
                            Text(stringResource(R.string.moderation_hidden_comment),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if ("comments.hide" in permissions) {
                                AdminActionTile(
                                    icon = if (entry.hidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    label = stringResource(if (entry.hidden) R.string.moderation_restore_comment else R.string.moderation_hide_comment),
                                    tint = MaterialTheme.colorScheme.primary,
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f)
                                ) { mainViewModel.adminSetCommentHidden(comment.id, !entry.hidden) }
                            }
                            if ("comments.delete" in permissions) {
                                AdminActionTile(
                                    icon = Icons.Default.Delete,
                                    label = stringResource(R.string.comment_delete),
                                    tint = MaterialTheme.colorScheme.error,
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f)
                                ) { commentPendingDelete = comment }
                            }
                            if (login.isNotBlank() && isBanned && "users.unban" in permissions) {
                                AdminActionTile(
                                    icon = Icons.Default.LockOpen,
                                    label = stringResource(R.string.moderation_unban_author),
                                    tint = MaterialTheme.colorScheme.primary,
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f)
                                ) { mainViewModel.adminUnbanUser(login) }
                            } else if (login.isNotBlank() && !isBanned && "users.ban" in permissions) {
                                AdminActionTile(
                                    icon = Icons.Default.Block,
                                    label = stringResource(R.string.moderation_ban_author),
                                    tint = MaterialTheme.colorScheme.error,
                                    enabled = !busy,
                                    modifier = Modifier.weight(1f)
                                ) { commentPendingBan = comment }
                            }
                        }
                    }
                }
            }
        }
    }

    if (commentPendingDelete != null && "comments.delete" in permissions) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { commentPendingDelete = null },
            title = { Text(text = stringResource(R.string.moderation_delete_comment), fontWeight = FontWeight.Bold) },
            text = { Text(text = stringResource(R.string.moderation_delete_irreversible)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    mainViewModel.adminDeleteComment(commentPendingDelete!!.id)
                    commentPendingDelete = null
                }) {
                    Text(text = stringResource(R.string.comment_delete), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { commentPendingDelete = null }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (commentPendingBan != null && "users.ban" in permissions) {
        val targetLogin = commentPendingBan?.user?.login ?: ""
        BanDurationDialog(
            title = stringResource(R.string.moderation_ban_user, targetLogin),
            subtitle = stringResource(R.string.moderation_ban_user_effect),
            onDismiss = { commentPendingBan = null },
            onConfirm = { reason, durationDays ->
                if (targetLogin.isNotBlank()) {
                    mainViewModel.adminBanUser(targetLogin, reason, durationDays)
                }
            }
        )
    }
}

/** Equal-width action cell used in the horizontal grid under each comment. */
@Composable
private fun AdminActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val color = if (enabled) tint else tint.copy(alpha = 0.4f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.10f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 9.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
