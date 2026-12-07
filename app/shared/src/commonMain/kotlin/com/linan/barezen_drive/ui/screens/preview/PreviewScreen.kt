package com.linan.barezen_drive.ui.screens.preview

import com.linan.barezen_drive.ui.component.AppTopBar
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.linan.barezen_drive.core.dto.FileDto
import io.ktor.utils.io.ByteReadChannel
import com.linan.barezen_drive.data.library.LibraryRevision
import com.linan.barezen_drive.data.repo.FilesRepository
import com.linan.barezen_drive.i18n.I18n
import com.linan.barezen_drive.i18n.LocalStrings
import com.linan.barezen_drive.ui.media.formatDateTime
import com.linan.barezen_drive.ui.screens.files.formatFileSize
import com.linan.barezen_drive.platform.copyToClipboard
import com.linan.barezen_drive.data.transfer.rememberDownloadSaver
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Button
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.linan.barezen_drive.ui.theme.LocalPanelAlpha

/**
 * Full-screen preview. The pager swipes across the whole collection like a
 * phone gallery; with [showActions] a bottom bar offers download, share, info,
 * favorite, archive and delete for the item currently in view. The album is
 * behind a backstack entry, so returning to it (which [onBack] does right
 * after an archive or delete) reloads the list and the change is visible.
 */
@Composable
fun PreviewScreen(
    files: List<FileDto>,
    initialIndex: Int,
    repo: FilesRepository,
    onBack: () -> Unit,
    showActions: Boolean = false,
) {
    var index by remember(initialIndex, files) {
        mutableIntStateOf(initialIndex.coerceIn(0, (files.size - 1).coerceAtLeast(0)))
    }
    val file = files.getOrNull(index) ?: return
    val scope = rememberCoroutineScope()
    // remembered, not bare: a fresh SnackbarHostState per recomposition means
    // the host renders a different instance than the one a launched coroutine
    // holds, so showSnackbar's message is never drawn and the call never
    // returns - it suspends waiting for a dismissal that cannot happen.
    val snackbar = remember { SnackbarHostState() }
    // The row itself carries the detail; the screen only says it failed.
    val saver = rememberDownloadSaver(repo) {
        snackbar.showSnackbar(I18n.strings.downloadFailed)
    }

    var showInfo by remember { mutableStateOf(false) }
    var shareUrl by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Optimistic flag state so the icons react instantly; a failed request
    // rolls the flag back and reports through the snackbar.
    var favorited by remember(file.id) { mutableStateOf(file.isFavorite) }
    var archived by remember(file.id) { mutableStateOf(file.archivedAt != null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = LocalPanelAlpha.current),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            AppTopBar(
                title = { Text(file.name, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = LocalStrings.current.actionBack)
                    }
                },
            )
        },
        bottomBar = {
            if (showActions) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // A custom bottomBar gets no window insets from Scaffold,
                        // so the action row was sitting under the system
                        // navigation bar. Bottom + horizontal only: safeDrawing
                        // also carries the status-bar top inset, which a
                        // bottom-docked row must not claim.
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                            ),
                        )
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    IconButton(onClick = {
                        saver(file)
                    }) {
                        Icon(Icons.Default.Download, contentDescription = LocalStrings.current.actionDownload)
                    }
                    IconButton(onClick = {
                        scope.launch {
                            repo.createShare(fileId = file.id).fold(
                                onSuccess = { shareUrl = it.url },
                                onFailure = { snackbar.showSnackbar(I18n.strings.operationFailed) },
                            )
                        }
                    }) {
                        Icon(Icons.Default.Share, contentDescription = LocalStrings.current.actionShare)
                    }
                    IconButton(onClick = { showInfo = true }) {
                        Icon(Icons.Default.Info, contentDescription = LocalStrings.current.actionInfo)
                    }
                    IconButton(onClick = {
                        val next = !favorited
                        favorited = next
                        scope.launch {
                            repo.setFavorite(file.id, next).onFailure {
                                favorited = !next
                                snackbar.showSnackbar(I18n.strings.operationFailed)
                            }
                        }
                    }) {
                        Icon(
                            if (favorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (favorited) LocalStrings.current.actionUnfavorite
                            else LocalStrings.current.actionFavorite,
                            tint = if (favorited) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = {
                        val next = !archived
                        scope.launch {
                            repo.setArchived(file.id, next).fold(
                                onSuccess = {
                                    archived = next
                                    // Server content changed: the lists behind
                                    // (album/files/home) must drop this item.
                                    LibraryRevision.bump()
                                    // Archiving hides the photo from the timeline, so
                                    // the viewer leaves it right away; returning pops
                                    // the preview and the album reloads.
                                    if (next) onBack()
                                },
                                onFailure = { snackbar.showSnackbar(I18n.strings.operationFailed) },
                            )
                        }
                    }) {
                        Icon(
                            Icons.Default.Archive,
                            contentDescription = if (archived) LocalStrings.current.actionUnarchive
                            else LocalStrings.current.actionArchive,
                        )
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = LocalStrings.current.actionDelete,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
    ) { pad ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
        ) {
            when (PreviewKind.of(file)) {
                PreviewKind.IMAGE -> ImageViewer(
                    files = files,
                    initialIndex = index,
                    repo = repo,
                    onPageChange = { index = it },
                )
                PreviewKind.VIDEO -> PlatformMediaPlayer(file, repo, isAudio = false)
                PreviewKind.AUDIO -> PlatformMediaPlayer(file, repo, isAudio = true)
                PreviewKind.TEXT -> TextViewer(file, repo)
                PreviewKind.PDF -> PlatformPdfViewer(file, repo)
                PreviewKind.DOCUMENT -> OfficeViewer(file, repo)
                PreviewKind.OTHER -> Unsupported(file, repo, saver)
            }
        }
    }

    if (showInfo) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = { showInfo = false },
            title = { Text(LocalStrings.current.actionInfo) },
            text = {
                Column {
                    InfoLine(LocalStrings.current.infoName, file.name)
                    InfoLine(LocalStrings.current.infoSize, formatFileSize(file.size))
                    InfoLine(LocalStrings.current.infoModified, formatDateTime(file.updatedAt))
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text(LocalStrings.current.actionClose) }
            },
        )
    }

    shareUrl?.let { url ->
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = { shareUrl = null },
            title = { Text(LocalStrings.current.actionShare) },
            text = { Text(url) },
            confirmButton = {
                val copiedLabel = LocalStrings.current.copied
                TextButton(onClick = {
                    scope.launch {
                        copyToClipboard(url)
                        shareUrl = null
                    }
                }) { Text(copiedLabel) }
            },
            dismissButton = {
                TextButton(onClick = { shareUrl = null }) { Text(LocalStrings.current.actionCancel) }
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = { confirmDelete = false },
            title = { Text(LocalStrings.current.deleteFile) },
            text = { Text(LocalStrings.current.confirmDeleteFile(file.name)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        repo.deleteFile(file.id).fold(
                            onSuccess = {
                                // The row is gone server-side; bump before
                                // leaving so the lists behind reload fresh.
                                LibraryRevision.bump()
                                onBack()
                            },
                            onFailure = { snackbar.showSnackbar(I18n.strings.deleteFailed) },
                        )
                    }
                }) { Text(LocalStrings.current.actionDelete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(LocalStrings.current.actionCancel) }
            },
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Unsupported(file: FileDto, repo: FilesRepository, onDownload: (FileDto) -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(file.name, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                LocalStrings.current.previewUnsupported,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            // The explicit action replaces the old tap-to-download surprise.
            Button(
                onClick = { onDownload(file) },
                colors = com.linan.barezen_drive.ui.theme.filledButtonColors(),
            ) {
                Text(LocalStrings.current.actionDownload)
            }
        }
    }
}
