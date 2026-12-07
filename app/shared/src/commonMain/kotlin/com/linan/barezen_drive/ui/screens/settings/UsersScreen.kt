package com.linan.barezen_drive.ui.screens.settings

import com.linan.barezen_drive.data.api.ApiFailure
import com.linan.barezen_drive.data.api.userMessage
import com.linan.barezen_drive.ui.component.AppTopBar
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.linan.barezen_drive.core.dto.AdminUserDto
import com.linan.barezen_drive.i18n.I18n
import com.linan.barezen_drive.i18n.LocalStrings
import com.linan.barezen_drive.ui.component.EmptyState
import com.linan.barezen_drive.ui.media.formatDateTime
import kotlinx.coroutines.launch
import androidx.compose.material3.CircularProgressIndicator
import com.linan.barezen_drive.ui.theme.LocalPanelAlpha

/**
 * Owner-facing account list: who registered, how much they store, and a
 * destructive delete that removes the account with all of its data. The
 * signed-in owner is marked so they do not delete themselves by accident.
 */
@Composable
fun UsersScreen(
    currentUserId: String?,
    users: suspend () -> List<AdminUserDto>,
    onDelete: suspend (AdminUserDto) -> Unit,
    onBack: () -> Unit,
) {
    var list by remember { mutableStateOf<List<AdminUserDto>?>(null) }
    var deleting by remember { mutableStateOf<AdminUserDto?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    // A 403 is a permission answer, not a transport failure: retrying cannot
    // succeed, so the empty state must not offer it. Tracked from the failure
    // itself - matching the server's Chinese message text broke on any wording
    // change and only worked in one language.
    var retryable by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun reload() {
        scope.launch {
            list = null
            runCatching { users() }.fold(
                onSuccess = { list = it; error = null },
                onFailure = {
                    error = it.userMessage(I18n.strings.loadFailed)
                    retryable = (it as? ApiFailure.Http)?.httpStatus != 403
                    list = emptyList()
                },
            )
        }
    }
    LaunchedEffect(Unit) { reload() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = LocalPanelAlpha.current),
        topBar = {
            AppTopBar(
                title = { Text(LocalStrings.current.userManagement) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = LocalStrings.current.actionBack)
                    }
                },
            )
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            // Local copy so the empty check below smart-casts: `list` is a
            // delegated property and cannot.
            val users = list
            Text(
                LocalStrings.current.userManagementHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            when {
                // A 403 here is a permission answer, not a failure to retry: the
                // old block offered "重试" for it, which could never succeed, on
                // a page that was otherwise one red line and a lot of white
                // space. Icon + sentence + a way out, per the empty-state spec.
                error != null -> EmptyState(
                    icon = Icons.Default.Lock,
                    title = LocalStrings.current.ownerOnlyTitle,
                    subtitle = error,
                    modifier = Modifier.fillMaxSize(),
                    // Retry only for transport failures: a rejected permission
                    // has nothing to retry, and offering it implied otherwise.
                    actionLabel = if (retryable) LocalStrings.current.actionRetry else null,
                    onAction = { error = null; reload() },
                )
                users == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                // An owner who has just installed the server has nobody to list.
                // That used to render an empty LazyColumn: a full page of white
                // with the hint at the top, which reads as a load that never
                // finished rather than as a genuinely empty list.
                users.isEmpty() -> EmptyState(
                    icon = Icons.Default.People,
                    title = LocalStrings.current.noUsersYet,
                    modifier = Modifier.fillMaxSize(),
                )
                else -> LazyColumn {
                    items(users, key = { it.id }) { user ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AccountAvatar(user.username)
                            Spacer(Modifier.padding(horizontal = 6.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(user.username, style = MaterialTheme.typography.bodyLarge)
                                    if (user.id == currentUserId) {
                                        Spacer(Modifier.padding(horizontal = 4.dp))
                                        Text(
                                            LocalStrings.current.you,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                Text(
                                    formatDateTime(user.createdAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                LocalStrings.current.fileCount(user.fileCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            IconButton(onClick = { deleting = user }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = LocalStrings.current.actionDelete,
                                    tint = if (user.id == currentUserId) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    deleting?.let { user ->
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = { deleting = null },
            title = { Text(LocalStrings.current.deleteUser) },
            text = {
                Text(
                    if (user.id == currentUserId) LocalStrings.current.deleteUserSelfWarning
                    else LocalStrings.current.deleteUserWarning(user.username),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    scope.launch {
                        // onDelete throws on failure. A failed delete must keep
                        // its error visible; reloading only on success (and a
                        // reload clears the error, so it must not run after one).
                        runCatching { onDelete(user) }.fold(
                            onSuccess = { reload() },
                            onFailure = { e ->
                                error = e.userMessage(I18n.strings.operationFailed)
                                retryable = true
                            },
                        )
                    }
                }) { Text(LocalStrings.current.actionDelete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(LocalStrings.current.actionCancel) }
            },
        )
    }
}
