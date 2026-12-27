package com.personal.jellyfintv.player

import com.personal.jellyfintv.data.model.ChapterMarker
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaSegment
import com.personal.jellyfintv.data.model.StreamQuality
import com.personal.jellyfintv.data.model.TrickplayMetadata
import com.personal.jellyfintv.data.settings.SubtitleBgOption
import com.personal.jellyfintv.data.settings.SubtitleSizeOption

enum class MediaTrackType {
    AUDIO,
    SUBTITLE,
}

enum class VideoResizeMode(val label: String) {
    FIT("Fit"),
    ZOOM("Zoom (Fill)"),
    STRETCH("Stretch"),
}

data class MediaTrackInfo(
    val id: String,
    val type: MediaTrackType,
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val mimeType: String?,
    val isSelected: Boolean,
)

data class PlayerUiState(
    val isLoading: Boolean = true,
    val currentItemId: String = "",
    val title: String = "",
    val subtitle: String? = null,
    val container: String? = null,
    val isDirectPlay: Boolean = true,
    val isHls: Boolean = false,
    val selectedQuality: StreamQuality = StreamQuality.DIRECT_PLAY,
    val playbackSpeed: Float = 1.0f,
    val resizeMode: VideoResizeMode = VideoResizeMode.FIT,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val currentPositionMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val audioTracks: List<MediaTrackInfo> = emptyList(),
    val subtitleTracks: List<MediaTrackInfo> = emptyList(),
    val httpHeaders: Map<String, String> = emptyMap(),
    val chapters: List<ChapterMarker> = emptyList(),
    val trickplay: TrickplayMetadata? = null,
    val segments: List<MediaSegment> = emptyList(),
    val nextEpisode: MediaItem? = null,
    val activeSkipSegment: MediaSegment? = null,
    val showUpNextCard: Boolean = false,
    val upNextCountdownSec: Int = 0,
    val subtitleSize: SubtitleSizeOption = SubtitleSizeOption.NORMAL,
    val subtitleBg: SubtitleBgOption = SubtitleBgOption.TRANSLUCENT,
    val subtitleDelayMs: Long = 0L,
    val autoPlayNext: Boolean = true,
    val autoSkipIntro: Boolean = false,
    val matchFrameRate: Boolean = true,
    val showStatsOverlay: Boolean = false,
    val videoCodec: String? = null,
    val audioCodec: String? = null,
    val videoWidth: Int? = null,
    val videoHeight: Int? = null,
    val videoFrameRate: Float? = null,
    val videoBitRate: Int? = null,
    val transcodeReason: String? = null,
    val droppedFrames: Int = 0,
    val statusNotice: String? = null,
    val errorMessage: String? = null,
)
