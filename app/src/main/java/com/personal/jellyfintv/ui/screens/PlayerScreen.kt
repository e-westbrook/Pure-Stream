package com.personal.jellyfintv.ui.screens

import android.app.Activity
import android.os.Build
import android.util.TypedValue
import android.view.KeyEvent
import android.view.Surface
import android.view.SurfaceView
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.personal.jellyfintv.R
import com.personal.jellyfintv.data.model.StreamQuality
import com.personal.jellyfintv.player.JellyfinPlayerController
import com.personal.jellyfintv.player.VideoResizeMode
import com.personal.jellyfintv.ui.screens.player.ChapterJumpStrip
import com.personal.jellyfintv.ui.screens.player.StatsForNerdsOverlay
import com.personal.jellyfintv.ui.screens.player.StreamSettingsSideSheet
import com.personal.jellyfintv.ui.screens.player.TimelineScrubBar
import com.personal.jellyfintv.ui.screens.player.TrackPickerSideSheet
import com.personal.jellyfintv.ui.screens.player.UpNextEpisodeCard
import com.personal.jellyfintv.ui.state.PlayerViewModel
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette
import kotlinx.coroutines.delay

private enum class SidePanelMode {
    AUDIO,
    SUBTITLE,
    SETTINGS,
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val delayedCues by viewModel.delayedCues.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var overlayVisible by remember { mutableStateOf(true) }
    var sidePanelMode by remember { mutableStateOf<SidePanelMode?>(null) }
    var showChaptersStrip by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPreviewMs by remember { mutableStateOf<Long?>(null) }
    var playerSurfaceView by remember { mutableStateOf<SurfaceView?>(null) }
    var seekHudLabel by remember { mutableStateOf<String?>(null) }
    var seekHudTargetMs by remember { mutableStateOf<Long?>(null) }
    var seekHudToken by remember { mutableIntStateOf(0) }

    val triggerQuickSeek: (Long) -> Unit = { deltaMs ->
        val basePos = viewModel.playerController.currentPositionMs()
        val maxPos = if (state.durationMs > 0L) state.durationMs else Long.MAX_VALUE
        val targetPos = (basePos + deltaMs).coerceIn(0L, maxPos)
        if (deltaMs < 0L) viewModel.seekBackward() else viewModel.seekForward()
        val seconds = deltaMs / 1_000L
        seekHudLabel = if (seconds > 0L) "+${seconds}s" else "${seconds}s"
        seekHudTargetMs = targetPos
        seekHudToken++
    }

    LaunchedEffect(seekHudToken) {
        if (seekHudToken > 0) {
            delay(1_100L)
            seekHudLabel = null
            seekHudTargetMs = null
        }
    }

    val rootFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }

    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Match display refresh rate (24p / 50p / 60p) seamlessly when supported on Android 11+.
    LaunchedEffect(playerSurfaceView, state.videoFrameRate, state.matchFrameRate) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return@LaunchedEffect
        val surface = playerSurfaceView?.holder?.surface ?: return@LaunchedEffect
        if (!surface.isValid) return@LaunchedEffect
        val targetFps = if (state.matchFrameRate) state.videoFrameRate ?: 0f else 0f
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                surface.setFrameRate(
                    targetFps,
                    Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE,
                    Surface.CHANGE_FRAME_RATE_ONLY_IF_SEAMLESS,
                )
            } else {
                surface.setFrameRate(targetFps, Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE)
            }
        }
    }

    BackHandler {
        when {
            sidePanelMode != null -> {
                sidePanelMode = null
                overlayVisible = true
            }
            showChaptersStrip -> {
                showChaptersStrip = false
                overlayVisible = true
            }
            scrubPreviewMs != null -> {
                scrubPreviewMs = null
                isScrubbing = false
            }
            state.showUpNextCard -> {
                viewModel.dismissUpNext()
            }
            else -> onBack()
        }
    }

    LaunchedEffect(overlayVisible, state.isPlaying, sidePanelMode, showChaptersStrip, isScrubbing) {
        if (overlayVisible && state.isPlaying && sidePanelMode == null && !showChaptersStrip && !isScrubbing) {
            delay(OVERLAY_AUTO_HIDE_MS)
            overlayVisible = false
            if (!state.showUpNextCard) {
                runCatching { rootFocusRequester.requestFocus() }
            }
        }
    }

    LaunchedEffect(overlayVisible, sidePanelMode, showChaptersStrip, state.showUpNextCard) {
        // Never fight focus while a side sheet, chapters strip, or Up Next card owns focus.
        if (sidePanelMode != null || showChaptersStrip || state.showUpNextCard) return@LaunchedEffect
        if (overlayVisible && !isScrubbing) {
            delay(40)
            runCatching { playPauseFocusRequester.requestFocus() }
        } else if (!overlayVisible) {
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) {
                    return@onPreviewKeyEvent false
                }
                if (sidePanelMode != null || showChaptersStrip) {
                    return@onPreviewKeyEvent false
                }
                when (keyEvent.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        viewModel.togglePlayPause()
                        overlayVisible = true
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_PLAY -> {
                        viewModel.play()
                        overlayVisible = true
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                        viewModel.pause()
                        overlayVisible = true
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_REWIND -> {
                        if (overlayVisible) {
                            viewModel.seekBackward()
                        } else {
                            triggerQuickSeek(-JellyfinPlayerController.SEEK_BACK_MS)
                        }
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                        if (overlayVisible) {
                            viewModel.seekForward()
                        } else {
                            triggerQuickSeek(JellyfinPlayerController.SEEK_FORWARD_MS)
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER,
                    -> {
                        if (!overlayVisible && !state.showUpNextCard) {
                            viewModel.togglePlayPause()
                            overlayVisible = true
                            true
                        } else {
                            false
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (!overlayVisible && !state.showUpNextCard) {
                            triggerQuickSeek(-JellyfinPlayerController.SEEK_BACK_MS)
                            true
                        } else {
                            false
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (!overlayVisible && !state.showUpNextCard) {
                            triggerQuickSeek(JellyfinPlayerController.SEEK_FORWARD_MS)
                            true
                        } else {
                            false
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_UP,
                    KeyEvent.KEYCODE_DPAD_DOWN,
                    -> {
                        if (!overlayVisible && !state.showUpNextCard) {
                            overlayVisible = true
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            },
    ) {
        val playerResizeMode = when (state.resizeMode) {
            VideoResizeMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
            VideoResizeMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            VideoResizeMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        }

        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = false
                    keepScreenOn = true
                    isFocusable = false
                    resizeMode = playerResizeMode
                    player = viewModel.playerController.exoPlayer
                    playerSurfaceView = videoSurfaceView as? SurfaceView
                }
            },
            update = { playerView ->
                if (playerView.player !== viewModel.playerController.exoPlayer) {
                    playerView.player = viewModel.playerController.exoPlayer
                }
                if (playerView.resizeMode != playerResizeMode) {
                    playerView.resizeMode = playerResizeMode
                }
                val sv = playerView.videoSurfaceView as? SurfaceView
                if (sv !== playerSurfaceView) {
                    playerSurfaceView = sv
                }
                playerView.subtitleView?.let { subView ->
                    val bgColor = android.graphics.Color.argb(
                        (state.subtitleBg.alpha * 255f).toInt().coerceIn(0, 255),
                        0,
                        0,
                        0,
                    )
                    subView.setStyle(
                        CaptionStyleCompat(
                            android.graphics.Color.WHITE,
                            bgColor,
                            android.graphics.Color.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                            android.graphics.Color.BLACK,
                            null,
                        ),
                    )
                    subView.setApplyEmbeddedStyles(false)
                    subView.setApplyEmbeddedFontSizes(false)
                    subView.setFixedTextSize(
                        TypedValue.COMPLEX_UNIT_SP,
                        state.subtitleSize.fixedSizeSp,
                    )
                    if (state.subtitleDelayMs > 0L) {
                        subView.setCues(delayedCues)
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (!state.errorMessage.isNullOrBlank()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(TvPalette.DrawerContainer, RoundedCornerShape(16.dp))
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Playback error",
                    style = MaterialTheme.typography.titleLarge,
                    color = TvPalette.OnSurface,
                )
                Text(
                    text = state.errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvPalette.Error,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryActionPill(
                        label = "Retry",
                        iconRes = R.drawable.ic_refresh,
                        onClick = { viewModel.loadItem() },
                    )
                    if (state.isHls) {
                        SecondaryActionPill(
                            label = "Try Direct Play",
                            onClick = { viewModel.selectQuality(StreamQuality.DIRECT_PLAY) },
                        )
                    }
                    SecondaryActionPill(
                        label = "Exit",
                        iconRes = R.drawable.ic_arrow_back,
                        onClick = onBack,
                    )
                }
            }
        } else if (state.isLoading || state.isBuffering) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color(0x990C0D12), RoundedCornerShape(24.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                val loadingLabel = when {
                    state.isLoading && state.isHls -> "Starting ${state.selectedQuality.shortLabel} stream..."
                    state.isLoading -> "Starting Direct Play..."
                    else -> "Buffering..."
                }
                Text(
                    text = loadingLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }
        }

        // Transient status notice (e.g., Direct Play -> HLS auto-fallback)
        AnimatedVisibility(
            visible = !state.statusNotice.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = TvDimens.SafeVertical + 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .background(Color(0xD91A2233), RoundedCornerShape(20.dp))
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                Text(
                    text = state.statusNotice.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = TvPalette.Primary,
                )
            }
        }

        // Stats for Nerds diagnostic overlay
        AnimatedVisibility(
            visible = state.showStatsOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = TvDimens.SafeHorizontal, top = TvDimens.SafeVertical + 68.dp),
        ) {
            StatsForNerdsOverlay(state = state)
        }

        // Minimal transient seek-skip pill when seeking with controls hidden
        AnimatedVisibility(
            visible = seekHudLabel != null && !overlayVisible && sidePanelMode == null && !showChaptersStrip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 52.dp),
        ) {
            val label = seekHudLabel ?: return@AnimatedVisibility
            val targetMs = seekHudTargetMs ?: state.currentPositionMs
            Row(
                modifier = Modifier
                    .background(Color(0xD90E121C), RoundedCornerShape(24.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = TvPalette.Primary,
                )
                Text(
                    text = formatDurationMs(targetMs),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                )
            }
        }

        // Main player controls overlay
        AnimatedVisibility(
            visible = overlayVisible && sidePanelMode == null && !showChaptersStrip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0xCC06070B),
                                1f to Color.Transparent,
                            ),
                        )
                        .padding(
                            horizontal = TvDimens.SafeHorizontal,
                            vertical = TvDimens.SafeVertical,
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TvIconCircleButton(
                            iconRes = R.drawable.ic_arrow_back,
                            contentDescription = "Back",
                            onClick = onBack,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = state.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            if (!state.subtitle.isNullOrBlank()) {
                                Text(
                                    text = state.subtitle.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TvPalette.OnSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MetaBadge(
                            text = if (state.isDirectPlay) {
                                "DIRECT PLAY"
                            } else {
                                state.selectedQuality.shortLabel.uppercase()
                            },
                            containerColor = TvPalette.PrimaryContainer.copy(alpha = 0.85f),
                            contentColor = TvPalette.Primary,
                        )
                        if (!state.container.isNullOrBlank()) {
                            MetaBadge(
                                text = state.container.orEmpty().uppercase(),
                                containerColor = Color(0x55FFFFFF),
                                contentColor = Color.White,
                            )
                        }
                        if (state.playbackSpeed != 1.0f) {
                            MetaBadge(
                                text = "${state.playbackSpeed}x",
                                containerColor = Color(0x55FFFFFF),
                                contentColor = Color.White,
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        LiveClockText()
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                1f to Color(0xE806070B),
                            ),
                        )
                        .padding(
                            horizontal = TvDimens.SafeHorizontal,
                            vertical = TvDimens.SafeVertical,
                        ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val displayedPositionMs = scrubPreviewMs ?: state.currentPositionMs
                    val durationMs = state.durationMs
                    val progress = if (durationMs > 0L) {
                        (displayedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val bufferedFraction = if (durationMs > 0L) {
                        (state.bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val remainingMs = (durationMs - displayedPositionMs).coerceAtLeast(0L)
                    val activeChapter = remember(state.chapters, displayedPositionMs) {
                        state.chapters.lastOrNull { it.startPositionMs <= displayedPositionMs }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TimelineScrubBar(
                            fraction = progress,
                            bufferedFraction = bufferedFraction,
                            currentPositionMs = displayedPositionMs,
                            durationMs = durationMs,
                            isPreviewing = scrubPreviewMs != null,
                            chapters = state.chapters,
                            trickplay = state.trickplay,
                            httpHeaders = state.httpHeaders,
                            tileUrlProvider = viewModel::getTrickplayTileUrl,
                            onFocusChanged = { focused ->
                                isScrubbing = focused
                                if (!focused) scrubPreviewMs = null
                            },
                            onScrubChange = { newPosMs -> scrubPreviewMs = newPosMs },
                            onSeekCommit = { targetMs ->
                                scrubPreviewMs = null
                                viewModel.seekTo(targetMs)
                            },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val timeText = buildString {
                                if (scrubPreviewMs != null) append("Seek to ")
                                append(formatDurationMs(displayedPositionMs))
                                activeChapter?.name?.takeIf { it.isNotBlank() }?.let {
                                    append(" • ")
                                    append(it)
                                }
                                if (scrubPreviewMs != null) append(" (Press OK)")
                            }
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (scrubPreviewMs != null) TvPalette.Primary else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (durationMs > 0L) {
                                    "-${formatDurationMs(remainingMs)}  /  ${formatDurationMs(durationMs)}"
                                } else {
                                    "--:--"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = TvPalette.OnSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TvIconCircleButton(
                                iconRes = R.drawable.ic_replay_10,
                                contentDescription = "Rewind 10 seconds",
                                onClick = viewModel::seekBackward,
                                size = 46.dp,
                            )
                            TvIconCircleButton(
                                iconRes = if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                onClick = viewModel::togglePlayPause,
                                size = 56.dp,
                                primaryStyle = true,
                                modifier = Modifier.focusRequester(playPauseFocusRequester),
                            )
                            TvIconCircleButton(
                                iconRes = R.drawable.ic_forward_30,
                                contentDescription = "Forward 30 seconds",
                                onClick = viewModel::seekForward,
                                size = 46.dp,
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (state.chapters.size > 1) {
                                SecondaryActionPill(
                                    label = "Chapters",
                                    onClick = { showChaptersStrip = true },
                                )
                            }
                            SecondaryActionPill(
                                label = "Audio (${state.audioTracks.size})",
                                iconRes = R.drawable.ic_audiotrack,
                                onClick = { sidePanelMode = SidePanelMode.AUDIO },
                            )
                            SecondaryActionPill(
                                label = "Subtitles (${state.subtitleTracks.size})",
                                iconRes = R.drawable.ic_subtitles,
                                onClick = { sidePanelMode = SidePanelMode.SUBTITLE },
                            )
                            TvIconCircleButton(
                                iconRes = R.drawable.ic_settings,
                                contentDescription = "Stream Settings",
                                onClick = { sidePanelMode = SidePanelMode.SETTINGS },
                                size = 44.dp,
                            )
                        }
                    }
                }
            }
        }

        // Chapter quick-jump strip
        AnimatedVisibility(
            visible = showChaptersStrip && sidePanelMode == null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            ChapterJumpStrip(
                chapters = state.chapters,
                currentPositionMs = state.currentPositionMs,
                onSelectChapter = viewModel::jumpToChapter,
                onClose = {
                    showChaptersStrip = false
                    overlayVisible = true
                },
            )
        }

        // Skip Intro / Recap / Credits floating pill
        AnimatedVisibility(
            visible = state.activeSkipSegment != null && sidePanelMode == null && !showChaptersStrip && !state.showUpNextCard,
            enter = fadeIn() + slideInHorizontally { it / 2 },
            exit = fadeOut() + slideOutHorizontally { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = TvDimens.SafeHorizontal,
                    bottom = if (overlayVisible) 182.dp else 44.dp,
                ),
        ) {
            val segment = state.activeSkipSegment ?: return@AnimatedVisibility
            PrimaryActionPill(
                label = segment.type.buttonLabel,
                iconRes = R.drawable.ic_skip_next,
                onClick = viewModel::skipSegment,
            )
        }

        // Auto-play Up Next episode countdown card
        AnimatedVisibility(
            visible = state.showUpNextCard && state.nextEpisode != null && sidePanelMode == null && !showChaptersStrip,
            enter = fadeIn() + slideInHorizontally { it / 2 },
            exit = fadeOut() + slideOutHorizontally { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = TvDimens.SafeHorizontal,
                    bottom = if (overlayVisible) 182.dp else 44.dp,
                ),
        ) {
            val nextEp = state.nextEpisode ?: return@AnimatedVisibility
            UpNextEpisodeCard(
                episode = nextEp,
                countdownSec = state.upNextCountdownSec,
                onPlayNow = viewModel::playNextNow,
                onCancel = viewModel::dismissUpNext,
            )
        }

        // Right-side audio / subtitle / stream settings panels (full-screen scrim + focus handoff)
        AnimatedVisibility(
            visible = sidePanelMode != null,
            enter = fadeIn() + slideInHorizontally { it / 3 },
            exit = fadeOut() + slideOutHorizontally { it / 3 },
            modifier = Modifier.fillMaxSize(),
        ) {
            when (sidePanelMode ?: SidePanelMode.SETTINGS) {
                SidePanelMode.AUDIO -> TrackPickerSideSheet(
                    title = "Audio Tracks",
                    includeOffOption = false,
                    tracks = state.audioTracks,
                    onSelect = { track ->
                        if (track != null) viewModel.selectAudioTrack(track)
                        sidePanelMode = null
                        overlayVisible = true
                    },
                    onClose = {
                        sidePanelMode = null
                        overlayVisible = true
                    },
                )

                SidePanelMode.SUBTITLE -> TrackPickerSideSheet(
                    title = "Subtitles",
                    includeOffOption = true,
                    tracks = state.subtitleTracks,
                    onSelect = { track ->
                        viewModel.selectSubtitleTrack(track)
                        sidePanelMode = null
                        overlayVisible = true
                    },
                    onClose = {
                        sidePanelMode = null
                        overlayVisible = true
                    },
                )

                SidePanelMode.SETTINGS -> StreamSettingsSideSheet(
                    selectedQuality = state.selectedQuality,
                    playbackSpeed = state.playbackSpeed,
                    resizeMode = state.resizeMode,
                    subtitleSize = state.subtitleSize,
                    subtitleBg = state.subtitleBg,
                    subtitleDelayMs = state.subtitleDelayMs,
                    showStatsOverlay = state.showStatsOverlay,
                    containerLabel = state.container,
                    isDirectPlay = state.isDirectPlay,
                    onSelectQuality = { quality ->
                        viewModel.selectQuality(quality)
                        sidePanelMode = null
                        overlayVisible = true
                    },
                    onSelectSpeed = viewModel::selectPlaybackSpeed,
                    onSelectResizeMode = viewModel::selectResizeMode,
                    onSelectSubtitleSize = viewModel::setSubtitleSize,
                    onSelectSubtitleBg = viewModel::setSubtitleBg,
                    onAdjustSubtitleDelayMs = viewModel::adjustSubtitleDelayMs,
                    onResetSubtitleDelay = viewModel::resetSubtitleDelay,
                    onToggleStatsOverlay = viewModel::toggleStatsOverlay,
                    onClose = {
                        sidePanelMode = null
                        overlayVisible = true
                    },
                )
            }
        }
    }
}

private const val OVERLAY_AUTO_HIDE_MS = 5_000L
