package com.linan.barezen_drive.ui.screens.preview

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.linan.barezen_drive.core.dto.FileDto
import com.linan.barezen_drive.data.repo.FilesRepository
import com.linan.barezen_drive.ui.media.ThumbnailHub
import com.linan.barezen_drive.platform.isWebPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.linan.barezen_drive.i18n.LocalStrings

/**
 * Swipeable full-screen image viewer. Every page loads the full content with
 * the private-file preview endpoint; pages support pinch zoom + pan and
 * double-tap to toggle 1x/2.5x. At 1x a horizontal drag belongs to the pager,
 * so browsing photos stays natural.
 */
@Composable
fun ImageViewer(files: List<FileDto>, initialIndex: Int, repo: FilesRepository, onPageChange: (Int) -> Unit = {}) {
    val pagerState = rememberPagerState(initialPage = initialIndex.coerceIn(0, files.size - 1)) { files.size }
    // Photo viewers own a dark stage regardless of the app theme: a paper-white
    // backdrop washes out the picture and makes the chrome compete with it.
    Box(Modifier.fillMaxSize().background(Color(0xFF0B0C0E))) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            ZoomableImage(files[page], repo)
        }
        androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) {
            onPageChange(pagerState.currentPage)
        }
        Text(
            "${pagerState.currentPage + 1} / ${files.size}",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.9f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .background(
                    Color.Black.copy(alpha = 0.45f),
                    MaterialTheme.shapes.small,
                )
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

/**
 * Bytes the web viewer is willing to buffer for a full-size preview.
 *
 * `previewBytes` holds the encoded file in the JS heap and decoding adds a second,
 * larger bitmap beside it, so one 40 MB phone photo is two allocations a browser tab
 * is not sized for - and swiping through a roll repeats it for every photo. Native
 * is not gated: its decoder allocates lazily and off-heap.
 */
internal const val FULL_PREVIEW_WEB_LIMIT = 24L * 1024 * 1024

/** Whether this platform must refuse to buffer a full-size preview of [sizeBytes]. */
internal fun refusesFullPreview(sizeBytes: Long, webPlatform: Boolean): Boolean =
    webPlatform && sizeBytes > FULL_PREVIEW_WEB_LIMIT

@Composable
private fun ZoomableImage(file: FileDto, repo: FilesRepository) {
    var bitmap by remember(file.id) { mutableStateOf<ImageBitmap?>(null) }
    var error by remember(file.id) { mutableStateOf(false) }
    var tooLarge by remember(file.id) { mutableStateOf(false) }
    LaunchedEffect(file.id) {
        // Thumbnail first: the list cover is usually already in the thumbnail
        // cache, so the page paints immediately while the full image streams
        // in. The full-resolution bitmap replaces it on arrival.
        bitmap = ThumbnailHub.load(file.id)
        if (refusesFullPreview(file.size, isWebPlatform())) {
            // Whatever did load stays: the cover is the honest answer here, and
            // the download route remains the way to the original.
            tooLarge = true
            return@LaunchedEffect
        }
        val result = withContext(Dispatchers.Default) {
            runCatching { repo.previewBytes(file.id).decodeToImageBitmap() }
        }
        result.fold(
            onSuccess = { bitmap = it },
            onFailure = { error = true },
        )
    }

    var scale by remember(file.id) { mutableFloatStateOf(1f) }
    var offset by remember(file.id) { mutableStateOf(Offset.Zero) }

    Box(
        Modifier
            .fillMaxSize()
            // Gestures, Google-Photos style: at 1x the horizontal drag belongs
            // to the pager (swipe between photos); only a two-finger pinch
            // starts a zoom. Once zoomed in, drags pan the image instead.
            .pointerInput(file.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (event.changes.any { it.isConsumed }) break
                        if (pressed == 0) break
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        val multiTouch = pressed >= 2
                        if (multiTouch || scale > 1f) {
                            val newScale = (scale * zoomChange).coerceIn(1f, 6f)
                            scale = newScale
                            if (newScale > 1f) {
                                // Keep the scaled image covering the viewport:
                                // pan is bounded to the overflow on each side,
                                // so the picture can never be dragged fully
                                // off screen.
                                val maxX = size.width * (newScale - 1f) / 2f
                                val maxY = size.height * (newScale - 1f) / 2f
                                offset = Offset(
                                    (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                    (offset.y + panChange.y).coerceIn(-maxY, maxY),
                                )
                            } else {
                                offset = Offset.Zero
                            }
                            // Two fingers always belong to the zoom gesture;
                            // a single drag only when the image is zoomed in.
                            if (multiTouch || newScale > 1f) {
                                event.changes.forEach { if (it.pressed) it.consume() }
                            }
                        }
                    }
                }
            }
            .pointerInput(file.id) {
                detectTapGestures(onDoubleTap = {
                    if (scale > 1.2f) {
                        scale = 1f
                        offset = Offset.Zero
                    } else {
                        scale = 2.5f
                    }
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        when {
            bmp != null -> Image(
                bitmap = bmp,
                contentDescription = file.name,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
                contentScale = ContentScale.Fit,
            )
            error -> Text(
                LocalStrings.current.imageLoadFailed,
                color = Color(0xFFFF8A80),
                textAlign = TextAlign.Center,
            )
            tooLarge -> Text(
                LocalStrings.current.imageTooLargePreview,
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp),
            )
            else -> CircularProgressIndicator(color = Color.White)
        }
    }
}
