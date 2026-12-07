package com.linan.barezen_drive.ui.screens.trash

import com.linan.barezen_drive.data.library.LibraryRevision
import com.linan.barezen_drive.data.api.userMessage
import com.linan.barezen_drive.ui.component.AppTopBar
import com.linan.barezen_drive.ui.component.EmptyState
import com.linan.barezen_drive.ui.component.SkeletonList
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.linan.barezen_drive.core.dto.FileDto
import com.linan.barezen_drive.core.dto.TrashResponse
import com.linan.barezen_drive.data.repo.FilesRepository
import com.linan.barezen_drive.i18n.I18n
import com.linan.barezen_drive.i18n.LocalStrings
import com.linan.barezen_drive.ui.media.ThumbnailLoader
import com.linan.barezen_drive.ui.media.fileIcon
import com.linan.barezen_drive.ui.theme.LocalPanelAlpha
import kotlinx.coroutines.launch

/** One page of the trash plus the cursor for the next, older one. */
private data class TrashUi(val files: List<FileDto>, val nextCursor: String? = null)

/**
 * Trash: soft-deleted files that keep their bytes for the retention window.
 * Each row can be restored to the timeline or purged permanently; the header
 * action empties the whole trash after an explicit confirmation. A live file
 * id can never reach here (plain delete is the only thing that lands a row in
 * the trash), and rows past the window are dropped by the server cleanup loop.
 *
 * The server answers with one page (100 newest trashed rows) plus a cursor:
 * the trash can hold every photo the account ever deleted, and one response
 * carrying all of them is what made opening this screen expensive after a bulk
 * delete. [loadMorePage] fetches the page after a cursor and appends it; while
 * it is null the screen shows the first page and hides the footer, because a
 * "load more" button that cannot load anything is worse than no button.
 */
@Composable
fun TrashScreen(
    repo: FilesRepository,
    thumbs: ThumbnailLoader,
    onBack: () -> Unit,
    onPreview: (List<FileDto>, Int) -> Unit,
    loadMorePage: (suspend (cursor: String) -> Result<TrashResponse>)? = null,
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val strings = LocalStrings.current
    var state by remember { mutableStateOf<TrashUi?>(null) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var loadMoreError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmEmpty by remember { mutableStateOf(false) }
    var confirmPurge by remember { mutableStateOf<FileDto?>(null) }
    val files = state?.files.orEmpty()

    fun load() {
        loading = true
        scope.launch {
            repo.trash().fold(
                onSuccess = { state = TrashUi(it.files, it.nextCursor); error = null; loadMoreError = null },
                onFailure = { error = it.userMessage(I18n.strings.loadFailed) },
            )
            loading = false
        }
    }
    LaunchedEffect(Unit) { load() }

    /** Fetches the next page and appends it; the rows already on screen stay put. */
    fun loadMore() {
        val cursor = state?.nextCursor ?: return
        val fetch = loadMorePage ?: return
        if (loadingMore) return
        loadingMore = true
        loadMoreError = null
        scope.launch {
            fetch(cursor).fold(
                onSuccess = { page ->
                    val current = state ?: return@fold
                    // Append de-duplicated by id: a file trashed or restored
                    // between pages can shift the cursor and hand back a row
                    // the grid already shows.
                    val known = current.files.mapTo(HashSet()) { it.id }
                    state = current.copy(
                        files = current.files + page.files.filter { known.add(it.id) },
                        nextCursor = page.nextCursor,
                    )
                    loadingMore = false
                },
                onFailure = {
                    // The rows already loaded stay; the footer offers a retry.
                    loadMoreError = it.userMessage(I18n.strings.loadFailed)
                    loadingMore = false
                },
            )
        }
    }

    // A row leaving the trash is dropped from the loaded pages in place, the
    // cursor untouched: the remaining pages are still the same keyset walk.
    fun dropRow(id: String) {
        state = state?.let { it.copy(files = it.files.filterNot { f -> f.id == id }) }
    }

    fun restore(file: FileDto) {
        scope.launch {
            repo.restoreFromTrash(file.id).fold(
                onSuccess = {
                    dropRow(file.id)
                    // The file is live again: home and the album have to
                    // re-read their first page.
                    LibraryRevision.bump()
                    snackbar.showSnackbar(strings.restored)
                },
                onFailure = { snackbar.showSnackbar(I18n.strings.operationFailed) },
            )
        }
    }
    fun purge(file: FileDto) {
        scope.launch {
            repo.deleteForever(file.id).fold(
                onSuccess = { dropRow(file.id); snackbar.showSnackbar(strings.deletedForever) },
                onFailure = { snackbar.showSnackbar(I18n.strings.operationFailed) },
            )
        }
    }
    fun empty() {
        scope.launch {
            repo.emptyTrash().fold(
                onSuccess = { state = TrashUi(emptyList()); snackbar.showSnackbar(strings.trashEmptied) },
                onFailure = { snackbar.showSnackbar(I18n.strings.operationFailed) },
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = LocalPanelAlpha.current),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            AppTopBar(
                title = { Text(strings.trashTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.actionBack)
                    }
                },
                actions = {
                    if (files.isNotEmpty()) {
                        IconButton(onClick = { confirmEmpty = true }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = strings.actionEmptyTrash)
                        }
                    }
                },
            )
        },
    ) { pad ->
        when {
            loading && files.isEmpty() -> SkeletonList(
                modifier = Modifier.fillMaxSize().padding(pad).padding(top = 8.dp),
                rows = 6,
            )
            error != null && files.isEmpty() -> Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error ?: strings.loadFailed, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { error = null; load() }) { Text(strings.actionRetry) }
                }
            }
            files.isEmpty() -> Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = Icons.Default.DeleteSweep,
                    title = strings.trashEmpty,
                    subtitle = strings.autoCleanupHint,
                )
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                modifier = Modifier.fillMaxSize().padding(pad),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(12.dp),
            ) {
                // Indexed, because the card needs the row's position to open the
                // pager at the right page: `indexOfFirst` inside the item lambda
                // re-scanned the whole list for every row on every rebind, so one
                // restore over a five-thousand-row trash cost tens of millions of
                // comparisons to repaint a screen that already knew the index.
                itemsIndexed(files, key = { _, f -> f.id }) { index, file ->
                    TrashCard(
                        file = file,
                        thumbs = thumbs,
                        onOpen = { onPreview(files, index) },
                        onRestore = { restore(file) },
                        onPurge = { confirmPurge = file },
                    )
                }
                // Load-more footer, only while older pages actually exist and
                // something can fetch them: a footer that shows an error or a
                // spinner the screen can never resolve is worse than none.
                if (state?.nextCursor != null && loadMorePage != null) {
                    item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                            when {
                                loadMoreError != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        loadMoreError!!,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    TextButton(onClick = { loadMore() }) { Text(strings.actionRetry) }
                                }
                                loadingMore -> CircularProgressIndicator(Modifier.size(24.dp))
                                else -> TextButton(onClick = { loadMore() }) { Text(strings.loadMore) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = { confirmEmpty = false },
            title = { Text(strings.actionEmptyTrash) },
            text = { Text(strings.confirmEmptyTrash) },
            confirmButton = {
                TextButton(onClick = { confirmEmpty = false; empty() }) { Text(strings.actionConfirm, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmEmpty = false }) { Text(strings.actionCancel) } },
        )
    }
    confirmPurge?.let { target ->
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = { confirmPurge = null },
            title = { Text(strings.actionDeleteForever) },
            text = { Text(strings.confirmDeleteForeverNamed(target.name)) },
            confirmButton = {
                TextButton(onClick = { confirmPurge = null; purge(target) }) { Text(strings.actionConfirm, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmPurge = null }) { Text(strings.actionCancel) } },
        )
    }
}

@Composable
private fun TrashCard(
    file: FileDto,
    thumbs: ThumbnailLoader,
    onOpen: () -> Unit,
    onRestore: () -> Unit,
    onPurge: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        CoverThumbnail(file, thumbs, Modifier.fillMaxWidth().aspectRatio(1f).clickable(onClick = onOpen))
        Text(
            file.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(2.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onRestore) {
                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(4.dp))
                Text(LocalStrings.current.actionRestore)
            }
            TextButton(onClick = onPurge) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.size(4.dp))
                Text(LocalStrings.current.actionDeleteForever, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun CoverThumbnail(file: FileDto, thumbs: ThumbnailLoader, modifier: Modifier = Modifier) {
    var bitmap by remember(file.id) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(file.id) { bitmap = thumbs.load(file.id) }
    val bmp = bitmap
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        if (bmp != null && bmp.width > 0 && bmp.height > 0) {
            Image(bitmap = bmp, contentDescription = file.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(fileIcon(file.mimeType), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
