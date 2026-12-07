package com.linan.barezen_drive.ui.screens.home

import com.linan.barezen_drive.data.api.userMessage
import com.linan.barezen_drive.ui.component.AppTopBar
import com.linan.barezen_drive.core.dto.ServerStatsDto
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import kotlin.time.Duration.Companion.seconds
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.linan.barezen_drive.ui.theme.LocalPanelAlpha
import com.linan.barezen_drive.ui.theme.hairlineStroke
import com.linan.barezen_drive.core.dto.FileDto
import com.linan.barezen_drive.data.library.LibraryRevision
import com.linan.barezen_drive.data.repo.FilesRepository
import com.linan.barezen_drive.ui.media.FileThumbnail
import com.linan.barezen_drive.ui.media.ThumbnailLoader
import com.linan.barezen_drive.ui.media.formatDateTime
import com.linan.barezen_drive.ui.screens.files.formatFileSize
import com.linan.barezen_drive.ui.screens.preview.PreviewKind
import io.ktor.utils.io.ByteReadChannel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.linan.barezen_drive.data.transfer.rememberDownloadSaver
import com.linan.barezen_drive.i18n.I18n
import com.linan.barezen_drive.ui.component.FileTransferEntryIcon
import com.linan.barezen_drive.ui.shell.bottomBarClearance
import com.linan.barezen_drive.i18n.LocalStrings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.time.Duration.Companion.milliseconds

private const val RECENT_LIMIT = 12
private const val ALBUM_STRIP_SIZE = 12

/**
 * Home tab: an album strip (latest photos, "see all" opens the full
 * monthly timeline), then the most recently changed files. The status
 * dashboard planned for the next phase slots in above the album section.
 */
@Composable
fun HomeScreen(
    repo: FilesRepository,
    thumbs: ThumbnailLoader,
    onOpenAlbum: () -> Unit,
    onPreview: (List<FileDto>, Int) -> Unit,
    themeToggle: (@Composable () -> Unit)? = null,
    onOpenUploads: () -> Unit = {},
    avatar: @Composable () -> Unit = {},
) {
    var recent by remember { mutableStateOf<List<FileDto>?>(null) }
    var album by remember { mutableStateOf<List<FileDto>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    // The album strip used to swallow its failure and simply not render, so a
    // dead network read as "this account has no photos" and the whole section
    // was unrecoverable without switching tabs. Kept apart from `error` so one
    // broken section cannot blank the other.
    var albumError by remember { mutableStateOf<String?>(null) }
    var stats by remember { mutableStateOf<ServerStatsDto?>(null) }
    var statsUnavailable by remember { mutableStateOf(false) }
    var latency by remember { mutableStateOf<Long?>(null) }
    // remembered, not bare: a fresh SnackbarHostState per recomposition means
    // the host renders a different instance than the one a launched coroutine
    // holds, so showSnackbar's message is never drawn and the call never
    // returns - it suspends waiting for a dismissal that cannot happen.
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // One shared saver for the home tab; download failures surface through
    // this screen's snackbar, same as the files screen.
    val saver = rememberDownloadSaver(repo) {
        snackbar.showSnackbar(I18n.strings.downloadFailed)
    }
    // Pending batch delete from the selection bar; confirmed through a dialog
    // like the files screen does - a bare tap must never destroy data.
    var confirmDelete by remember { mutableStateOf<List<FileDto>?>(null) }

    // Sections load independently so one failure cannot blank the page; each
    // reports its own error and offers its own retry.
    fun reload() {
        scope.launch {
            repo.recentFiles(RECENT_LIMIT).fold(
                onSuccess = { recent = it.files; error = null },
                onFailure = { if (recent == null) error = it.userMessage(I18n.strings.loadFailed) },
            )
            repo.album(ALBUM_STRIP_SIZE).fold(
                onSuccess = { album = it.files; albumError = null },
                onFailure = { albumError = it.userMessage(I18n.strings.loadFailed) },
            )
        }
    }

    // Re-read whenever a transfer has put something new on the server. An album
    // backup runs in a worker and finishes whenever it finishes, so "load once
    // when the tab appears" left the recent strip showing yesterday's photos
    // even as the upload it was reporting ran to completion behind it.
    //
    // The delay is the debounce: a backup bumps this once per photo and every
    // bump restarts the effect, cancelling the wait, so only the last one of a
    // burst reaches the network.
    val revision by LibraryRevision.value.collectAsState()
    LaunchedEffect(revision) {
        if (revision > 0L) delay(400.milliseconds)
        reload()
    }

    // Poll only while the screen is actually visible: STARTED/STOPPED bracket
    // the loop, so backgrounding the app stops the stats traffic instead of
    // draining battery against a paused Activity. Five seconds is the quietest
    // tick that still makes the dashboard feel live; the server caches its own
    // snapshot, so polling harder would not add detail.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val s = repo.serverStats().getOrNull()
                if (s != null) {
                    stats = s
                    statsUnavailable = false
                } else if (stats == null) {
                    // Cold start against an unreachable server used to leave the
                    // card on "reading" forever: the error branch keyed on a flag
                    // nothing ever set. Keep showing the last good snapshot when
                    // one exists; only a run with no data at all is an error.
                    statsUnavailable = true
                }
                latency = runCatching { repo.ping() }.getOrNull()
                delay(5.seconds)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = LocalPanelAlpha.current),
        // Lift the snackbar above the floating bottom bar: at scaffold
        // bottom it sits behind the translucent glass and reads as a
        // second, stacked navigation bar (seen on connection errors).
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = bottomBarClearance())) },
        topBar = {
            AppTopBar(
                title = { Text(LocalStrings.current.tabHome) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                actions = {
                    FileTransferEntryIcon(onClick = onOpenUploads)
                    themeToggle?.invoke()
                    avatar()
                },
            )
        },
    ) { pad ->
        // Long-press multi-select over the recent list, same pattern as Files.
        var selected by remember { mutableStateOf(setOf<String>()) }
        val recentList = recent
        // One Column wraps the selection bar and the list: the scaffold
        // places every child of its content slot at (0,0), so siblings
        // would stack on top of each other and the bar would be unusable
        // (same pattern as the files screen).
        Column(Modifier.fillMaxSize().padding(pad)) {
            if (selected.isNotEmpty() && recentList != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { selected = recentList.map { it.id }.toSet() }) {
                        Text(LocalStrings.current.selectAll)
                    }
                    Text(
                        "${selected.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = {
                        selected.forEach { id ->
                            recentList.firstOrNull { it.id == id }?.let {
                                saver(it)
                            }
                        }
                        selected = emptySet()
                    }) { Icon(Icons.Default.Download, contentDescription = LocalStrings.current.actionDownload) }
                    IconButton(onClick = {
                        // Ask first: a bare tap must never destroy data.
                        confirmDelete = recentList.filter { it.id in selected }
                        selected = emptySet()
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = LocalStrings.current.actionDelete,
                            tint = MaterialTheme.colorScheme.error)
                    }
                    IconButton(onClick = { selected = emptySet() }) {
                        Icon(Icons.Default.Close, contentDescription = LocalStrings.current.actionCancel)
                    }
                }
                HorizontalDivider()
            }
            val albumList = album
            // Bottom clearance lets the last rows scroll clear of the floating
            // glass bar while content still flows behind it for the refraction.
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomBarClearance()),
            ) {
                // ---- Server status section ----
                item(key = "server_status") {
                    ServerStatusCard(stats, latency, statsUnavailable)
                }
                // ---- Album section ----
                if (albumError != null) {
                    // The section keeps its place instead of vanishing: a hidden
                    // strip reads as "no photos", a card with a retry reads as
                    // "could not load them".
                    item(key = "album_header") {
                        SectionHeader(
                            title = LocalStrings.current.tabAlbum,
                            action = null,
                            onAction = null,
                        )
                    }
                    item(key = "album_error") {
                        AlbumStripError(message = albumError ?: LocalStrings.current.loadFailed, onRetry = { reload() })
                    }
                } else if (!albumList.isNullOrEmpty()) {
                    item(key = "album_header") {
                        SectionHeader(
                            title = LocalStrings.current.tabAlbum,
                            action = LocalStrings.current.seeAll,
                            onAction = onOpenAlbum,
                        )
                    }
                    item(key = "album_strip") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        ) {
                            items(albumList, key = { it.id }) { file ->
                                Box(Modifier.clickable {
                                    val index = albumList.indexOfFirst { it.id == file.id }.coerceAtLeast(0)
                                    onPreview(albumList, index)
                                }) {
                                    FileThumbnail(file, thumbs, edge = 108.dp)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
                // ---- Recent section ----
                item(key = "recent_header") {
                    SectionHeader(title = LocalStrings.current.homeRecent, action = null, onAction = null)
                }
                if (error != null && recentList == null) {
                    item(key = "recent_error") {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                error ?: LocalStrings.current.loadFailed,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            // Files, album and trash all pair their error text
                            // with a retry. Home did not, so the only way back
                            // was switching tabs and hoping.
                            TextButton(onClick = { reload() }) { Text(LocalStrings.current.actionRetry) }
                        }
                    }
                } else if (recentList == null) {
                    item(key = "recent_loading") {
                        Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (recentList.isEmpty()) {
                    item(key = "recent_empty") {
                        Text(
                            LocalStrings.current.noRecentFiles,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    items(recentList, key = { it.id }) { file ->
                        RecentRow(
                            file = file,
                            thumbs = thumbs,
                            onOpen = { openRecent(file, recentList, onPreview, repo) },
                            selection = selected.ifEmpty { null },
                            onToggleSelect = {
                                selected = selected.toMutableSet().apply {
                                    if (!add(file.id)) remove(file.id)
                                }
                            },
                        )
                    }
                }
            }
        }

        confirmDelete?.let { list ->
            AlertDialog(
                containerColor = MaterialTheme.colorScheme.surface,
                onDismissRequest = { confirmDelete = null },
                title = { Text(LocalStrings.current.deleteFile) },
                text = { Text(LocalStrings.current.confirmDeleteCount(list.size)) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = null
                        scope.launch {
                            var failed = 0
                            list.forEach { f -> if (repo.deleteFile(f.id).isFailure) failed++ }
                            // Success was silent here while a single delete
                            // reports; same operation, same wording, both ways.
                            snackbar.showSnackbar(
                                if (failed > 0) I18n.strings.deleteFailed
                                else I18n.strings.deletedCount(list.size),
                            )
                            reload()
                        }
                    }) { Text(LocalStrings.current.actionDelete, color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = null }) { Text(LocalStrings.current.actionCancel) }
                },
            )
        }
    }
}

private fun openRecent(
    file: FileDto,
    listing: List<FileDto>,
    onPreview: (List<FileDto>, Int) -> Unit,
    repo: FilesRepository,
) {
    when (PreviewKind.of(file)) {
        PreviewKind.IMAGE -> {
            val images = listing.filter { PreviewKind.of(it) == PreviewKind.IMAGE }
            val index = images.indexOfFirst { it.id == file.id }.coerceAtLeast(0)
            onPreview(images, index)
        }
        PreviewKind.VIDEO, PreviewKind.AUDIO, PreviewKind.TEXT, PreviewKind.PDF, PreviewKind.DOCUMENT ->
            onPreview(listOf(file), 0)
        // Unknown types open the preview too (its Unsupported pane offers an
        // explicit download): tapping a file must never silently start one.
        PreviewKind.OTHER -> onPreview(listOf(file), 0)
    }
}

/**
 * Placeholder in the album strip's slot when its request failed. A flat panel
 * with the reason and a retry - no spinner (the request already finished) and
 * no empty-state icon, which would claim there is nothing to show.
 */
@Composable
private fun AlbumStripError(message: String, onRetry: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = LocalPanelAlpha.current),
        border = hairlineStroke(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) { Text(LocalStrings.current.actionRetry) }
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String?, onAction: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A quiet label, not a coloured title with an icon: the rows below are
        // the content, and section chrome must not out-weigh them.
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        if (action != null && onAction != null) {
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun RecentRow(
    file: FileDto,
    thumbs: ThumbnailLoader,
    onOpen: () -> Unit,
    selection: Set<String>? = null,
    onToggleSelect: () -> Unit = {},
) {
    val isSelected = selection?.contains(file.id) == true
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { if (selection != null) onToggleSelect() else onOpen() },
                onLongClick = onToggleSelect,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileThumbnail(file, thumbs, edge = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                file.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${formatFileSize(file.size)} · ${formatDateTime(file.updatedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (selection != null) {
            IconButton(onClick = onToggleSelect) {
                Icon(
                    if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Throughput for the status card. Whole units, no space: this string has to fit a
 * fifth of a 304dp row, and "27.1 KB/s" does not. Nobody reads a difference between
 * 27 and 27.1 in a live rate, and each tier divides to at least 1, so no row shows
 * "0KB/s".
 */
private fun formatBytesPerSec(v: Long): String = when {
    v < 0 -> "—"
    v < 1024L -> "${v}B/s"
    v < 1024L * 1024L -> "${v / 1024}KB/s"
    v < 1024L * 1024L * 1024L -> "${v / 1048576}MB/s"
    else -> "${v / 1073741824}GB/s"
}

/** Top server status panel: CPU / memory / disk / latency / up-down throughput. */
@Composable
private fun ServerStatusCard(stats: ServerStatsDto?, latency: Long?, unavailable: Boolean = false) {
    val panelAlpha = LocalPanelAlpha.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = (panelAlpha * 1.4f).coerceIn(0.55f, 0.97f)),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = hairlineStroke(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.MonitorHeart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(LocalStrings.current.serverStatus, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.weight(1f))
                Text(
                    latency?.let { "${it}ms" } ?: "—",
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        latency == null -> MaterialTheme.colorScheme.onSurfaceVariant
                        latency < 100 -> MaterialTheme.colorScheme.primary
                        latency < 400 -> MaterialTheme.typography.labelMedium.color
                        else -> MaterialTheme.colorScheme.error
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
            when {
            stats == null && !unavailable -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(LocalStrings.current.readingServerStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            stats == null -> {
                // Server unreachable: say so instead of spinning forever.
                Text(
                    LocalStrings.current.networkCannotConnect,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            else -> {
                Row(
                    Modifier.fillMaxWidth(),
                    // Fixed gaps, not SpaceBetween: five weighted columns already
                    // fill the row, so the only thing SpaceBetween can distribute is
                    // nothing - and the values then touch across the column borders.
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val cpuFrac = if (stats.cpuPercent < 0) 0f else (stats.cpuPercent / 100.0).toFloat()
                    val memFrac = if (stats.memTotalBytes <= 0) 0f else stats.memUsedBytes.toFloat() / stats.memTotalBytes
                    // The chip reads "free disk", so the ring has to show the
                    // free share; it used to paint the used share under that
                    // label, which made the two disagree at a glance.
                    val diskFreeFrac = if (stats.diskTotalBytes <= 0 || stats.diskFreeBytes < 0) 0f
                        else (stats.diskFreeBytes.toFloat() / stats.diskTotalBytes).coerceIn(0f, 1f)

                    MetricChip("CPU", if (stats.cpuPercent < 0) "—" else "${stats.cpuPercent.toInt()}%", cpuFrac, Modifier.weight(1f))
                    MetricChip(LocalStrings.current.metricMemory, if (stats.memTotalBytes <= 0) "—" else formatFileSize(stats.memUsedBytes, compact = true), memFrac, Modifier.weight(1f))
                    MetricChip(LocalStrings.current.metricDiskFree, if (stats.diskFreeBytes < 0) "—" else formatFileSize(stats.diskFreeBytes, compact = true), diskFreeFrac, Modifier.weight(1f))
                    MetricChip(LocalStrings.current.actionDownload, formatBytesPerSec(stats.netRxBytesPerSec), null, Modifier.weight(1f))
                    MetricChip(LocalStrings.current.actionUpload, formatBytesPerSec(stats.netTxBytesPerSec), null, Modifier.weight(1f))
                }
            }
            }
        }
    }
}

@Composable
private fun MetricChip(
    label: String,
    value: String,
    usageFraction: Float? = null,
    modifier: Modifier = Modifier,
) {
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val progress = MaterialTheme.colorScheme.primary
    Column(modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (usageFraction != null) {
            Spacer(Modifier.height(4.dp))
            Box(Modifier.size(20.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 2.5.dp.toPx()
                    drawArc(
                        color = track,
                        startAngle = -90f, sweepAngle = 360f, useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = progress,
                        startAngle = -90f, sweepAngle = 360f * usageFraction.coerceIn(0f, 1f), useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}
