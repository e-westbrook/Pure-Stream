package com.personal.jellyfintv.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import com.personal.jellyfintv.data.model.PlaybackDetails
import com.personal.jellyfintv.data.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class JellyfinPlayerController(
    context: Context,
    private val reporter: JellyfinPlaybackReporter,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext

    private var _exoPlayer: ExoPlayer? = null
    val exoPlayer: ExoPlayer
        get() = _exoPlayer ?: createPlayer().also { _exoPlayer = it }

    private var mediaSession: MediaSession? = null
    private var positionTickerJob: Job? = null
    private var currentDetails: PlaybackDetails? = null
    private var reportingStarted = false
    private var released = false
    private var pendingAudioStreamIndex: Int? = null
    private var pendingSubtitleStreamIndex: Int? = null
    private var initialStreamsApplied = false
    private var directPlayFallbackHandler: ((resumePositionMs: Long, reason: String) -> Boolean)? = null

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _delayedCues = MutableStateFlow<List<Cue>>(emptyList())
    val delayedCues: StateFlow<List<Cue>> = _delayedCues.asStateFlow()
    private var cueDelayJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
            syncPositionFromPlayer()
            reportImmediateProgress()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = _exoPlayer ?: return
            val isBuffering = playbackState == Player.STATE_BUFFERING
            val isEnded = playbackState == Player.STATE_ENDED
            _uiState.update {
                it.copy(
                    isBuffering = isBuffering,
                    isEnded = isEnded,
                    isLoading = it.isLoading && isBuffering,
                )
            }
            syncPositionFromPlayer()

            if (playbackState == Player.STATE_READY && !reportingStarted) {
                currentDetails?.let { details ->
                    reportingStarted = true
                    reporter.beginSession(
                        details = details,
                        scope = scope,
                        snapshotProvider = ::currentSnapshot,
                    )
                }
            } else if (playbackState == Player.STATE_ENDED) {
                val finalPos = player.duration.takeIf { it > 0L } ?: _uiState.value.currentPositionMs
                scope.launch {
                    reporter.endSession(finalPositionMs = finalPos, failed = false)
                }
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            updateTracks(tracks)
            applyPendingInitialStreamsIfNeeded(tracks)
        }

        override fun onCues(cueGroup: CueGroup) {
            val delayMs = _uiState.value.subtitleDelayMs
            cueDelayJob?.cancel()
            if (delayMs <= 0L) {
                _delayedCues.value = cueGroup.cues
            } else {
                val snapshot = cueGroup.cues.toList()
                cueDelayJob = scope.launch {
                    delay(delayMs)
                    _delayedCues.value = snapshot
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val failedPos = _uiState.value.currentPositionMs
            val details = currentDetails
            val reason = error.localizedMessage ?: error.errorCodeName
            if (details?.isDirectPlay == true &&
                directPlayFallbackHandler?.invoke(failedPos, reason) == true
            ) {
                return
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = error.localizedMessage ?: "Playback failed (${error.errorCodeName}).",
                )
            }
            scope.launch {
                reporter.endSession(finalPositionMs = failedPos, failed = true)
            }
        }
    }

    fun setDirectPlayFallbackHandler(
        handler: (resumePositionMs: Long, reason: String) -> Boolean,
    ) {
        directPlayFallbackHandler = handler
    }

    private fun createPlayer(): ExoPlayer {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(appContext)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(SEEK_BACK_MS)
            .setSeekForwardIncrementMs(SEEK_FORWARD_MS)
            .build()
            .also { player ->
                player.addListener(playerListener)
                mediaSession = MediaSession.Builder(appContext, player).build()
            }
    }

    fun applyPreferences(settings: AppSettings) {
        _uiState.update {
            it.copy(
                subtitleSize = settings.subtitleSize,
                subtitleBg = settings.subtitleBg,
                autoPlayNext = settings.autoPlayNext,
                autoSkipIntro = settings.autoSkipIntro,
                matchFrameRate = settings.matchFrameRate,
            )
        }
    }

    fun setStatusNotice(notice: String?) {
        _uiState.update { it.copy(statusNotice = notice) }
    }

    fun toggleStatsOverlay() {
        _uiState.update { it.copy(showStatsOverlay = !it.showStatsOverlay) }
    }

    fun adjustSubtitleDelayMs(deltaMs: Long) {
        _uiState.update {
            val next = (it.subtitleDelayMs + deltaMs).coerceIn(0L, MAX_SUBTITLE_DELAY_MS)
            it.copy(subtitleDelayMs = next)
        }
    }

    fun resetSubtitleDelay() {
        _uiState.update { it.copy(subtitleDelayMs = 0L) }
    }

    fun setUpNextState(visible: Boolean, countdownSec: Int) {
        _uiState.update {
            if (it.showUpNextCard == visible && it.upNextCountdownSec == countdownSec) {
                it
            } else {
                it.copy(showUpNextCard = visible, upNextCountdownSec = countdownSec)
            }
        }
    }

    fun load(details: PlaybackDetails) {
        if (released) return
        val previousState = _uiState.value

        currentDetails = details
        reportingStarted = false
        pendingAudioStreamIndex = details.initialAudioStreamIndex
        pendingSubtitleStreamIndex = details.initialSubtitleStreamIndex
        initialStreamsApplied = false
        cueDelayJob?.cancel()
        _delayedCues.value = emptyList()

        _uiState.value = PlayerUiState(
            isLoading = true,
            currentItemId = details.itemId,
            title = details.title,
            subtitle = details.subtitle,
            container = details.container,
            isDirectPlay = details.isDirectPlay,
            isHls = details.isHls,
            selectedQuality = details.quality,
            playbackSpeed = previousState.playbackSpeed,
            resizeMode = previousState.resizeMode,
            currentPositionMs = details.resumePositionMs,
            durationMs = details.durationMs,
            httpHeaders = details.httpHeaders,
            chapters = details.chapters,
            trickplay = details.trickplay,
            segments = details.segments,
            nextEpisode = details.nextEpisode,
            subtitleSize = previousState.subtitleSize,
            subtitleBg = previousState.subtitleBg,
            subtitleDelayMs = previousState.subtitleDelayMs,
            autoPlayNext = previousState.autoPlayNext,
            autoSkipIntro = previousState.autoSkipIntro,
            matchFrameRate = previousState.matchFrameRate,
            showStatsOverlay = previousState.showStatsOverlay,
            videoCodec = details.videoCodec,
            audioCodec = details.audioCodec,
            videoWidth = details.videoWidth,
            videoHeight = details.videoHeight,
            videoFrameRate = details.videoFrameRate,
            videoBitRate = details.videoBitRate,
            transcodeReason = details.transcodeReason,
            statusNotice = previousState.statusNotice,
        )

        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(details.httpHeaders)

        val mediaSourceFactory = DefaultMediaSourceFactory(httpDataSourceFactory)
        val subtitleConfigs = details.externalSubtitles.map { sub ->
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setId(sub.index.toString())
                .setMimeType(sub.mimeType)
                .setLanguage(sub.language)
                .setLabel(sub.label)
                .setSelectionFlags(
                    (if (sub.isDefault) C.SELECTION_FLAG_DEFAULT else 0) or
                        (if (sub.isForced) C.SELECTION_FLAG_FORCED else 0),
                )
                .build()
        }

        val mediaItemBuilder = MediaItem.Builder()
            .setMediaId(details.itemId)
            .setUri(details.streamUrl)
            .setSubtitleConfigurations(subtitleConfigs)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(details.title)
                    .setSubtitle(details.subtitle)
                    .build(),
            )
        if (details.isHls) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }

        val mediaSource = mediaSourceFactory.createMediaSource(mediaItemBuilder.build())
        val player = exoPlayer
        player.setMediaSource(mediaSource, details.resumePositionMs)
        player.setPlaybackSpeed(previousState.playbackSpeed)
        player.prepare()
        player.playWhenReady = true
        startPositionTicker()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.5f)
        _exoPlayer?.setPlaybackSpeed(clamped)
        _uiState.update { it.copy(playbackSpeed = clamped) }
    }

    fun setResizeMode(mode: VideoResizeMode) {
        _uiState.update { it.copy(resizeMode = mode) }
    }

    fun currentPositionMs(): Long =
        _exoPlayer?.currentPosition?.coerceAtLeast(0L) ?: _uiState.value.currentPositionMs

    fun setError(message: String) {
        _uiState.update {
            it.copy(
                isLoading = false,
                isBuffering = false,
                errorMessage = message,
            )
        }
    }

    fun play() {
        _exoPlayer?.play()
    }

    fun pause() {
        _exoPlayer?.pause()
    }

    fun togglePlayPause() {
        val player = _exoPlayer ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            player.play()
        }
    }

    fun skipActiveSegment() {
        val seg = _uiState.value.activeSkipSegment ?: return
        _uiState.update { it.copy(activeSkipSegment = null) }
        seekTo(seg.endPositionMs)
    }

    fun seekBy(deltaMs: Long) {
        val player = _exoPlayer ?: return
        val maxDuration = player.duration.takeIf { it > 0L } ?: _uiState.value.durationMs
        val target = if (maxDuration > 0L) {
            (player.currentPosition + deltaMs).coerceIn(0L, maxDuration)
        } else {
            (player.currentPosition + deltaMs).coerceAtLeast(0L)
        }
        seekTo(target)
    }

    fun seekTo(positionMs: Long) {
        val player = _exoPlayer ?: return
        val maxDuration = player.duration.takeIf { it > 0L } ?: _uiState.value.durationMs
        val clamped = if (maxDuration > 0L) {
            positionMs.coerceIn(0L, maxDuration)
        } else {
            positionMs.coerceAtLeast(0L)
        }
        cueDelayJob?.cancel()
        _delayedCues.value = emptyList()
        player.seekTo(clamped)
        syncPositionFromPlayer()
        reportImmediateProgress()
    }

    fun selectAudioTrack(track: MediaTrackInfo) {
        val player = _exoPlayer ?: return
        val group = player.currentTracks.groups.getOrNull(track.groupIndex) ?: return
        if (group.type != C.TRACK_TYPE_AUDIO) return

        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .addOverride(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
            .build()
    }

    fun selectSubtitleTrack(track: MediaTrackInfo?) {
        val player = _exoPlayer ?: return
        val builder = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)

        if (track == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            cueDelayJob?.cancel()
            _delayedCues.value = emptyList()
        } else {
            val group = player.currentTracks.groups.getOrNull(track.groupIndex) ?: return
            if (group.type != C.TRACK_TYPE_TEXT) return
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.addOverride(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
        }

        player.trackSelectionParameters = builder.build()
    }

    suspend fun stopAndReport() {
        val finalPos = currentPositionMs()
        _exoPlayer?.pause()
        if (reportingStarted) {
            reportingStarted = false
            reporter.endSession(finalPositionMs = finalPos, failed = false)
        }
    }

    fun release() {
        if (released) return
        released = true
        positionTickerJob?.cancel()
        positionTickerJob = null
        cueDelayJob?.cancel()
        cueDelayJob = null

        val finalPos = currentPositionMs()
        val stopScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        stopScope.launch {
            try {
                reporter.endSession(finalPositionMs = finalPos, failed = false)
            } finally {
                stopScope.cancel()
            }
        }

        mediaSession?.release()
        mediaSession = null
        _exoPlayer?.removeListener(playerListener)
        _exoPlayer?.release()
        _exoPlayer = null
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                syncPositionFromPlayer()
                delay(POSITION_TICK_INTERVAL_MS)
            }
        }
    }

    private fun syncPositionFromPlayer() {
        val player = _exoPlayer ?: return
        val positionMs = player.currentPosition.coerceAtLeast(0L)
        val bufferedMs = player.bufferedPosition.coerceAtLeast(positionMs)
        val durationMs = player.duration.takeIf { it > 0L } ?: _uiState.value.durationMs
        val dropped = player.videoDecoderCounters?.droppedBufferCount ?: 0
        val activeSeg = currentDetails?.segments?.firstOrNull { seg ->
            seg.endPositionMs > seg.startPositionMs &&
                positionMs >= seg.startPositionMs &&
                positionMs < seg.endPositionMs
        }
        val videoFmt = player.videoFormat
        _uiState.update {
            it.copy(
                currentPositionMs = positionMs,
                bufferedPositionMs = bufferedMs,
                durationMs = durationMs,
                droppedFrames = dropped,
                activeSkipSegment = activeSeg,
                videoWidth = videoFmt?.width?.takeIf { w -> w > 0 } ?: it.videoWidth,
                videoHeight = videoFmt?.height?.takeIf { h -> h > 0 } ?: it.videoHeight,
                videoFrameRate = videoFmt?.frameRate?.takeIf { f -> f > 0f } ?: it.videoFrameRate,
            )
        }
    }

    private fun applyPendingInitialStreamsIfNeeded(tracks: Tracks) {
        if (initialStreamsApplied) return
        val details = currentDetails ?: return
        if (!details.isDirectPlay) {
            initialStreamsApplied = true
            return
        }
        val audioIdx = pendingAudioStreamIndex
        val subIdx = pendingSubtitleStreamIndex
        if (audioIdx == null && subIdx == null) {
            initialStreamsApplied = true
            return
        }
        if (tracks.groups.isEmpty()) return

        val player = _exoPlayer ?: return
        var builder = player.trackSelectionParameters.buildUpon()
        var modified = false

        if (audioIdx != null) {
            tracks.groups.forEach { group ->
                if (group.type == C.TRACK_TYPE_AUDIO) {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        if (group.isTrackSupported(i) && format.id?.toIntOrNull() == audioIdx) {
                            builder = builder
                                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                                .addOverride(TrackSelectionOverride(group.mediaTrackGroup, i))
                            modified = true
                        }
                    }
                }
            }
        }

        if (subIdx != null) {
            if (subIdx == PlaybackDetails.SUBTITLE_OFF_INDEX || subIdx < 0) {
                builder = builder
                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                modified = true
            } else {
                tracks.groups.forEach { group ->
                    if (group.type == C.TRACK_TYPE_TEXT) {
                        for (i in 0 until group.length) {
                            val format = group.getTrackFormat(i)
                            if (group.isTrackSupported(i) && format.id?.toIntOrNull() == subIdx) {
                                builder = builder
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                    .addOverride(TrackSelectionOverride(group.mediaTrackGroup, i))
                                modified = true
                            }
                        }
                    }
                }
            }
        }

        if (modified) {
            player.trackSelectionParameters = builder.build()
        }
        initialStreamsApplied = true
    }

    private fun reportImmediateProgress() {
        if (!reportingStarted) return
        val snapshot = currentSnapshot()
        scope.launch {
            reporter.reportProgressNow(snapshot)
        }
    }

    private fun currentSnapshot(): PlaybackSnapshot {
        val state = _uiState.value
        return PlaybackSnapshot(
            positionMs = state.currentPositionMs,
            isPaused = !state.isPlaying,
            isMuted = false,
        )
    }

    private fun updateTracks(tracks: Tracks) {
        val audio = mutableListOf<MediaTrackInfo>()
        val subtitles = mutableListOf<MediaTrackInfo>()

        tracks.groups.forEachIndexed { groupIndex, group ->
            val trackType = when (group.type) {
                C.TRACK_TYPE_AUDIO -> MediaTrackType.AUDIO
                C.TRACK_TYPE_TEXT -> MediaTrackType.SUBTITLE
                else -> return@forEachIndexed
            }

            for (trackIndex in 0 until group.length) {
                if (!group.isTrackSupported(trackIndex)) continue
                val format = group.getTrackFormat(trackIndex)
                val label = buildTrackLabel(
                    type = trackType,
                    label = format.label,
                    language = format.language,
                    channels = format.channelCount,
                    index = if (trackType == MediaTrackType.AUDIO) audio.size + 1 else subtitles.size + 1,
                )
                val info = MediaTrackInfo(
                    id = "${trackType.name}:$groupIndex:$trackIndex",
                    type = trackType,
                    groupIndex = groupIndex,
                    trackIndex = trackIndex,
                    label = label,
                    language = format.language,
                    mimeType = format.sampleMimeType,
                    isSelected = group.isTrackSelected(trackIndex),
                )
                if (trackType == MediaTrackType.AUDIO) {
                    audio += info
                } else {
                    subtitles += info
                }
            }
        }

        _uiState.update {
            it.copy(
                audioTracks = audio,
                subtitleTracks = subtitles,
            )
        }
    }

    private fun buildTrackLabel(
        type: MediaTrackType,
        label: String?,
        language: String?,
        channels: Int,
        index: Int,
    ): String {
        val parts = buildList {
            when {
                !label.isNullOrBlank() -> add(label)
                !language.isNullOrBlank() -> add(language.uppercase())
                else -> add(if (type == MediaTrackType.AUDIO) "Audio $index" else "Subtitle $index")
            }
            if (type == MediaTrackType.AUDIO && channels > 0) {
                val channelText = when (channels) {
                    1 -> "Mono"
                    2 -> "Stereo"
                    6 -> "5.1"
                    8 -> "7.1"
                    else -> "${channels}ch"
                }
                add(channelText)
            }
        }
        return parts.joinToString(" • ")
    }

    companion object {
        const val SEEK_BACK_MS = 10_000L
        const val SEEK_FORWARD_MS = 30_000L
        const val MAX_SUBTITLE_DELAY_MS = 5_000L
        private const val POSITION_TICK_INTERVAL_MS = 500L
    }
}
