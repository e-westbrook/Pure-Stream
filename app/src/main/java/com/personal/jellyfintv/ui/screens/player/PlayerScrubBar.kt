package com.personal.jellyfintv.ui.screens.player

import android.graphics.Bitmap
import android.util.LruCache
import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.personal.jellyfintv.data.model.ChapterMarker
import com.personal.jellyfintv.data.model.TrickplayMetadata
import com.personal.jellyfintv.ui.screens.formatDurationMs
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette
import kotlinx.coroutines.delay

/**
 * Interactive D-pad and pointer scrubbable progress timeline with buffered range,
 * chapter tick markers, and optional floating Trickplay thumbnail sprite previews.
 */
@Composable
fun TimelineScrubBar(
    fraction: Float,
    bufferedFraction: Float,
    currentPositionMs: Long,
    durationMs: Long,
    isPreviewing: Boolean,
    chapters: List<ChapterMarker>,
    trickplay: TrickplayMetadata?,
    httpHeaders: Map<String, String>,
    tileUrlProvider: (Int) -> String?,
    onFocusChanged: (Boolean) -> Unit,
    onScrubChange: (Long) -> Unit,
    onSeekCommit: (Long) -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val clampedFraction = fraction.coerceIn(0f, 1f)
    val clampedBuffered = bufferedFraction.coerceIn(clampedFraction, 1f)

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val barWidth = maxWidth

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (isPreviewing && trickplay != null && durationMs > 0L) {
                val previewWidth = 176.dp
                val previewOffset = ((barWidth - previewWidth) * clampedFraction)
                    .coerceIn(0.dp, (barWidth - previewWidth).coerceAtLeast(0.dp))

                TrickplayPreviewCard(
                    positionMs = currentPositionMs,
                    trickplay = trickplay,
                    httpHeaders = httpHeaders,
                    tileUrlProvider = tileUrlProvider,
                    modifier = Modifier
                        .offset { IntOffset(x = previewOffset.roundToPx(), y = 0) }
                        .width(previewWidth),
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .onFocusChanged { focusState ->
                        isFocused = focusState.isFocused
                        onFocusChanged(focusState.isFocused)
                    }
                    .focusable()
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.nativeKeyEvent.action != KeyEvent.ACTION_DOWN || durationMs <= 0L) {
                            return@onPreviewKeyEvent false
                        }
                        val repeat = keyEvent.nativeKeyEvent.repeatCount
                        val stepMs = when {
                            repeat >= 15 -> 60_000L
                            repeat >= 5 -> 30_000L
                            else -> 10_000L
                        }
                        when (keyEvent.nativeKeyEvent.keyCode) {
                            KeyEvent.KEYCODE_DPAD_LEFT -> {
                                onScrubChange((currentPositionMs - stepMs).coerceIn(0L, durationMs))
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                onScrubChange((currentPositionMs + stepMs).coerceIn(0L, durationMs))
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            KeyEvent.KEYCODE_ENTER,
                            -> {
                                onSeekCommit(currentPositionMs)
                                true
                            }
                            else -> false
                        }
                    }
                    .pointerInput(durationMs) {
                        if (durationMs <= 0L) return@pointerInput
                        detectTapGestures { offset ->
                            val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeekCommit((ratio * durationMs).toLong())
                        }
                    }
                    .pointerInput(durationMs) {
                        if (durationMs <= 0L) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragEnd = { onSeekCommit(currentPositionMs) },
                            onHorizontalDrag = { change, _ ->
                                val ratio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                onScrubChange((ratio * durationMs).toLong())
                            },
                        )
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                val trackHeight = if (isFocused) 9.dp else 5.dp
                val thumbSize = if (isFocused) 20.dp else 12.dp
                val thumbOffsetX = ((maxWidth - thumbSize) * clampedFraction).coerceAtLeast(0.dp)

                // Background track + buffer bar + active filled track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(trackHeight)
                        .clip(RoundedCornerShape(trackHeight / 2))
                        .background(if (isFocused) Color(0x66FFFFFF) else TvPalette.ProgressTrack),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(clampedBuffered)
                            .fillMaxHeight()
                            .background(Color(0x44FFFFFF)),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(clampedFraction)
                            .fillMaxHeight()
                            .background(if (isFocused || isPreviewing) Color.White else TvPalette.Primary),
                    )
                }

                // Chapter tick markers
                if (durationMs > 0L && chapters.size > 1) {
                    chapters.forEach { chapter ->
                        if (chapter.startPositionMs in 1L until durationMs) {
                            val chFraction = (chapter.startPositionMs.toFloat() / durationMs.toFloat())
                                .coerceIn(0.01f, 0.99f)
                            val chOffset = (maxWidth * chFraction) - 1.dp
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(x = chOffset.roundToPx(), y = 0) }
                                    .width(2.dp)
                                    .height(trackHeight + 4.dp)
                                    .background(Color(0xCC06070B)),
                            )
                        }
                    }
                }

                // Scrubber thumb dot
                Box(
                    modifier = Modifier
                        .offset { IntOffset(x = thumbOffsetX.roundToPx(), y = 0) }
                        .size(thumbSize)
                        .background(
                            color = if (isFocused || isPreviewing) Color.White else TvPalette.Primary,
                            shape = CircleShape,
                        ),
                )
            }
        }
    }
}

@Composable
private fun TrickplayPreviewCard(
    positionMs: Long,
    trickplay: TrickplayMetadata,
    httpHeaders: Map<String, String>,
    tileUrlProvider: (Int) -> String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tileIndex = trickplay.tileIndexForPosition(positionMs)
    val col = trickplay.columnForPosition(positionMs)
    val row = trickplay.rowForPosition(positionMs)
    val tileUrl = remember(trickplay, tileIndex) { tileUrlProvider(tileIndex) }
    val tileCache = remember(trickplay) { LruCache<Int, Bitmap>(4) }

    var tileBitmap by remember(tileIndex, tileUrl) { mutableStateOf(tileCache.get(tileIndex)) }

    LaunchedEffect(tileIndex, tileUrl) {
        if (tileUrl.isNullOrBlank()) {
            tileBitmap = null
            return@LaunchedEffect
        }
        tileCache.get(tileIndex)?.let { cached ->
            tileBitmap = cached
            return@LaunchedEffect
        }
        val request = ImageRequest.Builder(context)
            .data(tileUrl)
            .allowHardware(false)
            .apply {
                httpHeaders.forEach { (key, value) ->
                    addHeader(key, value)
                }
            }
            .build()
        val result = runCatching { context.imageLoader.execute(request) }.getOrNull()
        val bitmap = (result as? SuccessResult)?.drawable?.toBitmap()
        if (bitmap != null) {
            tileCache.put(tileIndex, bitmap)
            tileBitmap = bitmap
        }
    }

    val croppedBitmap = remember(tileBitmap, col, row, trickplay) {
        val source = tileBitmap ?: return@remember null
        val cellW = trickplay.width.takeIf { it > 0 } ?: (source.width / trickplay.tileWidth.coerceAtLeast(1))
        val cellH = trickplay.height.takeIf { it > 0 } ?: (source.height / trickplay.tileHeight.coerceAtLeast(1))
        val x = (col * cellW).coerceAtLeast(0)
        val y = (row * cellH).coerceAtLeast(0)
        if (cellW <= 0 || cellH <= 0 || x + cellW > source.width || y + cellH > source.height) {
            null
        } else {
            runCatching { Bitmap.createBitmap(source, x, y, cellW, cellH) }.getOrNull()
        }
    }

    if (croppedBitmap != null) {
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xE60B0D14))
                .border(1.5.dp, Color(0x88FFFFFF), RoundedCornerShape(10.dp))
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Image(
                bitmap = croppedBitmap.asImageBitmap(),
                contentDescription = "Preview at ${formatDurationMs(positionMs)}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(6.dp)),
            )
            Text(
                text = formatDurationMs(positionMs),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
    }
}

/**
 * Horizontal chapter quick-jump strip displayed when the user opens Chapters from the player overlay.
 */
@Composable
fun ChapterJumpStrip(
    chapters: List<ChapterMarker>,
    currentPositionMs: Long,
    onSelectChapter: (ChapterMarker) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeIdx = remember(chapters, currentPositionMs) {
        chapters.indexOfLast { it.startPositionMs <= currentPositionMs }.coerceAtLeast(0)
    }
    val initialRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(50)
        runCatching { initialRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xEE0B0D14), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .padding(horizontal = TvDimens.SafeHorizontal, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Chapters (${chapters.size})",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            itemsIndexed(chapters, key = { idx, ch -> "ch-$idx-${ch.startPositionMs}" }) { idx, chapter ->
                val isCurrent = idx == activeIdx
                Surface(
                    onClick = {
                        onSelectChapter(chapter)
                        onClose()
                    },
                    shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(12.dp)),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (isCurrent) TvPalette.PrimaryContainer else TvPalette.SurfaceContainerHigh,
                        contentColor = if (isCurrent) TvPalette.Primary else TvPalette.OnSurface,
                        focusedContainerColor = TvPalette.FocusRing,
                        focusedContentColor = Color(0xFF0C1018),
                    ),
                    border = ClickableSurfaceDefaults.border(
                        focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(12.dp)),
                    ),
                    modifier = Modifier
                        .width(184.dp)
                        .then(if (idx == activeIdx) Modifier.focusRequester(initialRequester) else Modifier),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = formatDurationMs(chapter.startPositionMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = chapter.name.ifBlank { "Chapter ${idx + 1}" },
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
