package com.personal.jellyfintv.data.model

enum class MediaItemType {
    MOVIE,
    SERIES,
    SEASON,
    EPISODE,
    COLLECTION,
    OTHER,
}

enum class MediaImageType {
    PRIMARY,
    BACKDROP,
    THUMB,
    LOGO,
}

data class PageResult<T>(
    val items: List<T>,
    val totalCount: Int,
)

data class LibraryView(
    val id: String,
    val name: String,
    val collectionType: String?,
    val imageUrl: String?,
    val backdropUrl: String?,
)

data class MediaPerson(
    val id: String,
    val name: String,
    val role: String?,
    val imageUrl: String?,
)

data class PersonDetail(
    val id: String,
    val name: String,
    val overview: String?,
    val imageUrl: String?,
    val items: List<MediaItem>,
)

data class MediaStreamOption(
    val index: Int,
    val label: String,
    val language: String?,
    val isDefault: Boolean,
)

data class ExternalSubtitleTrack(
    val index: Int,
    val url: String,
    val language: String?,
    val label: String,
    val mimeType: String,
    val isDefault: Boolean,
    val isForced: Boolean,
)

data class ChapterMarker(
    val name: String,
    val startPositionMs: Long,
)

data class TrickplayMetadata(
    val width: Int,
    val height: Int,
    val tileWidth: Int,
    val tileHeight: Int,
    val thumbnailCount: Int,
    val intervalMs: Int,
    val mediaSourceId: String?,
    val resolutionWidth: Int,
) {
    val thumbnailsPerTile: Int get() = (tileWidth * tileHeight).coerceAtLeast(1)

    fun tileIndexForPosition(positionMs: Long): Int {
        if (intervalMs <= 0 || thumbnailCount <= 0) return 0
        val thumbIndex = (positionMs / intervalMs).toInt().coerceIn(0, thumbnailCount - 1)
        return thumbIndex / thumbnailsPerTile
    }

    fun columnForPosition(positionMs: Long): Int {
        if (intervalMs <= 0 || thumbnailCount <= 0 || tileWidth <= 0) return 0
        val thumbIndex = (positionMs / intervalMs).toInt().coerceIn(0, thumbnailCount - 1)
        return (thumbIndex % thumbnailsPerTile) % tileWidth
    }

    fun rowForPosition(positionMs: Long): Int {
        if (intervalMs <= 0 || thumbnailCount <= 0 || tileWidth <= 0) return 0
        val thumbIndex = (positionMs / intervalMs).toInt().coerceIn(0, thumbnailCount - 1)
        return (thumbIndex % thumbnailsPerTile) / tileWidth
    }
}

enum class SkipSegmentType(val buttonLabel: String) {
    INTRO("Skip Intro"),
    OUTRO("Skip Credits"),
    RECAP("Skip Recap"),
    PREVIEW("Skip Preview"),
    COMMERCIAL("Skip Ad"),
}

data class MediaSegment(
    val type: SkipSegmentType,
    val startPositionMs: Long,
    val endPositionMs: Long,
)

data class SearchResults(
    val movies: List<MediaItem> = emptyList(),
    val series: List<MediaItem> = emptyList(),
    val episodes: List<MediaItem> = emptyList(),
    val people: List<MediaPerson> = emptyList(),
) {
    val isEmpty: Boolean
        get() = movies.isEmpty() && series.isEmpty() && episodes.isEmpty() && people.isEmpty()
}

data class MediaItem(
    val id: String,
    val title: String,
    val type: MediaItemType,
    val overview: String?,
    val year: Int?,
    val imageUrl: String?,
    val backdropUrl: String?,
    val runTimeMs: Long,
    val resumePositionMs: Long,
    val isPlayed: Boolean,
    val isFavorite: Boolean = false,
    val seriesId: String? = null,
    val seriesName: String? = null,
    val seasonIndex: Int? = null,
    val episodeIndex: Int? = null,
    val logoUrl: String? = null,
    val officialRating: String? = null,
    val communityRating: Float? = null,
    val genres: List<String> = emptyList(),
    val tagline: String? = null,
    val cast: List<MediaPerson> = emptyList(),
    val localTrailerCount: Int = 0,
    val specialFeatureCount: Int = 0,
    val technicalBadges: List<String> = emptyList(),
    val audioStreams: List<MediaStreamOption> = emptyList(),
    val subtitleStreams: List<MediaStreamOption> = emptyList(),
    val childCount: Int? = null,
) {
    val primaryQualityBadge: String?
        get() = when {
            "4K" in technicalBadges -> "4K"
            "Dolby Vision" in technicalBadges -> "DV"
            "HDR10+" in technicalBadges -> "HDR10+"
            "HDR" in technicalBadges -> "HDR"
            else -> null
        }

    val displaySubtitle: String?
        get() = when (type) {
            MediaItemType.EPISODE -> buildList {
                if (!seriesName.isNullOrBlank()) add(seriesName)
                if (seasonIndex != null && episodeIndex != null) {
                    add("S${seasonIndex} E${episodeIndex}")
                } else if (episodeIndex != null) {
                    add("E$episodeIndex")
                }
            }.joinToString(" • ").ifBlank { null }

            MediaItemType.COLLECTION -> when (val count = childCount) {
                null -> "Collection"
                1 -> "1 title"
                else -> "$count titles"
            }
            else -> year?.toString()
        }

    val resumeFraction: Float?
        get() = if (runTimeMs > 0L && resumePositionMs > 0L) {
            (resumePositionMs.toFloat() / runTimeMs.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }

    val remainingMinutes: Int?
        get() = if (runTimeMs > resumePositionMs && resumePositionMs > 0L) {
            ((runTimeMs - resumePositionMs) / 60_000L).toInt().coerceAtLeast(1)
        } else {
            null
        }

    val runTimeMinutes: Int?
        get() = if (runTimeMs > 0L) (runTimeMs / 60_000L).toInt().coerceAtLeast(1) else null
}

data class MediaSeason(
    val id: String,
    val seriesId: String,
    val name: String,
    val seasonNumber: Int?,
    val imageUrl: String?,
)

enum class StreamQuality(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String,
    val videoBitRate: Int?,
    val audioBitRate: Int?,
    val maxWidth: Int?,
    val maxHeight: Int?,
) {
    DIRECT_PLAY(
        id = "direct",
        label = "Direct Play (Original)",
        shortLabel = "Direct Play",
        description = "Original quality • No transcoding",
        videoBitRate = null,
        audioBitRate = null,
        maxWidth = null,
        maxHeight = null,
    ),
    P1080_20M(
        id = "1080p_20",
        label = "1080p • 20 Mbps",
        shortLabel = "1080p 20M",
        description = "High bitrate HLS transcode",
        videoBitRate = 20_000_000,
        audioBitRate = 384_000,
        maxWidth = 1920,
        maxHeight = 1080,
    ),
    P1080_10M(
        id = "1080p_10",
        label = "1080p • 10 Mbps",
        shortLabel = "1080p 10M",
        description = "Balanced HD HLS transcode",
        videoBitRate = 10_000_000,
        audioBitRate = 256_000,
        maxWidth = 1920,
        maxHeight = 1080,
    ),
    P720_6M(
        id = "720p_6",
        label = "720p • 6 Mbps",
        shortLabel = "720p 6M",
        description = "Smooth on slower Wi-Fi",
        videoBitRate = 6_000_000,
        audioBitRate = 192_000,
        maxWidth = 1280,
        maxHeight = 720,
    ),
    P720_4M(
        id = "720p_4",
        label = "720p • 4 Mbps",
        shortLabel = "720p 4M",
        description = "Data saver HD",
        videoBitRate = 4_000_000,
        audioBitRate = 192_000,
        maxWidth = 1280,
        maxHeight = 720,
    ),
    P480_1_5M(
        id = "480p_1_5",
        label = "480p • 1.5 Mbps",
        shortLabel = "480p 1.5M",
        description = "Low bandwidth stream",
        videoBitRate = 1_500_000,
        audioBitRate = 128_000,
        maxWidth = 854,
        maxHeight = 480,
    ),
}

data class PlaybackDetails(
    val itemId: String,
    val title: String,
    val subtitle: String?,
    val streamUrl: String,
    val mediaSourceId: String?,
    val playSessionId: String,
    val resumePositionMs: Long,
    val durationMs: Long,
    val isDirectPlay: Boolean,
    val isHls: Boolean = false,
    val quality: StreamQuality = StreamQuality.DIRECT_PLAY,
    val container: String?,
    val httpHeaders: Map<String, String>,
    val chapters: List<ChapterMarker> = emptyList(),
    val trickplay: TrickplayMetadata? = null,
    val segments: List<MediaSegment> = emptyList(),
    val nextEpisode: MediaItem? = null,
    val initialAudioStreamIndex: Int? = null,
    val initialSubtitleStreamIndex: Int? = null,
    val videoCodec: String? = null,
    val audioCodec: String? = null,
    val videoWidth: Int? = null,
    val videoHeight: Int? = null,
    val videoFrameRate: Float? = null,
    val videoBitRate: Int? = null,
    val transcodeReason: String? = null,
    val externalSubtitles: List<ExternalSubtitleTrack> = emptyList(),
) {
    companion object {
        const val SUBTITLE_OFF_INDEX = -2
    }
}

object JellyfinTicks {
    const val TICKS_PER_MILLISECOND = 10_000L

    fun ticksToMs(ticks: Long?): Long =
        if (ticks == null || ticks <= 0L) 0L else ticks / TICKS_PER_MILLISECOND

    fun msToTicks(ms: Long): Long =
        ms.coerceAtLeast(0L) * TICKS_PER_MILLISECOND
}
