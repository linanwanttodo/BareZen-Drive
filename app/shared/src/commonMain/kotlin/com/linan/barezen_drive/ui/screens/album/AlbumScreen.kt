package com.linan.barezen_drive.ui.screens.album

import com.linan.barezen_drive.data.api.userMessage
import com.linan.barezen_drive.ui.component.AppTopBar
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.CalendarViewDay
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.ViewAgenda
import com.linan.barezen_drive.ui.component.AlbumTransferEntryIcon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.linan.barezen_drive.ui.theme.HairlineWidth
import com.linan.barezen_drive.ui.theme.LocalPanelAlpha
import com.linan.barezen_drive.ui.theme.hairlineColor
import com.linan.barezen_drive.core.dto.FileDto
import com.linan.barezen_drive.data.library.LibraryRevision
import com.linan.barezen_drive.data.repo.FilesRepository
import com.linan.barezen_drive.data.upload.UploadManager
import com.linan.barezen_drive.platform.PickedFile
import com.linan.barezen_drive.platform.rememberImagePicker
import com.linan.barezen_drive.platform.monotonicNowMs
import com.linan.barezen_drive.platform.deviceName
import com.linan.barezen_drive.platform.legacyDeviceName
import com.linan.barezen_drive.data.repo.AlbumFolder
import com.linan.barezen_drive.ui.media.ThumbnailLoader
import com.linan.barezen_drive.ui.media.fileIcon
import com.linan.barezen_drive.ui.media.formatDateTime
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import com.linan.barezen_drive.i18n.I18n
import com.linan.barezen_drive.ui.shell.albumBarClearance
import com.linan.barezen_drive.ui.shell.bottomBarClearance
import com.linan.barezen_drive.i18n.LocalStrings
import com.linan.barezen_drive.ui.component.EmptyState
import com.linan.barezen_drive.ui.component.SkeletonGrid
import com.linan.barezen_drive.platform.copyToClipboard
import com.linan.barezen_drive.data.transfer.rememberDownloadSaver
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import kotlin.time.Duration.Companion.milliseconds

private const val PAGE_SIZE = 200

/** One local calendar day of the timeline. */
private data class DaySection(val day: String, val files: List<FileDto>)

private data class CollectionTile(val name: String, val folderId: String, val cover: FileDto?)

/** Album display time: capture time when the device provided it, else upload time. */
internal fun albumTime(file: FileDto): String = file.takenAt ?: file.updatedAt

/**
 * Buckets the timeline into local calendar days, newest first. Both timeline
 * layouts section on this: which day a photo belongs to is a client-side concern
 * (device timezone), and the label itself is resolved at the call site so each
 * layout can spell out "today" / "yesterday" in the active language.
 */
private fun daySections(files: List<FileDto>): List<DaySection> =
    files.groupBy { formatDateTime(albumTime(it)).take(10) }
        .map { (day, fs) -> DaySection(day, fs) }

/**
 * Photo timeline: all images of the account, newest first, bucketed into
 * month sections (for example "September 2026" in the active language) in the
 * device timezone. The waterfall grid
 * keeps original aspect ratios; tapping opens the swipeable preview across
 * every loaded photo. Pages load on demand as the bottom becomes visible.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun AlbumScreen(
    repo: FilesRepository,
    thumbs: ThumbnailLoader,
    uploader: UploadManager,
    onBack: (() -> Unit)?,
    onPreview: (List<FileDto>, Int, Boolean) -> Unit,
    onOpenUploads: () -> Unit = {},
    /** Reports whether the screen is inside one collection (not the landing),
     *  so the shell can hand the bottom strip over to [AlbumActionBar]. */
    onCollectionModeChange: (Boolean) -> Unit = {},
    avatar: @Composable () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    // remembered, not bare: a fresh SnackbarHostState per recomposition means
    // the host renders a different instance than the one a launched coroutine
    // holds, so showSnackbar's message is never drawn and the call never
    // returns - it suspends waiting for a dismissal that cannot happen.
    val snackbar = remember { SnackbarHostState() }
    // Loaded pages of the timeline, newest first. Kept as one list rather than
    // derived on demand because the load-more footer keys its request on this
    // instance: a new page has to produce a new list, a recomposition must not.
    var loaded by remember { mutableStateOf<List<FileDto>>(emptyList()) }
    var cursor by remember { mutableStateOf<String?>(null) }
    var exhausted by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // Bumped whenever the page list is discarded (scope/category switch,
    // refresh): lets an in-flight page from the OLD scope be dropped instead of
    // leaking into the new one and leaving the fresh load swallowed by the
    // loading flag.
    var generation by remember { mutableStateOf(0) }
    // Bumped on a scope switch that lands on the SAME folder id, which the
    // key-based reload effect below would otherwise not notice.
    var reloadTick by remember { mutableStateOf(0) }
    // Batches waiting to be sent. A pick appends to this queue instead of
    // overwriting the list the upload effect is keyed on: overwriting restarted
    // that effect, which cancelled the upload running at that moment and lost
    // the rest of the first batch.
    val uploadBatches = remember {
        kotlinx.coroutines.channels.Channel<List<PickedFile>>(kotlinx.coroutines.channels.Channel.UNLIMITED)
    }
    // The batch being sent right now, kept for the progress dialog and the
    // speed sampler; the worker owns it while it runs.
    var activeUploads by remember { mutableStateOf<List<PickedFile>>(emptyList()) }
    var uploadJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    // The progress dialog is a shortcut view, not a gate: dismissing it must not
    // touch the upload, which is owned by the LaunchedEffect below and mirrored
    // into the transfer centre. A new batch re-opens it.
    var uploadDialogVisible by remember { mutableStateOf(true) }
    // Photos whose upload failed, kept so the dialog can offer a retry instead
    // of dropping them silently. [failedReason] is the first error message.
    var failedUploads by remember { mutableStateOf<List<PickedFile>>(emptyList()) }
    var failedReason by remember { mutableStateOf("") }
    // Progress of THIS screen's own batch. It used to read the manager's
    // single shared progress flow, which any other upload on the same manager
    // could overwrite; the manager now reports per call, so the dialog can
    // only ever show the photo the batch is actually on.
    var uploadProgress by remember { mutableStateOf<com.linan.barezen_drive.data.upload.UploadManager.Progress?>(null) }
    // This device's own album folder: uploads always target it. Kept apart
    // from albumFolderId (the currently *browsed* scope: a device folder, a
    // category, or the album root for "all devices"), so switching the
    // browsing scope can never redirect uploads into another device's folder.
    var deviceFolderId by remember { mutableStateOf<String?>(null) }
    var albumFolderId by remember { mutableStateOf<String?>(null) }
    // Album-folder resolution can fail while the server is unreachable.
    // Without a visible retry the screen just sits on "no photos" forever.
    var resolveFailed by remember { mutableStateOf(false) }
    var resolveTick by remember { mutableStateOf(0) }
    val device = remember { deviceName() }

    var scopeName by remember { mutableStateOf(device) }
    var deviceOptions by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var deviceMenuOpen by remember { mutableStateOf(false) }
    // Category tabs mirror the real subfolders of the selected device folder
    // (they exist only because an upload created them). Null = all media of
    // the whole device subtree; when browsing "all devices" there are no
    // categories, since scopes differ per device.
    var categories by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var activeCategory by remember { mutableStateOf<String?>(null) }
    // False = collections landing (rounded first-photo covers per phone album);
    // true = the photo grid of the whole device subtree or one category.
    var timelineMode by remember { mutableStateOf(false) }
    val prefs = com.linan.barezen_drive.data.local.AppPreferences.get()
    var viewMode by remember { mutableStateOf(prefs.albumViewMode) }
    // Favorites filter: when on, the timeline loads only starred photos (the
    // server narrows the same scoped query with favorite=true). Kept apart from
    // the browsing scope so switching device/category resets it back to "all".
    var favoriteOnly by remember { mutableStateOf(false) }
    // Pinch-to-zoom column count for the timeline grids (2-6, persisted). Both
    // the uniform grid and the waterfall read it, so the density carries over
    // when the view mode is switched.
    var columns by remember { mutableStateOf(prefs.albumColumns.coerceIn(2, 6)) }
    var zoomAccum by remember { mutableStateOf(1f) }
    // Grid scroll state for the uniform layout, so a drag-sweep can hit-test the
    // visible cells under the finger and paint them into the selection.
    val gridState = rememberLazyGridState()
    // Staggered-grid scroll state for the waterfall. It cannot host a sticky
    // header, so its day label is an overlay derived from the first visible item.
    val staggeredState = rememberLazyStaggeredGridState()
    // The dated layout had no state object, so its scroll position could not be
    // read or restored at all; the merge above needs both.
    val dateState = rememberLazyListState()
    fun setColumnCount(n: Int) {
        val c = n.coerceIn(2, 6)
        if (c != columns) {
            columns = c
            prefs.albumColumns = c
        }
    }
    // Accumulate the per-event distance ratio and snap to a column step once the
    // gesture has clearly opened (fewer, bigger) or closed (more, smaller).
    fun onPinch(scale: Float) {
        zoomAccum *= scale
        if (zoomAccum >= 1.3f) { setColumnCount(columns - 1); zoomAccum = 1f }
        else if (zoomAccum <= 0.77f) { setColumnCount(columns + 1); zoomAccum = 1f }
    }
    // Google-Photos selection: long-press a tile to enter, tap toggles, the
    // bottom bar carries the actions until the selection is cleared. The
    // explicit flag covers the "select" button on that bar: entering selection
    // with nothing picked yet must still show checkmarks on every tile.
    val selected = remember { mutableStateMapOf<String, FileDto>() }
    // Pending batch delete, waiting for the confirmation dialog.
    var confirmDelete by remember { mutableStateOf<List<FileDto>?>(null) }
    var selecting by remember { mutableStateOf(false) }
    val selectionMode = selecting || selected.isNotEmpty()
    fun clearSelection() {
        selected.clear()
        selecting = false
    }
    var collections by remember { mutableStateOf<List<CollectionTile>>(emptyList()) }
    var collectionsLoading by remember { mutableStateOf(false) }
    // The cover requests used to be getOrNull() - a failure and an empty folder
    // were the same thing, so offline the landing page showed a wall of plain
    // icons with no error and no way back. The timeline already had an error
    // branch; the landing page gets the same three states.
    var collectionsError by remember { mutableStateOf<String?>(null) }
    // Bumped when a file lands on the server: the landing page's covers are
    // "the newest photo of each folder" and go stale the moment anything is
    // uploaded, even when the folder list itself is unchanged.
    var collectionsTick by remember { mutableStateOf(0) }
    val allPhotosLabel = LocalStrings.current.allPhotos
    val allDevicesLabel = LocalStrings.current.allDevices
    // True while browsing the all-devices scope. Declared explicitly at the
    // scope-switch entry rather than derived from the localized scope name:
    // a user-named device could otherwise collide with the label and flip the
    // grid handover by accident.
    var allDevicesScope by remember { mutableStateOf(false) }
    // The photo grid is on screen when a collection is open - and also for the
    // all-devices scope, which has no collections landing and shows the grid
    // straight away. Keying the handover on this (not on timelineMode alone) is
    // what keeps the action bar present in that scope.
    val gridVisible = timelineMode || allDevicesScope
    // Reported to the shell: with the grid on screen the app tab bar steps
    // aside and this screen's own bar takes the bottom edge (the two never
    // stack).
    LaunchedEffect(gridVisible) { onCollectionModeChange(gridVisible) }
    /** Bottom room while the album bar owns the edge (64dp bar plus the
     *  navigation inset) instead of the taller floating tab bar. */
    val barClearance = if (gridVisible) albumBarClearance() else bottomBarClearance()
    /** Lead rows the waterfall draws before its first day section. The
     *  all-devices scope has no collections landing, so it gets none. */
    val waterfallLeadRows = if (timelineMode) 1 else 0

    LaunchedEffect(resolveTick) {
        val id = AlbumFolder.resolve(repo, device, legacyDeviceName())
        resolveFailed = id == null
        deviceFolderId = id
        // First success (or success after a failed start) also opens the
        // default browsing scope; later retries must not yank the user out
        // of a scope they had switched to.
        if (id != null && albumFolderId == null) albumFolderId = id
        deviceOptions = AlbumFolder.listDevices(repo)
        id?.let { categories = repo.contents(it).getOrNull()?.folders?.map { f -> f.name to f.id } ?: emptyList() }
    }

    // Covers for the collections landing: the newest photo of each folder.
    LaunchedEffect(albumFolderId, categories, collectionsTick) {
        val scope = albumFolderId ?: return@LaunchedEffect
        if (timelineMode || allDevicesScope) return@LaunchedEffect
        collectionsLoading = true
        collectionsError = null
        // Records the first failure instead of aborting: one unreachable
        // category must not cost the covers of all the others. A null cover
        // still renders (icon tile), the error row above the grid explains why
        // and offers the retry.
        suspend fun coverOf(folderId: String?): FileDto? {
            val r = repo.album(1, null, folderId)
            val e = r.exceptionOrNull()
            if (e != null && collectionsError == null) {
                collectionsError = e.userMessage(I18n.strings.loadFailed)
            }
            return r.getOrNull()?.files?.firstOrNull()
        }
        // One request per collection, capped at four in flight. Sequentially
        // this was 1 + N round trips before the landing page could draw, and
        // a device with twenty phone albums waited on all of them.
        val requests = buildList {
            add(allPhotosLabel to scope)
            categories.forEach { (name, id) -> add(name to id) }
        }
        val permits = Semaphore(4)
        val tiles = coroutineScope {
            requests.map { (name, id) ->
                async {
                    permits.withPermit { CollectionTile(name, id, coverOf(id)) }
                }
            }.awaitAll()
        }
        collections = tiles
        collectionsLoading = false
    }

    fun switchScope(id: String?, name: String, isAllDevices: Boolean = false) {
        generation++
        loading = false
        loaded = emptyList(); cursor = null; exhausted = false; error = null
        activeCategory = null
        favoriteOnly = false
        timelineMode = false
        scopeName = name
        allDevicesScope = isAllDevices
        categories = emptyList()
        scope.launch {
            categories = id?.let { cid ->
                if (isAllDevices) emptyList()
                else repo.contents(cid).getOrNull()?.folders?.map { f -> f.name to f.id } ?: emptyList()
            } ?: emptyList()
        }
        // The reload effect picks this up (tick makes same-scope reselects reload too).
        albumFolderId = id
        reloadTick++
    }
    // System back with the grid open. The tab bar is off screen while the grid
    // owns the bottom edge, so this is the way out: drop the selection first,
    // then leave the collection - and the all-devices view, which has no
    // collections landing to fall back to, returns to this device's album.
    BackHandler(enabled = gridVisible && onBack == null) {
        when {
            selectionMode -> clearSelection()
            timelineMode -> timelineMode = false
            else -> switchScope(deviceFolderId, device)
        }
    }

    // Upload speed: derived from consecutive progress callbacks, sampled at
    // most once per 500 ms.
    var speedText by remember { mutableStateOf("…") }
    // Same clock as the dialog: the batch's own onProgress feed, not a global
    // flow that another upload could move under our feet.
    LaunchedEffect(activeUploads) {
        if (activeUploads.isEmpty()) return@LaunchedEffect
        var lastAt = monotonicNowMs()
        var lastBytes = 0L
        snapshotFlow { uploadProgress?.bytesDone }.collect { bytesDone ->
            val now = monotonicNowMs()
            val dt = now - lastAt
            if (bytesDone != null && dt >= 500) {
                val rate = ((bytesDone - lastBytes).coerceAtLeast(0) / (dt / 1000.0)).toLong()
                speedText = if (rate >= 0) com.linan.barezen_drive.ui.screens.files.formatFileSize(rate) + "/s" else "…"
                lastAt = now
                lastBytes = bytesDone
            }
        }
    }

    val imagePicker = rememberImagePicker { picks ->
        if (picks.isNotEmpty()) uploadBatches.trySend(picks)
    }

    /** Starts the next page read; the returned job finishes when the page
     *  settles, so callers that show a spinner can join it. */
    fun loadMore(): Job {
        if (loading || exhausted) return scope.launch { }
        val myGen = generation
        return scope.launch {
            loading = true
            repo.album(PAGE_SIZE, cursor, activeCategory ?: albumFolderId, favorite = favoriteOnly).fold(
                onSuccess = { page ->
                    // Page answering a discarded request (the user switched
                    // device/category in the meantime): drop it, do not touch
                    // the fresh scope's flags or append into its list.
                    if (myGen == generation) {
                        loading = false
                        loaded = loaded + page.files
                        cursor = page.nextCursor
                        if (page.nextCursor == null) exhausted = true
                        error = null
                    }
                },
                onFailure = {
                    if (myGen == generation) {
                        loading = false
                        error = it.userMessage(I18n.strings.loadFailed)
                    }
                },
            )
        }
    }

    LaunchedEffect(albumFolderId, reloadTick) { if (albumFolderId != null) loadMore() }

    // A file landing on the server - this device's upload, a background album
    // backup, another client - has to appear without the user leaving the tab.
    // loadMore() appends to whatever is already loaded, so this drops the pages
    // first and re-reads page one; the plain reload effect above is keyed on the
    // scope, not on this, precisely because re-running it with a live cursor
    // would append a duplicate page.
    //
    // The delay is the debounce: a backup bumps this once per photo and every
    // bump restarts the effect, cancelling the wait, so a 200-photo backup
    // collapses into one re-read instead of 200.
    val revision by LibraryRevision.value.collectAsState()
    LaunchedEffect(revision) {
        val scopeId = albumFolderId ?: return@LaunchedEffect
        if (revision == 0L) return@LaunchedEffect
        delay(400.milliseconds)
        // The category folders are stale too: a backup creates the folder for a
        // phone album this device has never uploaded from, and it has to show up
        // in the filter list. getOrNull() keeps a failed request from wiping the
        // list already on screen, and the all-devices scope has no categories by
        // design (see switchScope).
        if (!allDevicesScope) {
            repo.contents(scopeId).getOrNull()?.let { contents ->
                categories = contents.folders.map { f -> f.name to f.id }
            }
        }
        // Covers ("newest photo of each folder") moved with the upload even when
        // the folder list did not, so the landing has to be rebuilt either way.
        collectionsTick++

        // Anchor the photo that is currently under the user's eyes, so the
        // merge below can put it back where it was.
        val anchorId: String?
        val anchorOffset: Int
        val anchorIndex: Int
        when {
            viewMode == 1 -> {
                val first = gridState.layoutInfo.visibleItemsInfo.firstOrNull()
                anchorId = first?.key as? String
                anchorOffset = gridState.firstVisibleItemScrollOffset
                anchorIndex = gridState.firstVisibleItemIndex
            }
            viewMode == 2 -> {
                // The dated layout keys its rows by position, not by file, so the
                // anchor is the index itself: prepended photos push everything
                // down by their own count.
                anchorId = null
                anchorOffset = dateState.firstVisibleItemScrollOffset
                anchorIndex = dateState.firstVisibleItemIndex
            }
            else -> {
                val first = staggeredState.layoutInfo.visibleItemsInfo.firstOrNull()
                anchorId = first?.key as? String
                anchorOffset = staggeredState.firstVisibleItemScrollOffset
                anchorIndex = staggeredState.firstVisibleItemIndex
            }
        }

        // Refresh the head of the list and MERGE, instead of clearing and
        // re-reading page one. A backup bumps the revision once per photo, so
        // the old code blanked the grid every 400ms and dropped the user back at
        // the newest photo while they were looking at something else. The album
        // is ordered newest-first, so the arrivals are exactly the rows in front
        // of everything already loaded.
        val myGen = generation
        scope.launch {
            loading = true
            repo.album(PAGE_SIZE, null, activeCategory ?: albumFolderId, favorite = favoriteOnly).fold(
                onSuccess = { page ->
                    if (myGen != generation) return@fold
                    val known = loaded.mapTo(HashSet()) { it.id }
                    val arrived = page.files.filter { known.add(it.id) }
                    loaded = arrived + loaded
                    // cursor/exhausted deliberately survive: the cursor is
                    // "older than <timestamp>", which still means the same thing
                    // after new photos landed, and keeping it avoids re-reading
                    // pages the user has already seen.
                    loading = false
                    error = null
                    // Put the anchor back under the user's eyes.
                    if (arrived.isNotEmpty()) {
                        if (anchorId != null) {
                            val idx = loaded.indexOfFirst { it.id == anchorId }
                            if (idx >= 0) {
                                if (viewMode == 1) gridState.scrollToItem(idx, anchorOffset)
                                else staggeredState.scrollToItem(idx, anchorOffset)
                            }
                        } else if (viewMode == 2) {
                            dateState.scrollToItem(anchorIndex + arrived.size, anchorOffset)
                        }
                    }
                },
                onFailure = {
                    // Keep what is on screen: a failed refresh is not a reason to
                    // empty the album.
                    if (myGen == generation) loading = false
                },
            )
        }
    }

    // Sends one batch sequentially into THIS DEVICE's album folder; cancelling
    // the current photo aborts its session and moves to the next.
    suspend fun sendBatch(worker: kotlinx.coroutines.CoroutineScope, picks: List<PickedFile>) {
        val target = deviceFolderId
            ?: AlbumFolder.resolve(repo, device, legacyDeviceName()).also { deviceFolderId = it }
        if (target == null) {
            // Offline album resolution must not silently drop photos into the
            // general file tree (folderId null): fail the batch visibly.
            activeUploads = emptyList()
            snackbar.showSnackbar(I18n.strings.uploadFailedRetry)
            return
        }
        uploadDialogVisible = true
        failedUploads = emptyList()
        // Failures are collected instead of dropped: `upload` returns a Result
        // that used to be discarded, so a photo that failed to upload left no
        // trace at all - the dialog vanished with the batch and the grid simply
        // did not show the photo, which reads as "the app lost it".
        val failures = mutableListOf<Pair<PickedFile, String>>()
        picks.forEach { picked ->
            // Photos carry their phone-album name; the matching category
            // folder is created on first upload (null = straight into the
            // device folder, e.g. web/desktop uploads).
            val perFile = picked.originAlbum?.takeIf { it.isNotBlank() }
                ?.let { cat -> AlbumFolder.resolveCategory(repo, target, cat) }
                ?: target
            // Album-initiated uploads list on the album transfer page, not
            // the file one: the lane split is by where the work belongs.
            // launch + join (not a direct call) so the dialog's cancel button
            // can still abort the file in flight; the Result is captured from
            // inside the child so a failure is not thrown away.
            var outcome: Result<com.linan.barezen_drive.core.dto.FileDto>? = null
            uploadJob = worker.launch {
                outcome = uploader.upload(
                    picked,
                    perFile,
                    lane = com.linan.barezen_drive.data.transfer.TransferLane.ALBUM,
                    // Per-call feed for the progress dialog: only this photo's
                    // phases, even if something else uploads through the same
                    // manager at the same time.
                    onProgress = { uploadProgress = it },
                )
            }
            uploadJob?.join()
            uploadJob = null
            // A cancelled file stays out of the list: the user asked it to stop.
            outcome?.exceptionOrNull()?.let {
                failures += picked to it.userMessage(I18n.strings.uploadFailedRetry)
            }
        }
        uploadJob = null
        activeUploads = emptyList()
        // Refresh the grid so new photos appear immediately.
        generation++
        loading = false
        loaded = emptyList()
        cursor = null
        exhausted = false
        loadMore()
        if (failures.isNotEmpty()) {
            failedUploads = failures.map { it.first }
            failedReason = failures.first().second
            // The dialog stays open on the failed state instead of vanishing
            // with the batch; "retry" re-queues exactly those files.
            uploadDialogVisible = true
        } else {
            snackbar.showSnackbar(I18n.strings.uploadDoneCount(picks.size))
        }
    }

    // One worker for as long as the screen lives: it waits on the queue and
    // sends batches back to back. Keying the effect on the batch list instead
    // meant that picking a second set of photos restarted the effect and
    // cancelled the photo being sent, losing the tail of the first batch.
    LaunchedEffect(Unit) {
        for (picks in uploadBatches) {
            activeUploads = picks
            sendBatch(this, picks)
        }
    }


    val saver = rememberDownloadSaver(repo) {
        snackbar.showSnackbar(I18n.strings.downloadFailed)
    }
    var shareUrl by remember { mutableStateOf<String?>(null) }
    // Every photo currently loaded across pages; powers "select all" and the
    // drag-sweep hit-test.
    val loadedFiles = loaded
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = LocalPanelAlpha.current),
        // Lift the snackbar above the floating bottom bar: at scaffold
        // bottom it sits behind the translucent glass and reads as a
        // second, stacked navigation bar (seen on connection errors).
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = barClearance)) },
        bottomBar = {
            if (gridVisible) {
                // The album bar owns the bottom edge while a collection is open
                // (the shell hides the tab bar for exactly this case). Flat and
                // docked on purpose: no elevation, no shadow, no floating pill -
                // a lifted rounded card over photos read as a foreign element.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = LocalPanelAlpha.current))
                        // Horizontal + bottom only: safeDrawing also carries the
                        // status-bar top inset, and a bottom-docked bar can never
                        // be occluded from above. Asking for it painted a panel
                        // coloured strip above the divider.
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                            ),
                        ),
                ) {
                    HorizontalDivider()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                    if (!selectionMode) {
                        // Browse actions: the collection's own controls, moved
                        // off the top bar so the picture is not framed by two
                        // rows of chrome.
                        BarAction(
                            if (favoriteOnly) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            if (favoriteOnly) LocalStrings.current.actionUnfavorite else LocalStrings.current.actionFavorite,
                            tint = if (favoriteOnly) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        ) {
                            favoriteOnly = !favoriteOnly
                            generation++
                            loading = false
                            loaded = emptyList(); cursor = null; exhausted = false; error = null
                            loadMore()
                        }
                        // Cycle waterfall -> uniform -> by date; persisted.
                        BarAction(
                            when (viewMode) {
                                1 -> Icons.Default.GridOn
                                2 -> Icons.Default.CalendarViewDay
                                else -> Icons.Default.ViewAgenda
                            },
                            when (viewMode) {
                                1 -> LocalStrings.current.viewUniform
                                2 -> LocalStrings.current.viewDated
                                else -> LocalStrings.current.viewWaterfall
                            },
                        ) {
                            viewMode = (viewMode + 1) % 3
                            prefs.albumViewMode = viewMode
                        }
                        BarAction(Icons.Default.SelectAll, LocalStrings.current.actionSelect) {
                            selecting = true
                        }
                    } else {
                        BarAction(Icons.Default.FavoriteBorder, LocalStrings.current.actionFavorite) {
                            scope.launch {
                                // Favoriting keeps every file visible where it is, so
                                // no reload: only the favorites filter needs a refresh
                                // next time it is opened.
                                val failed = selected.values.count { repo.setFavorite(it.id, true).isFailure }
                                clearSelection()
                                snackbar.showSnackbar(
                                    if (failed > 0) I18n.strings.operationFailed
                                    else I18n.strings.favorited,
                                )
                            }
                        }
                        BarAction(Icons.Default.Archive, LocalStrings.current.actionArchive) {
                            scope.launch {
                                val failed = selected.values.count { repo.setArchived(it.id, true).isFailure }
                                val hadSelection = selected.isNotEmpty()
                                clearSelection()
                                // Archiving removes the rows from the timeline, so the
                                // grid must reload to drop them.
                                if (hadSelection) {
                                    generation++
                                    loading = false
                                    loaded = emptyList(); cursor = null; exhausted = false; error = null
                                    loadMore()
                                }
                                snackbar.showSnackbar(
                                    if (failed > 0) I18n.strings.operationFailed
                                    else I18n.strings.archived,
                                )
                            }
                        }
                        // Sharing creates one link per photo server-side, so this
                        // action only applies to a single selection; disabled
                        // (not hidden) on multi-select keeps the bar layout stable.
                        BarAction(Icons.Default.Share, LocalStrings.current.actionShare,
                            enabled = selected.size == 1) {
                            scope.launch {
                                selected.values.firstOrNull()?.let { first ->
                                    repo.createShare(fileId = first.id).fold(
                                        onSuccess = { shareUrl = it.url },
                                        onFailure = { snackbar.showSnackbar(I18n.strings.operationFailed) },
                                    )
                                }
                            }
                        }
                        BarAction(Icons.Default.Download, LocalStrings.current.actionDownload) {
                            selected.values.forEach(saver)
                            clearSelection()
                        }
                        // Confirm before deleting: a sweep across the grid puts
                        // dozens of photos into the selection, and one stray tap
                        // used to remove all of them with no confirmation - the
                        // only destructive action in the app that had none. The
                        // wording says "to the trash" because the delete is soft
                        // and the photos stay recoverable for 30 days.
                        BarAction(Icons.Default.Delete, LocalStrings.current.actionDelete, tint = MaterialTheme.colorScheme.error) {
                            confirmDelete = selected.values.toList()
                        }
                    }
                    }
                }
            }
        },
        topBar = {
            AppTopBar(
                // Transparent like the home tab: the default opaque bar is a
                // white strip over the wallpaper.
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    if (selectionMode) {
                        Text(
                            LocalStrings.current.selectedCount(selected.size),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        return@AppTopBar
                    }
                    // Device switcher: defaults to this device; lists every
                    // device that has actually uploaded, plus an all-devices
                    // view over the whole album tree.
                    Box {
                        TextButton(onClick = { deviceMenuOpen = true }) {
                            Text(scopeName, style = MaterialTheme.typography.titleMedium)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = deviceMenuOpen,
                            onDismissRequest = { deviceMenuOpen = false },
                        ) {
                            deviceOptions.forEach { (name, id) ->
                                DropdownMenuItem(
                                    text = { Text(name) },
                                    onClick = {
                                        deviceMenuOpen = false
                                        scope.launch { switchScope(id, name) }
                                    },
                                )
                            }
                            // "All devices": the whole album subtree, with no
                            // collections landing (categories differ per device).
                            DropdownMenuItem(
                                text = { Text(allDevicesLabel) },
                                onClick = {
                                    deviceMenuOpen = false
                                    scope.launch {
                                        val root = AlbumFolder.rootId(repo)
                                        if (root != null) switchScope(root, allDevicesLabel)
                                        else snackbar.showSnackbar(I18n.strings.loadFailed)
                                    }
                                },
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (selectionMode) {
                        IconButton(onClick = { clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = LocalStrings.current.actionCancel)
                        }
                    } else if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = LocalStrings.current.actionBack)
                        }
                    }
                },
                actions = {
                    if (selectionMode) {
                        // Google-Photos "select all": grab every loaded photo;
                        // tapping again clears the whole selection.
                        IconButton(onClick = {
                            if (selected.size >= loadedFiles.size) clearSelection()
                            else loadedFiles.forEach { selected[it.id] = it }
                        }) {
                            Icon(
                                Icons.Default.SelectAll,
                                contentDescription = LocalStrings.current.selectAll,
                            )
                        }
                    }
                    IconButton(onClick = { imagePicker() }) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = LocalStrings.current.pickFromGallery)
                    }
                    // Album transfer entry: sync batches and album picks,
                    // kept apart from the file transfer page.
                    AlbumTransferEntryIcon(onClick = onOpenUploads)
                    avatar()
                },
            )
        },
    ) { pad ->
        val flat = loaded
        // Day sections drive both timeline layouts, and the label resolver turns
        // a section key into "today" / "yesterday" or the bare date.
        val sections = remember(flat) { daySections(flat) }
        val strings = LocalStrings.current
        val todayStr = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
        val yesterdayStr = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
            .date.minus(1, DateTimeUnit.DAY).toString()
        fun dayLabel(day: String): String = when (day) {
            todayStr -> strings.today
            yesterdayStr -> strings.yesterday
            else -> day
        }
        // Pull-to-refresh around every album layout: the pages only reload on
        // scope change or a LibraryRevision bump, so photos added on another
        // client never reached an open album without one. Resetting the cursor
        // and re-reading page one mirrors the revision handler above.
        var albumRefreshing by remember { mutableStateOf(false) }
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = albumRefreshing,
            onRefresh = {
                val scopeId = albumFolderId
                if (scopeId != null && !albumRefreshing) {
                    albumRefreshing = true
                    scope.launch {
                        if (!allDevicesScope) {
                            repo.contents(scopeId).getOrNull()?.let { contents ->
                                categories = contents.folders.map { f -> f.name to f.id }
                            }
                        }
                        collectionsTick++
                        generation++
                        loading = false
                        loaded = emptyList()
                        cursor = null
                        exhausted = false
                        // loadMore launches its own coroutine; joining it keeps
                        // the pull-to-refresh spinner up until the re-read
                        // actually finishes instead of vanishing instantly.
                        loadMore().join()
                        albumRefreshing = false
                    }
                }
            },
            // Full-bleed: content scrolls behind the transparent top bar
            // (Google Photos style). The bar's height rides in each layout's
            // contentPadding instead of a blanket padding, which used to
            // strand a dead empty strip under the bar.
            modifier = Modifier.fillMaxSize(),
        ) {
        when {
            // Album folder unreachable: offer a retry instead of a permanent
            // empty screen.
            resolveFailed -> Centered {
                Text(LocalStrings.current.loadFailed, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { resolveTick++ }) { Text(LocalStrings.current.actionRetry) }
            }
            // Collections landing: one rounded cover per phone album (the
            // first photo), plus an all-photos tile - Google Photos style.
            !timelineMode && !allDevicesScope -> Centered {
                if (collectionsLoading) {
                    CircularProgressIndicator()
                } else {
                    // Column count from the available width, with the whole grid
                    // capped and centred: a single 2-column grid made each tile
                    // 658px on a 1440px window - half the screen for one album,
                    // and a wall of grey next to it. Phones keep 2, tablets 3,
                    // desktop 4 with the row never wider than ~1040dp so tiles
                    // stay near the 240dp target instead of stretching.
                    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    val columns = when {
                        maxWidth < 600.dp -> 2
                        maxWidth < 1000.dp -> 3
                        else -> 4
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 1040.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        // Top rides under the transparent bar on first show,
                        // then scrolls behind it; bottom clears the floating
                        // glass bar, like files/home.
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = pad.calculateTopPadding() + 16.dp,
                            end = 16.dp,
                            bottom = bottomBarClearance(),
                        ),
                    ) {
                        // A failed cover request is its own state, above the
                        // tiles: the grid still renders (icon covers), so the
                        // error cannot be mistaken for "these albums are empty".
                        val coverError = collectionsError
                        if (coverError != null) {
                            item(key = "collections_error") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        coverError,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { collectionsTick++ }) {
                                        Text(LocalStrings.current.actionRetry)
                                    }
                                }
                            }
                        }
                        items(collections.size, key = { collections[it].folderId }) { i ->
                            val tile = collections[i]
                            CollectionCoverTile(tile = tile, thumbs = thumbs, onClick = {
                                timelineMode = true
                                // The "all photos" tile keeps activeCategory
                                // null; a category tile scopes the load. Always
                                // reset the page list, otherwise a previous
                                // category's photos leak into this view.
                                activeCategory = if (tile.folderId != albumFolderId) tile.folderId else null
                                generation++
                                loading = false
                                loaded = emptyList(); cursor = null; exhausted = false; error = null
                                loadMore()
                            })
                        }
                    }
                    }
                }
            }
            // Initial load failed (pages already on screen report through the
            // grid footer instead).
            error != null && loaded.isEmpty() -> Centered {
                Text(error ?: LocalStrings.current.loadFailed, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { error = null; loadMore() }) { Text(LocalStrings.current.actionRetry) }
            }
            // The photo grid used to show a bare centred spinner, then swapped to
            // a photo grid: on a slow connection the page reads as empty rather
            // than as loading. Skeleton tiles keep the grid's shape.
            loaded.isEmpty() && loading -> SkeletonGrid()
            loaded.isEmpty() -> EmptyState(
                icon = Icons.Default.PhotoLibrary,
                title = LocalStrings.current.noPhotos,
                subtitle = if (timelineMode) LocalStrings.current.noPhotosHint else null,
                modifier = Modifier.fillMaxSize(),
                // The useful action on an empty timeline is adding photos, not
                // going back - the back affordance is already in the top bar and
                // on the system back gesture.
                actionLabel = LocalStrings.current.actionAddPhotos,
                onAction = { imagePicker() },
            )
            // Dated layout: day sections of uniform squares.
            gridVisible && viewMode == 2 -> LazyColumn(
                state = dateState,
                modifier = Modifier
                    .fillMaxSize()
                    .pinchToColumnCount(
                        onPinchStart = { zoomAccum = 1f },
                        onScale = { onPinch(it) },
                    ),
                contentPadding = PaddingValues(
                    top = pad.calculateTopPadding(),
                    bottom = barClearance,
                ),
            ) {
                if (timelineMode) {
                    item(key = "back") { BackToCollectionsChip { timelineMode = false } }
                }
                sections.forEach { section ->
                    // A light in-flow date label, like the system gallery: the
                    // label scrolls with the photos instead of snapping into
                    // an opaque banded strip under the bar.
                    item(key = "d_${section.day}") {
                        Text(
                            dayLabel(section.day),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                    // One chunking per section: counting and indexing the
                    // same chunked list twice recomputed it for every cell.
                    val rows = section.files.chunked(columns)
                    items(rows.size) { row ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                            val rowFiles = rows[row]
                            rowFiles.forEach { file ->
                                Box(Modifier.weight(1f).padding(2.dp)) {
                                    AlbumTile(
                                        file = file,
                                        thumbs = thumbs,
                                        square = true,
                                        inSelection = selectionMode,
                                        isSelected = file.id in selected,
                                        onClick = {
                                            if (selectionMode) {
                                                if (file.id in selected) selected.remove(file.id) else selected[file.id] = file
                                            } else {
                                                val index = flat.indexOfFirst { it.id == file.id }.coerceAtLeast(0)
                                                onPreview(flat, index, true)
                                            }
                                        },
                                        onLongClick = {
                                            selected[file.id] = file
                                        },
                                    )
                                }
                            }
                            repeat(columns - rowFiles.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                // The date layout rendered this footer unconditionally, so after
                // the last page it kept a spinner under the final photo and read
                // as "still loading" forever. All three layouts now render the
                // footer and let it switch to an end-of-list marker instead of
                // an indicator that never stops.
                item(key = "loading") {
                    AlbumLoadMoreFooter(
                        pageToken = loaded,
                        error = error,
                        loading = loading,
                        exhausted = exhausted && loaded.isNotEmpty(),
                        onRequest = { loadMore() },
                        onRetry = { error = null; loadMore() },
                    )
                }
            }
            // Uniform grid: fixed square cells.
            gridVisible && viewMode == 1 -> Column(Modifier.fillMaxSize()) {
                // Fixed lead row sits below the transparent bar; the grid
                // beneath scrolls its own padding.
                Column(Modifier.padding(top = pad.calculateTopPadding())) {
                    if (timelineMode) BackToCollectionsChip { timelineMode = false }
                    if (loading) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier
                        .fillMaxSize()
                        .dragSweepSelect(active = selectionMode) { pos ->
                            val index = gridState.itemIndexAt(pos) ?: return@dragSweepSelect
                            loadedFiles.getOrNull(index)?.let { if (it.id !in selected) selected[it.id] = it }
                        }
                        .pinchToColumnCount(
                            onPinchStart = { zoomAccum = 1f },
                            onScale = { onPinch(it) },
                        ),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    contentPadding = PaddingValues(bottom = barClearance),
                ) {
                    items(flat.size, key = { flat[it].id }) { i ->
                        AlbumTile(
                            file = flat[i],
                            thumbs = thumbs,
                            square = true,
                            inSelection = selectionMode,
                            isSelected = flat[i].id in selected,
                            onClick = {
                                if (selectionMode) {
                                    if (flat[i].id in selected) selected.remove(flat[i].id) else selected[flat[i].id] = flat[i]
                                } else {
                                    onPreview(flat, i, true)
                                }
                            },
                            onLongClick = { selected[flat[i].id] = flat[i] },
                        )
                    }
                    item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
                        AlbumLoadMoreFooter(
                            pageToken = loaded,
                            error = error,
                            loading = loading,
                            exhausted = exhausted && loaded.isNotEmpty(),
                            onRequest = { loadMore() },
                            onRetry = { error = null; loadMore() },
                        )
                    }
                }
            }
            // Waterfall: intrinsic tile shapes, day sections, and - because a
            // staggered grid cannot host a sticky header - the day label is drawn
            // as an overlay that follows the first visible item.
            else -> Box(Modifier.fillMaxSize()) {
                LazyVerticalStaggeredGrid(
                    state = staggeredState,
                    columns = StaggeredGridCells.Fixed(columns),
                    modifier = Modifier
                        .fillMaxSize()
                        .pinchToColumnCount(
                            onPinchStart = { zoomAccum = 1f },
                            onScale = { onPinch(it) },
                        ),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalItemSpacing = 4.dp,
                    contentPadding = PaddingValues(
                        top = pad.calculateTopPadding(),
                        bottom = barClearance,
                    ),
                ) {
                    // Way back to the collections landing. The other two layouts
                    // carry it too, and while a collection is open the tab bar
                    // is off screen - without this row the only exit is system
                    // back. Counted as waterfallLeadRows in the label mapping.
                    if (timelineMode) {
                        item(key = "back", span = StaggeredGridItemSpan.FullLine) {
                            BackToCollectionsChip { timelineMode = false }
                        }
                    }
                    sections.forEach { section ->
                        // Light date caption, not a full-width banded row: the
                        // divider and heavy strip read as the photos being cut
                        // into blocks; the system gallery just captions them.
                        item(key = "h_${section.day}", span = StaggeredGridItemSpan.FullLine) {
                            Text(
                                "${dayLabel(section.day)} · ${section.files.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
                        items(section.files, key = { it.id }) { file ->
                            AlbumTile(
                                file = file,
                                thumbs = thumbs,
                                inSelection = selectionMode,
                                isSelected = file.id in selected,
                                onClick = {
                                    if (selectionMode) {
                                        if (file.id in selected) selected.remove(file.id) else selected[file.id] = file
                                    } else {
                                        val index = flat.indexOfFirst { it.id == file.id }.coerceAtLeast(0)
                                        onPreview(flat, index, true)
                                    }
                                },
                                onLongClick = { selected[file.id] = file },
                            )
                        }
                    }
                    item(key = "loading", span = StaggeredGridItemSpan.FullLine) {
                        AlbumLoadMoreFooter(
                            pageToken = loaded,
                            error = error,
                            loading = loading,
                            exhausted = exhausted && loaded.isNotEmpty(),
                            onRequest = { loadMore() },
                            onRetry = { error = null; loadMore() },
                        )
                    }
                }
                // The overlay is suppressed while the section's own in-flow header
                // is still the first thing on screen, otherwise the label prints
                // twice; anywhere further down, the overlay is what keeps the day
                // visible. Each section occupies one full-line header followed by
                // its tiles, which is what these two index tables describe.
                val sectionOfItem = remember(sections, waterfallLeadRows) {
                    buildList {
                        // -1: the lead rows belong to no day section.
                        repeat(waterfallLeadRows) { add(-1) }
                        sections.forEachIndexed { si, s -> repeat(s.files.size + 1) { add(si) } }
                    }
                }
                val headerItemOfSection = remember(sections, waterfallLeadRows) {
                    var i = waterfallLeadRows
                    sections.map { s -> i.also { i += s.files.size + 1 } }
                }
                // Which section's label floats over the grid right now, or -1 when
                // the section's own in-flow header is the first thing on screen.
                //
                // Derived rather than read here: a plain `firstVisibleItemIndex`
                // subscribes this whole composition scope to the scroll snapshot, so
                // every cell crossed while scrolling recomposed the overlay and
                // re-entered the grid call above it on top of the per-frame scroll
                // work. Going through derivedStateOf narrows the invalidation to the
                // label that actually changes.
                val overlaySection by remember(sectionOfItem, headerItemOfSection) {
                    derivedStateOf {
                        val firstItem = staggeredState.firstVisibleItemIndex
                        val section = sectionOfItem.getOrNull(firstItem) ?: -1
                        when {
                            section < 0 -> -1
                            headerItemOfSection[section] == firstItem -> -1
                            else -> section
                        }
                    }
                }
                if (overlaySection >= 0) {
                    val edgeColor = hairlineColor()
                    Text(
                        dayLabel(sections[overlaySection].day),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            // Track the panel alpha, or the floating day label
                            // is a white bar over the wallpaper.
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = LocalPanelAlpha.current))
                            // The bar floats over scrolling photos, so it needs an
                            // edge: without one the top row of tiles reads as still
                            // being under the label.
                            .drawBehind {
                                val y = size.height - HairlineWidth.toPx() / 2f
                                drawLine(edgeColor, Offset(0f, y), Offset(size.width, y), HairlineWidth.toPx())
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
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
                text = { Text(LocalStrings.current.confirmMoveToTrashCount(list.size)) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = null
                        scope.launch {
                            val failed = list.count { repo.deleteFile(it.id).isFailure }
                            clearSelection()
                            generation++
                            loading = false
                            loaded = emptyList(); cursor = null; exhausted = false; error = null
                            loadMore()
                            snackbar.showSnackbar(
                                if (failed > 0) I18n.strings.deleteFailed
                                else I18n.strings.movedToTrash,
                            )
                        }
                    }) { Text(LocalStrings.current.actionDelete, color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = null }) { Text(LocalStrings.current.actionCancel) }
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
                    TextButton(onClick = {
                        scope.launch {
                            copyToClipboard(url)
                            shareUrl = null
                        }
                    }) { Text(LocalStrings.current.copied) }
                },
                dismissButton = {
                    TextButton(onClick = { shareUrl = null }) { Text(LocalStrings.current.actionCancel) }
                },
            )
        }

        // Upload progress dialog: progress, speed and cancel. Dismissing only
        // hides the shortcut - the transfer centre keeps the row and its stop
        // button, so the batch is never trapped behind a dialog the user cannot
        // close.
        // Failed state first: the batch is over, so there is no progress left to
        // report - the only useful thing this dialog can say is what went wrong
        // and how to try again.
        if (failedUploads.isNotEmpty() && uploadDialogVisible) {
            AlertDialog(
                containerColor = MaterialTheme.colorScheme.surface,
                onDismissRequest = { uploadDialogVisible = false },
                title = { Text(LocalStrings.current.uploadFailedTitle) },
                text = {
                    Column {
                        Text(
                            LocalStrings.current.uploadFailedCount(failedUploads.size),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (failedReason.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                failedReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        // Re-queue exactly the failed photos; the LaunchedEffect
                        // on the queue picks them up again.
                        val retry = failedUploads
                        failedUploads = emptyList()
                        uploadDialogVisible = false
                        uploadBatches.trySend(retry)
                    }) { Text(LocalStrings.current.actionRetry) }
                },
                dismissButton = {
                    TextButton(onClick = { uploadDialogVisible = false }) {
                        Text(LocalStrings.current.actionClose)
                    }
                },
            )
        } else if (activeUploads.isNotEmpty() && uploadDialogVisible) {
            val p = uploadProgress
            AlertDialog(
                containerColor = MaterialTheme.colorScheme.surface,
                onDismissRequest = { uploadDialogVisible = false },
                title = { Text(LocalStrings.current.uploadingGeneric) },
                text = {
                    Column {
                        if (p == null) {
                            // Between "batch started" and the first chunk: no
                            // file has reported in yet.
                            Text(
                                LocalStrings.current.measuring,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else {
                            Text(
                                p.fileName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(10.dp))
                            if (p.phase == com.linan.barezen_drive.data.upload.UploadManager.Phase.FAILED) {
                                // A failure can also land while the batch continues
                                // with the next photo: show it instead of a bar that
                                // will never advance.
                                Text(
                                    p.error?.userMessage(LocalStrings.current.uploadFailedRetry) ?: LocalStrings.current.uploadFailedRetry,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            } else {
                                LinearProgressIndicator(
                                    progress = { p.fraction.toFloat() },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "${(p.fraction * 100).toInt()}% · $speedText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { uploadDialogVisible = false }) {
                        Text(LocalStrings.current.uploadRunInBackground)
                    }
                },
                confirmButton = {
                    // Cancels the file in flight; the batch then moves on to the
                    // next pick (see the LaunchedEffect above).
                    TextButton(onClick = { uploadJob?.cancel() }) { Text(LocalStrings.current.actionCancel) }
                },
            )
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    // No scaffold padding here: the pull-to-refresh container above already
    // consumes it, and stacking both pushed every centered state down.
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}

/**
 * Timeline footer shared by the three grid modes: fetches the next page
 * whenever it becomes visible (keyed on the page list identity), and swaps
 * the spinner for an inline retry when the last page failed.
 */
@Composable
private fun AlbumLoadMoreFooter(
    pageToken: Any,
    error: String?,
    loading: Boolean,
    exhausted: Boolean = false,
    onRequest: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The last page must not keep asking for another one.
        LaunchedEffect(pageToken, exhausted) { if (!exhausted) onRequest() }
        error?.let { err ->
            Text(err, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onRetry) { Text(LocalStrings.current.actionRetry) }
        } ?: run {
            if (exhausted) {
                Text(
                    LocalStrings.current.albumAllLoaded,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                CircularProgressIndicator(Modifier.size(28.dp))
            }
        }
    }
}

/** Waterfall tile: loads the cover, then occupies its intrinsic aspect ratio. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumTile(
    file: FileDto,
    thumbs: ThumbnailLoader,
    onClick: () -> Unit,
    square: Boolean = false,
    inSelection: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    var bitmap by remember(file.id) { mutableStateOf<ImageBitmap?>(null) }
    // Decoupled from bitmap: load() returning null means "no cover" (not still
    // loading), so the tile settles on the type-icon placeholder instead of
    // spinning forever like it used to.
    var coverLoaded by remember(file.id) { mutableStateOf(false) }
    LaunchedEffect(file.id) {
        bitmap = thumbs.load(file.id)
        coverLoaded = true
    }
    Box(
        Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        val bmp = bitmap
        when {
            bmp != null && bmp.width > 0 && bmp.height > 0 -> Image(
                bitmap = bmp,
                contentDescription = file.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (square) 1f else bmp.width.toFloat() / bmp.height),
                contentScale = ContentScale.Crop,
            )
            else -> Box(
                Modifier
                    .fillMaxWidth()
                    .let { if (square) it.aspectRatio(1f) else it }
                    .height(110.dp).background(
                    MaterialTheme.colorScheme.surfaceVariant,
                ),
                contentAlignment = Alignment.Center,
            ) {
                if (coverLoaded) {
                    Icon(
                        fileIcon(file.mimeType),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (inSelection) {
            // Google-Photos checkmark: filled when picked, hollow circle when
            // selection mode is on but this tile is not picked.
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(24.dp)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                        CircleShape,
                    )
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}


/**
 * Collections landing tile: the newest photo of a phone album as a rounded
 * cover, with the album name underneath - like the collections tab of a
 * phone gallery. Tapping opens that album's photo grid.
 */
@Composable
private fun CollectionCoverTile(
    tile: CollectionTile,
    thumbs: ThumbnailLoader,
    onClick: () -> Unit,
) {
    Column(Modifier.clickable(onClick = onClick)) {
        var bitmap by remember(tile.folderId) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(tile.folderId) {
            tile.cover?.let { bitmap = thumbs.load(it.id) }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(MaterialTheme.shapes.small)
                // A flat brand tint, not surfaceVariant: the grey block read as
                // "photo failed to load" rather than "this album has no cover".
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = bitmap
            if (bmp != null && bmp.width > 0 && bmp.height > 0) {
                Image(
                    bitmap = bmp,
                    contentDescription = tile.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(
                    Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            tile.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun BackToCollectionsChip(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        Spacer(Modifier.width(4.dp))
        Text(LocalStrings.current.backToCollections)
    }
}

/** Icon + label action used by the album selection bar. */
@Composable
private fun BarAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    // Disabled actions keep their slot in the bar (stable layout) but read as
    // inert: standard M3 38% on-surface alpha for both icon and label.
    val effectiveTint = if (enabled) tint
    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = label, tint = effectiveTint)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = effectiveTint)
    }
}

/**
 * Two-finger pinch that reports a per-event distance ratio, used to change the
 * grid column count. A single finger is deliberately left unconsumed so the
 * list/grid keeps scrolling normally; only once a second pointer is down does
 * this handler consume the moves, taking over from the scroll.
 */
private fun Modifier.pinchToColumnCount(
    onPinchStart: () -> Unit,
    onScale: (Float) -> Unit,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var pressed = awaitPointerEvent(PointerEventPass.Main).changes.filter { it.pressed }
        while (pressed.size < 2) {
            if (pressed.isEmpty()) return@awaitEachGesture // first finger lifted
            pressed = awaitPointerEvent(PointerEventPass.Main).changes.filter { it.pressed }
        }
        onPinchStart()
        var last = distanceOf(pressed)
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val now = event.changes.filter { it.pressed }
            if (now.size < 2) break
            val d = distanceOf(now)
            if (last > 0f) onScale(d / last)
            last = d
            now.forEach { it.consume() }
        }
    }
}

/** Distance between the first two active pointers. */
private fun distanceOf(changes: List<PointerInputChange>): Float {
    val a = changes[0].position
    val b = changes[1].position
    return (a - b).getDistance()
}

/**
 * Paint-to-select on the uniform grid: only armed while a selection is active,
 * it waits past the touch slop so a plain tap still reaches the tile's own
 * click handler, then continuously feeds every cell the finger drags over into
 * [onSelectAt] (which only ever adds, mirroring Google Photos). Single-finger
 * scrolling outside selection mode is untouched because the modifier is inert
 * when [active] is false.
 */
private fun Modifier.dragSweepSelect(
    active: Boolean,
    onSelectAt: (Offset) -> Unit,
): Modifier = pointerInput(active) {
    if (!active) return@pointerInput
    val slop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var dragging = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.pressed } ?: break
            if (!dragging) {
                if ((change.position - down.position).getDistance() <= slop) continue
                dragging = true
                onSelectAt(down.position)
            }
            onSelectAt(change.position)
            change.consume()
        }
    }
}

/** Index of the visible grid cell under [pos] (coordinates relative to the grid). */
private fun LazyGridState.itemIndexAt(pos: Offset): Int? =
    layoutInfo.visibleItemsInfo.firstOrNull {
        pos.x >= it.offset.x && pos.x < it.offset.x + it.size.width &&
            pos.y >= it.offset.y && pos.y < it.offset.y + it.size.height
    }?.index
