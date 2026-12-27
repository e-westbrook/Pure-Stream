package com.personal.jellyfintv.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personal.jellyfintv.data.model.ChapterMarker
import com.personal.jellyfintv.data.model.PlaybackDetails
import com.personal.jellyfintv.data.model.StreamQuality
import com.personal.jellyfintv.data.repository.JellyfinLibraryRepository
import com.personal.jellyfintv.data.settings.AppSettingsStore
import com.personal.jellyfintv.data.settings.SubtitleBgOption
import com.personal.jellyfintv.data.settings.SubtitleSizeOption
import com.personal.jellyfintv.player.JellyfinPlayerController
import com.personal.jellyfintv.player.MediaTrackInfo
import com.personal.jellyfintv.player.PlayerPlaybackRules
import com.personal.jellyfintv.player.PlayerUiState
import com.personal.jellyfintv.player.VideoResizeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PlayerViewModel(
    itemId: String,
    private val libraryRepository: JellyfinLibraryRepository,
    private val settingsStore: AppSettingsStore,
    initialAudioStreamIndex: Int? = null,
    initialSubtitleStreamIndex: Int? = null,
    startFromBeginning: Boolean = false,
    playerControllerFactory: (CoroutineScope) -> JellyfinPlayerController,
) : ViewModel() {

    val playerController: JellyfinPlayerController = playerControllerFactory(viewModelScope)
    val uiState: StateFlow<PlayerUiState> = playerController.uiState
    val delayedCues = playerController.delayedCues

    private var activeItemId: String = itemId
    private var currentAudioIdx: Int? = initialAudioStreamIndex
    private var currentSubIdx: Int? = initialSubtitleStreamIndex

    private var upNextDismissedForItem: String? = null
    private var autoSkippedIntroForItem: String? = null
    private var autoFallbackAttemptedForItem: String? = null
    private var upNextJob: Job? = null
    private var noticeClearJob: Job? = null

    init {
        playerController.setDirectPlayFallbackHandler { resumePositionMs, reason ->
            if (autoFallbackAttemptedForItem == activeItemId) {
                false
            } else {
                autoFallbackAttemptedForItem = activeItemId
                showNotice("Direct Play failed — switching to HLS (${reason.take(40)})")
                loadItem(
                    quality = StreamQuality.P1080_20M,
                    startPositionMs = resumePositionMs,
                )
                true
            }
        }

        viewModelScope.launch {
            val initialSettings = settingsStore.settingsFlow.first()
            playerController.applyPreferences(initialSettings)
            loadItem(
                quality = initialSettings.defaultQuality,
                startPositionMs = if (startFromBeginning) 0L else null,
            )

            settingsStore.settingsFlow.collect { settings ->
                playerController.applyPreferences(settings)
            }
        }

        viewModelScope.launch {
            uiState.collect { state ->
                handleAutoSkipIntro(state)
                handleUpNextTrigger(state)
            }
        }
    }

    fun loadItem(
        quality: StreamQuality = uiState.value.selectedQuality,
        startPositionMs: Long? = null,
    ) {
        val targetItemId = activeItemId
        viewModelScope.launch {
            val result = libraryRepository.getPlaybackDetails(
                itemId = targetItemId,
                quality = quality,
                startPositionOverrideMs = startPositionMs,
                audioStreamIndex = currentAudioIdx,
                subtitleStreamIndex = currentSubIdx,
            )
            result.onSuccess { details ->
                playerController.load(details)
            }.onFailure { error ->
                playerController.setError(
                    error.message ?: "Unable to resolve playback stream URL.",
                )
            }
        }
    }

    fun selectQuality(quality: StreamQuality) {
        if (quality == uiState.value.selectedQuality) return
        val resumeAt = playerController.currentPositionMs()
        if (quality == StreamQuality.DIRECT_PLAY) {
            autoFallbackAttemptedForItem = activeItemId
        }
        loadItem(quality = quality, startPositionMs = resumeAt)
    }

    fun selectPlaybackSpeed(speed: Float) = playerController.setPlaybackSpeed(speed)
    fun selectResizeMode(mode: VideoResizeMode) = playerController.setResizeMode(mode)
    fun seekTo(positionMs: Long) = playerController.seekTo(positionMs)
    fun jumpToChapter(chapter: ChapterMarker) = playerController.seekTo(chapter.startPositionMs)
    fun toggleStatsOverlay() = playerController.toggleStatsOverlay()
    fun adjustSubtitleDelayMs(deltaMs: Long) = playerController.adjustSubtitleDelayMs(deltaMs)
    fun resetSubtitleDelay() = playerController.resetSubtitleDelay()

    fun setSubtitleSize(size: SubtitleSizeOption) {
        viewModelScope.launch { settingsStore.setSubtitleSize(size) }
    }

    fun setSubtitleBg(bg: SubtitleBgOption) {
        viewModelScope.launch { settingsStore.setSubtitleBg(bg) }
    }

    fun skipSegment() = playerController.skipActiveSegment()

    fun dismissUpNext() {
        upNextJob?.cancel()
        upNextJob = null
        upNextDismissedForItem = uiState.value.currentItemId
        playerController.setUpNextState(visible = false, countdownSec = 0)
    }

    fun playNextNow() {
        val nextEpisode = uiState.value.nextEpisode ?: return
        val currentQuality = uiState.value.selectedQuality
        upNextJob?.cancel()
        upNextJob = null
        playerController.setUpNextState(visible = false, countdownSec = 0)

        viewModelScope.launch {
            playerController.stopAndReport()
            activeItemId = nextEpisode.id
            currentAudioIdx = null
            currentSubIdx = null
            upNextDismissedForItem = null
            autoSkippedIntroForItem = null
            autoFallbackAttemptedForItem = null
            loadItem(quality = currentQuality, startPositionMs = 0L)
        }
    }

    fun getTrickplayTileUrl(tileIndex: Int): String? {
        val state = uiState.value
        val tp = state.trickplay ?: return null
        if (state.currentItemId.isBlank()) return null
        return libraryRepository.getTrickplayTileUrl(
            itemId = state.currentItemId,
            trickplay = tp,
            tileIndex = tileIndex,
        )
    }

    fun togglePlayPause() = playerController.togglePlayPause()
    fun play() = playerController.play()
    fun pause() = playerController.pause()
    fun seekBackward() = playerController.seekBy(-JellyfinPlayerController.SEEK_BACK_MS)
    fun seekForward() = playerController.seekBy(JellyfinPlayerController.SEEK_FORWARD_MS)
    fun selectAudioTrack(track: MediaTrackInfo) = playerController.selectAudioTrack(track)
    fun selectSubtitleTrack(track: MediaTrackInfo?) {
        currentSubIdx = if (track == null) PlaybackDetails.SUBTITLE_OFF_INDEX else null
        playerController.selectSubtitleTrack(track)
    }

    private fun showNotice(message: String) {
        noticeClearJob?.cancel()
        playerController.setStatusNotice(message)
        noticeClearJob = viewModelScope.launch {
            delay(4_500L)
            playerController.setStatusNotice(null)
        }
    }

    private fun handleAutoSkipIntro(state: PlayerUiState) {
        if (PlayerPlaybackRules.shouldAutoSkipIntro(state, autoSkippedIntroForItem)) {
            autoSkippedIntroForItem = state.currentItemId
            playerController.skipActiveSegment()
        }
    }

    private fun handleUpNextTrigger(state: PlayerUiState) {
        if (!PlayerPlaybackRules.canShowUpNext(state, upNextDismissedForItem)) {
            if (upNextJob != null) {
                upNextJob?.cancel()
                upNextJob = null
                playerController.setUpNextState(visible = false, countdownSec = 0)
            }
            return
        }

        if (PlayerPlaybackRules.shouldTriggerUpNext(state, upNextDismissedForItem)) {
            if (upNextJob == null) {
                val triggeredItemId = state.currentItemId
                upNextJob = viewModelScope.launch {
                    for (remainingSec in PlayerPlaybackRules.UP_NEXT_COUNTDOWN_SECONDS downTo 1) {
                        playerController.setUpNextState(visible = true, countdownSec = remainingSec)
                        delay(1_000L)
                        while (!uiState.value.isPlaying && !uiState.value.isEnded) {
                            delay(250L)
                        }
                        if (uiState.value.currentItemId != triggeredItemId) return@launch
                    }
                    playNextNow()
                }
            }
        } else if (upNextJob != null && PlayerPlaybackRules.shouldCancelUpNext(state)) {
            upNextJob?.cancel()
            upNextJob = null
            playerController.setUpNextState(visible = false, countdownSec = 0)
        }
    }

    override fun onCleared() {
        upNextJob?.cancel()
        noticeClearJob?.cancel()
        playerController.release()
        super.onCleared()
    }

    companion object {
        fun factory(
            itemId: String,
            libraryRepository: JellyfinLibraryRepository,
            settingsStore: AppSettingsStore,
            initialAudioStreamIndex: Int? = null,
            initialSubtitleStreamIndex: Int? = null,
            startFromBeginning: Boolean = false,
            playerControllerFactory: (CoroutineScope) -> JellyfinPlayerController,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PlayerViewModel(
                    itemId = itemId,
                    libraryRepository = libraryRepository,
                    settingsStore = settingsStore,
                    initialAudioStreamIndex = initialAudioStreamIndex,
                    initialSubtitleStreamIndex = initialSubtitleStreamIndex,
                    startFromBeginning = startFromBeginning,
                    playerControllerFactory = playerControllerFactory,
                ) as T
        }
    }
}
