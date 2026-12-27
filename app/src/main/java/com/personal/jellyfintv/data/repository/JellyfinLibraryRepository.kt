package com.personal.jellyfintv.data.repository

import com.personal.jellyfintv.data.auth.JellyfinClientManager
import com.personal.jellyfintv.data.auth.SessionStore
import com.personal.jellyfintv.data.model.ChapterMarker
import com.personal.jellyfintv.data.model.ExternalSubtitleTrack
import com.personal.jellyfintv.data.model.JellyfinTicks
import com.personal.jellyfintv.data.model.LibraryView
import com.personal.jellyfintv.data.model.MediaImageType
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaItemType
import com.personal.jellyfintv.data.model.MediaPerson
import com.personal.jellyfintv.data.model.MediaSeason
import com.personal.jellyfintv.data.model.MediaSegment
import com.personal.jellyfintv.data.model.MediaStreamOption
import com.personal.jellyfintv.data.model.PageResult
import com.personal.jellyfintv.data.model.PersonDetail
import com.personal.jellyfintv.data.model.PlaybackDetails
import com.personal.jellyfintv.data.model.SearchResults
import com.personal.jellyfintv.data.model.SkipSegmentType
import com.personal.jellyfintv.data.model.StreamQuality
import com.personal.jellyfintv.data.model.TrickplayMetadata
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.exception.InvalidStatusException
import org.jellyfin.sdk.api.client.extensions.dynamicHlsApi
import org.jellyfin.sdk.api.client.extensions.imageApi
import org.jellyfin.sdk.api.client.extensions.itemsApi
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.api.client.extensions.mediaSegmentsApi
import org.jellyfin.sdk.api.client.extensions.personsApi
import org.jellyfin.sdk.api.client.extensions.playStateApi
import org.jellyfin.sdk.api.client.extensions.trickplayApi
import org.jellyfin.sdk.api.client.extensions.tvShowsApi
import org.jellyfin.sdk.api.client.extensions.userLibraryApi
import org.jellyfin.sdk.api.client.extensions.userViewsApi
import org.jellyfin.sdk.api.client.extensions.videosApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.CollectionType
import org.jellyfin.sdk.model.api.ImageFormat
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.ItemFilter
import org.jellyfin.sdk.model.api.ItemSortBy
import org.jellyfin.sdk.model.api.MediaSegmentType
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.MediaType
import org.jellyfin.sdk.model.api.SortOrder
import org.jellyfin.sdk.model.api.VideoRange
import org.jellyfin.sdk.model.api.VideoRangeType

interface JellyfinLibraryRepository {
    suspend fun getUserViews(): Result<List<LibraryView>>
    suspend fun getContinueWatching(limit: Int = 20): Result<List<MediaItem>>
    suspend fun getLatestItems(
        libraryId: String,
        collectionType: String? = null,
        limit: Int = 15,
    ): Result<List<MediaItem>>

    suspend fun getLibraryItems(
        libraryId: String,
        collectionType: String? = null,
    ): Result<List<MediaItem>>

    suspend fun getLibraryItemsPaged(
        libraryId: String,
        collectionType: String? = null,
        startIndex: Int = 0,
        limit: Int = 60,
    ): Result<PageResult<MediaItem>>

    suspend fun getGlobalNextUp(limit: Int = 16): Result<List<MediaItem>>
    suspend fun getFavorites(limit: Int = 20): Result<List<MediaItem>>
    suspend fun getCollections(limit: Int = 20): Result<List<MediaItem>>
    suspend fun getCollectionItems(collectionId: String): Result<List<MediaItem>>

    suspend fun getSeasons(seriesId: String): Result<List<MediaSeason>>
    suspend fun getEpisodes(
        seriesId: String,
        seasonId: String,
    ): Result<List<MediaItem>>

    suspend fun getNextUpEpisode(seriesId: String): Result<MediaItem?>
    suspend fun getItemDetails(itemId: String): Result<MediaItem>
    suspend fun getSpecialFeatures(itemId: String): Result<List<MediaItem>>
    suspend fun getLocalTrailers(itemId: String): Result<List<MediaItem>>
    suspend fun getSimilarItems(itemId: String, limit: Int = 12): Result<List<MediaItem>>
    suspend fun getPersonDetails(personId: String): Result<PersonDetail>
    suspend fun search(query: String, limit: Int = 24): Result<SearchResults>
    suspend fun setFavorite(itemId: String, favorite: Boolean): Result<Boolean>
    suspend fun setPlayed(itemId: String, played: Boolean): Result<Boolean>

    suspend fun getDirectPlayDetails(itemId: String): Result<PlaybackDetails>
    suspend fun getPlaybackDetails(
        itemId: String,
        quality: StreamQuality = StreamQuality.DIRECT_PLAY,
        startPositionOverrideMs: Long? = null,
        audioStreamIndex: Int? = null,
        subtitleStreamIndex: Int? = null,
    ): Result<PlaybackDetails>

    fun getTrickplayTileUrl(
        itemId: String,
        trickplay: TrickplayMetadata,
        tileIndex: Int,
    ): String?

    fun getImageUrl(
        itemId: String,
        imageType: MediaImageType = MediaImageType.PRIMARY,
        maxWidth: Int = 480,
        maxHeight: Int? = null,
        tag: String? = null,
    ): String?
}

class DefaultJellyfinLibraryRepository(
    private val clientManager: JellyfinClientManager,
    private val sessionStore: SessionStore,
    private val onUnauthorized: (() -> Unit)? = null,
) : JellyfinLibraryRepository {

    override suspend fun getUserViews(): Result<List<LibraryView>> = withContext(Dispatchers.IO) {
        runCatchingNonCancel {
            val userId = requireUserId()
            val items = clientManager.apiClient.userViewsApi.getUserViews(
                userId = userId,
            ).content.items

            items.filter { view ->
                view.collectionType in SUPPORTED_COLLECTION_TYPES || view.collectionType == null
            }.map { dto ->
                LibraryView(
                    id = dto.id.toString(),
                    name = dto.name ?: "Library",
                    collectionType = dto.collectionType?.serialName,
                    imageUrl = buildImageUrl(dto, ImageType.PRIMARY, maxWidth = 720),
                    backdropUrl = buildBackdropUrl(dto, maxWidth = 1280),
                )
            }
        }
    }

    override suspend fun getContinueWatching(limit: Int): Result<List<MediaItem>> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                clientManager.apiClient.itemsApi.getResumeItems(
                    userId = userId,
                    limit = limit,
                    mediaTypes = listOf(MediaType.VIDEO),
                    fields = ITEM_LIST_FIELDS,
                    enableUserData = true,
                    enableImages = true,
                ).content.items.map { it.toMediaItem() }
            }
        }

    override suspend fun getLatestItems(
        libraryId: String,
        collectionType: String?,
        limit: Int,
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        runCatchingNonCancel {
            val userId = requireUserId()
            val parentUuid = UUID.fromString(libraryId)
            val includeTypes = resolveIncludeTypes(collectionType)

            clientManager.apiClient.itemsApi.getItems(
                userId = userId,
                parentId = parentUuid,
                recursive = true,
                includeItemTypes = includeTypes,
                sortBy = listOf(ItemSortBy.DATE_CREATED),
                sortOrder = listOf(SortOrder.DESCENDING),
                limit = limit,
                fields = ITEM_LIST_FIELDS,
                enableUserData = true,
                enableImages = true,
            ).content.items.map { it.toMediaItem() }
        }
    }

    override suspend fun getLibraryItems(
        libraryId: String,
        collectionType: String?,
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        runCatchingNonCancel {
            val userId = requireUserId()
            val parentUuid = UUID.fromString(libraryId)
            val includeTypes = resolveIncludeTypes(collectionType)

            clientManager.apiClient.itemsApi.getItems(
                userId = userId,
                parentId = parentUuid,
                recursive = true,
                includeItemTypes = includeTypes,
                sortBy = listOf(ItemSortBy.SORT_NAME),
                sortOrder = listOf(SortOrder.ASCENDING),
                fields = ITEM_LIST_FIELDS,
                enableUserData = true,
                enableImages = true,
            ).content.items.map { it.toMediaItem() }
        }
    }

    override suspend fun getLibraryItemsPaged(
        libraryId: String,
        collectionType: String?,
        startIndex: Int,
        limit: Int,
    ): Result<PageResult<MediaItem>> = withContext(Dispatchers.IO) {
        runCatchingNonCancel {
            val userId = requireUserId()
            val parentUuid = UUID.fromString(libraryId)
            val includeTypes = resolveIncludeTypes(collectionType)

            val response = clientManager.apiClient.itemsApi.getItems(
                userId = userId,
                parentId = parentUuid,
                recursive = true,
                includeItemTypes = includeTypes,
                startIndex = startIndex,
                limit = limit,
                sortBy = listOf(ItemSortBy.SORT_NAME),
                sortOrder = listOf(SortOrder.ASCENDING),
                fields = ITEM_LIST_FIELDS,
                enableUserData = true,
                enableImages = true,
            ).content
            PageResult(
                items = response.items.map { it.toMediaItem() },
                totalCount = response.totalRecordCount,
            )
        }
    }

    override suspend fun getGlobalNextUp(limit: Int): Result<List<MediaItem>> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                clientManager.apiClient.tvShowsApi.getNextUp(
                    userId = userId,
                    limit = limit,
                    fields = ITEM_LIST_FIELDS,
                    enableImages = true,
                    enableUserData = true,
                ).content.items.map { it.toMediaItem() }
            }
        }

    override suspend fun getFavorites(limit: Int): Result<List<MediaItem>> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                clientManager.apiClient.itemsApi.getItems(
                    userId = userId,
                    recursive = true,
                    filters = listOf(ItemFilter.IS_FAVORITE),
                    includeItemTypes = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES),
                    limit = limit,
                    sortBy = listOf(ItemSortBy.SORT_NAME),
                    sortOrder = listOf(SortOrder.ASCENDING),
                    fields = ITEM_LIST_FIELDS,
                    enableImages = true,
                    enableUserData = true,
                ).content.items.map { it.toMediaItem() }
            }
        }

    override suspend fun getCollections(limit: Int): Result<List<MediaItem>> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                clientManager.apiClient.itemsApi.getItems(
                    userId = userId,
                    recursive = true,
                    includeItemTypes = listOf(BaseItemKind.BOX_SET),
                    limit = limit,
                    sortBy = listOf(ItemSortBy.SORT_NAME),
                    sortOrder = listOf(SortOrder.ASCENDING),
                    fields = ITEM_LIST_FIELDS,
                    enableImages = true,
                    enableUserData = true,
                ).content.items.map { it.toMediaItem() }
            }
        }

    override suspend fun getCollectionItems(collectionId: String): Result<List<MediaItem>> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                clientManager.apiClient.itemsApi.getItems(
                    userId = userId,
                    parentId = UUID.fromString(collectionId),
                    sortBy = listOf(ItemSortBy.PRODUCTION_YEAR, ItemSortBy.SORT_NAME),
                    sortOrder = listOf(SortOrder.ASCENDING),
                    fields = ITEM_LIST_FIELDS,
                    enableImages = true,
                    enableUserData = true,
                ).content.items.map { it.toMediaItem() }
            }
        }

    override suspend fun getSeasons(seriesId: String): Result<List<MediaSeason>> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                val seriesUuid = UUID.fromString(seriesId)
                clientManager.apiClient.tvShowsApi.getSeasons(
                    seriesId = seriesUuid,
                    userId = userId,
                    fields = listOf(ItemFields.OVERVIEW),
                    enableImages = true,
                    enableUserData = true,
                ).content.items.map { dto ->
                    MediaSeason(
                        id = dto.id.toString(),
                        seriesId = seriesId,
                        name = dto.name ?: dto.indexNumber?.let { "Season $it" } ?: "Season",
                        seasonNumber = dto.indexNumber,
                        imageUrl = buildImageUrl(dto, ImageType.PRIMARY, maxWidth = 400),
                    )
                }
            }
        }

    override suspend fun getEpisodes(
        seriesId: String,
        seasonId: String,
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        runCatchingNonCancel {
            val userId = requireUserId()
            val seriesUuid = UUID.fromString(seriesId)
            val seasonUuid = UUID.fromString(seasonId)
            clientManager.apiClient.tvShowsApi.getEpisodes(
                seriesId = seriesUuid,
                userId = userId,
                seasonId = seasonUuid,
                fields = EPISODE_FIELDS,
                enableImages = true,
                enableUserData = true,
            ).content.items.map { it.toMediaItem() }
        }
    }

    override suspend fun getNextUpEpisode(seriesId: String): Result<MediaItem?> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                val seriesUuid = UUID.fromString(seriesId)
                clientManager.apiClient.tvShowsApi.getNextUp(
                    userId = userId,
                    seriesId = seriesUuid,
                    limit = 1,
                    fields = EPISODE_FIELDS,
                    enableImages = true,
                    enableUserData = true,
                    enableResumable = true,
                ).content.items.firstOrNull()?.toMediaItem()
            }
        }

    override suspend fun getItemDetails(itemId: String): Result<MediaItem> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                val itemUuid = UUID.fromString(itemId)
                clientManager.apiClient.userLibraryApi.getItem(
                    itemId = itemUuid,
                    userId = userId,
                ).content.toMediaItem()
            }
        }

    override suspend fun getSpecialFeatures(itemId: String): Result<List<MediaItem>> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                val itemUuid = UUID.fromString(itemId)
                clientManager.apiClient.userLibraryApi.getSpecialFeatures(
                    itemId = itemUuid,
                    userId = userId,
                ).content.map { it.toExtraMediaItem() }
            }
        }

    override suspend fun getLocalTrailers(itemId: String): Result<List<MediaItem>> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                val itemUuid = UUID.fromString(itemId)
                clientManager.apiClient.userLibraryApi.getLocalTrailers(
                    itemId = itemUuid,
                    userId = userId,
                ).content.map { it.toExtraMediaItem() }
            }
        }

    override suspend fun getSimilarItems(itemId: String, limit: Int): Result<List<MediaItem>> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                val itemUuid = UUID.fromString(itemId)
                clientManager.apiClient.libraryApi.getSimilarItems(
                    itemId = itemUuid,
                    userId = userId,
                    limit = limit,
                    fields = ITEM_LIST_FIELDS,
                ).content.items.map { it.toMediaItem() }
            }
        }

    override suspend fun getPersonDetails(personId: String): Result<PersonDetail> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                val personUuid = UUID.fromString(personId)
                val personDto = clientManager.apiClient.userLibraryApi.getItem(
                    itemId = personUuid,
                    userId = userId,
                ).content
                val filmography = clientManager.apiClient.itemsApi.getItems(
                    userId = userId,
                    personIds = listOf(personUuid),
                    recursive = true,
                    includeItemTypes = listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES),
                    sortBy = listOf(ItemSortBy.PRODUCTION_YEAR, ItemSortBy.SORT_NAME),
                    sortOrder = listOf(SortOrder.DESCENDING, SortOrder.ASCENDING),
                    fields = ITEM_LIST_FIELDS,
                    enableUserData = true,
                    enableImages = true,
                ).content.items.map { it.toMediaItem() }

                PersonDetail(
                    id = personDto.id.toString(),
                    name = personDto.name ?: "Unknown",
                    overview = personDto.overview,
                    imageUrl = buildImageUrl(personDto, ImageType.PRIMARY, maxWidth = 480),
                    items = filmography,
                )
            }
        }

    override suspend fun search(query: String, limit: Int): Result<SearchResults> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val trimmed = query.trim()
                if (trimmed.isEmpty()) return@runCatchingNonCancel SearchResults()
                val userId = requireUserId()

                val items = clientManager.apiClient.itemsApi.getItems(
                    userId = userId,
                    searchTerm = trimmed,
                    recursive = true,
                    includeItemTypes = listOf(
                        BaseItemKind.MOVIE,
                        BaseItemKind.SERIES,
                        BaseItemKind.EPISODE,
                    ),
                    limit = limit,
                    fields = ITEM_LIST_FIELDS,
                    enableUserData = true,
                    enableImages = true,
                ).content.items.map { it.toMediaItem() }

                val people = runCatching {
                    clientManager.apiClient.personsApi.getPersons(
                        searchTerm = trimmed,
                        limit = 12,
                        enableImages = true,
                    ).content.items.map { dto ->
                        MediaPerson(
                            id = dto.id.toString(),
                            name = dto.name.orEmpty(),
                            role = null,
                            imageUrl = buildImageUrl(dto, ImageType.PRIMARY, maxWidth = 240),
                        )
                    }
                }.getOrDefault(emptyList())

                SearchResults(
                    movies = items.filter { it.type == MediaItemType.MOVIE },
                    series = items.filter { it.type == MediaItemType.SERIES },
                    episodes = items.filter { it.type == MediaItemType.EPISODE },
                    people = people,
                )
            }
        }

    override suspend fun setFavorite(itemId: String, favorite: Boolean): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                val itemUuid = UUID.fromString(itemId)
                val updated = if (favorite) {
                    clientManager.apiClient.userLibraryApi.markFavoriteItem(
                        itemId = itemUuid,
                        userId = userId,
                    ).content
                } else {
                    clientManager.apiClient.userLibraryApi.unmarkFavoriteItem(
                        itemId = itemUuid,
                        userId = userId,
                    ).content
                }
                updated.isFavorite
            }
        }

    override suspend fun setPlayed(itemId: String, played: Boolean): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatchingNonCancel {
                val userId = requireUserId()
                val itemUuid = UUID.fromString(itemId)
                val updated = if (played) {
                    clientManager.apiClient.playStateApi.markPlayedItem(
                        itemId = itemUuid,
                        userId = userId,
                    ).content
                } else {
                    clientManager.apiClient.playStateApi.markUnplayedItem(
                        itemId = itemUuid,
                        userId = userId,
                    ).content
                }
                updated.played
            }
        }

    override suspend fun getDirectPlayDetails(itemId: String): Result<PlaybackDetails> =
        getPlaybackDetails(itemId = itemId, quality = StreamQuality.DIRECT_PLAY)

    override suspend fun getPlaybackDetails(
        itemId: String,
        quality: StreamQuality,
        startPositionOverrideMs: Long?,
        audioStreamIndex: Int?,
        subtitleStreamIndex: Int?,
    ): Result<PlaybackDetails> = withContext(Dispatchers.IO) {
        runCatchingNonCancel {
            val userId = requireUserId()
            val itemUuid = UUID.fromString(itemId)
            val dto = clientManager.apiClient.userLibraryApi.getItem(
                itemId = itemUuid,
                userId = userId,
            ).content

            val primarySource = dto.mediaSources?.firstOrNull()
            val mediaSourceId = primarySource?.id ?: dto.id.toString()
            val container = primarySource?.container ?: dto.container
            val etag = primarySource?.eTag ?: dto.etag
            val durationMs = JellyfinTicks.ticksToMs(
                primarySource?.runTimeTicks ?: dto.runTimeTicks,
            )
            val resumePositionMs = startPositionOverrideMs
                ?: JellyfinTicks.ticksToMs(dto.userData?.playbackPositionTicks)
            val playSessionId = UUID.randomUUID().toString()
            val deviceId = clientManager.apiClient.deviceInfo.id

            val serverRefusesDirectPlay = primarySource?.supportsDirectPlay == false
            val requestedTranscode = quality != StreamQuality.DIRECT_PLAY
            val isTranscode = requestedTranscode || serverRefusesDirectPlay
            val effectiveQuality = if (requestedTranscode) {
                quality
            } else if (serverRefusesDirectPlay) {
                StreamQuality.P1080_20M
            } else {
                StreamQuality.DIRECT_PLAY
            }
            val effectiveSubtitleIdx = subtitleStreamIndex?.takeIf { it >= 0 }

            val streamUrl = if (isTranscode) {
                clientManager.apiClient.dynamicHlsApi.getMasterHlsVideoPlaylistUrl(
                    itemId = itemUuid,
                    static = false,
                    tag = etag,
                    playSessionId = playSessionId,
                    segmentContainer = "ts",
                    mediaSourceId = mediaSourceId,
                    deviceId = deviceId,
                    videoCodec = "h264",
                    audioCodec = "aac",
                    maxAudioChannels = 6,
                    videoBitRate = effectiveQuality.videoBitRate,
                    audioBitRate = effectiveQuality.audioBitRate,
                    maxWidth = effectiveQuality.maxWidth,
                    maxHeight = effectiveQuality.maxHeight,
                    audioStreamIndex = audioStreamIndex,
                    subtitleStreamIndex = effectiveSubtitleIdx,
                    enableAdaptiveBitrateStreaming = false,
                )
            } else {
                clientManager.apiClient.videosApi.getVideoStreamUrl(
                    itemId = itemUuid,
                    container = container,
                    static = true,
                    tag = etag,
                    playSessionId = playSessionId,
                    mediaSourceId = mediaSourceId,
                    deviceId = deviceId,
                )
            }

            val allStreams = primarySource?.mediaStreams ?: dto.mediaStreams.orEmpty()
            val primaryVideo = allStreams.firstOrNull { it.type == MediaStreamType.VIDEO }
            val primaryAudio = allStreams.firstOrNull {
                it.type == MediaStreamType.AUDIO &&
                    (audioStreamIndex == null || it.index == audioStreamIndex)
            } ?: allStreams.firstOrNull { it.type == MediaStreamType.AUDIO }

            val baseUrl = clientManager.apiClient.baseUrl?.trimEnd('/')
            val externalSubtitles = if (!isTranscode && !baseUrl.isNullOrBlank()) {
                allStreams.filter { it.type == MediaStreamType.SUBTITLE && it.isExternal }
                    .mapNotNull { sub ->
                        val codec = sub.codec?.lowercase().orEmpty()
                        val (ext, mimeType) = when {
                            codec.contains("srt") || codec == "subrip" -> "srt" to "application/x-subrip"
                            codec.contains("vtt") -> "vtt" to "text/vtt"
                            codec.contains("ass") || codec.contains("ssa") -> "ass" to "text/x-ssa"
                            else -> return@mapNotNull null
                        }
                        val tokenQuery = clientManager.apiClient.accessToken
                            ?.takeIf { it.isNotBlank() }
                            ?.let { "?api_key=$it" }
                            .orEmpty()
                        ExternalSubtitleTrack(
                            index = sub.index,
                            url = "$baseUrl/Videos/$itemUuid/$mediaSourceId/Subtitles/${sub.index}/Stream.$ext$tokenQuery",
                            language = sub.language,
                            label = sub.displayTitle ?: sub.language?.uppercase() ?: "Subtitle #${sub.index}",
                            mimeType = mimeType,
                            isDefault = sub.isDefault,
                            isForced = sub.isForced,
                        )
                    }
            } else {
                emptyList()
            }

            val chapters = dto.chapters.orEmpty().map { ch ->
                ChapterMarker(
                    name = ch.name?.takeIf { it.isNotBlank() } ?: "Chapter",
                    startPositionMs = JellyfinTicks.ticksToMs(ch.startPositionTicks),
                )
            }

            val trickplay = dto.trickplay?.let { bySource ->
                val byWidth = bySource[mediaSourceId] ?: bySource.values.firstOrNull()
                val chosenEntry = byWidth?.entries?.minByOrNull {
                    it.key.toIntOrNull() ?: Int.MAX_VALUE
                }
                val tpInfo = chosenEntry?.value
                val resWidth = chosenEntry?.key?.toIntOrNull() ?: tpInfo?.width
                if (tpInfo != null && resWidth != null && tpInfo.thumbnailCount > 0 && tpInfo.interval > 0) {
                    TrickplayMetadata(
                        width = tpInfo.width,
                        height = tpInfo.height,
                        tileWidth = tpInfo.tileWidth,
                        tileHeight = tpInfo.tileHeight,
                        thumbnailCount = tpInfo.thumbnailCount,
                        intervalMs = tpInfo.interval,
                        mediaSourceId = mediaSourceId,
                        resolutionWidth = resWidth,
                    )
                } else {
                    null
                }
            }

            val segments = runCatching {
                clientManager.apiClient.mediaSegmentsApi.getItemSegments(
                    itemId = itemUuid,
                ).content.items.mapNotNull { seg ->
                    val type = when (seg.type) {
                        MediaSegmentType.INTRO -> SkipSegmentType.INTRO
                        MediaSegmentType.OUTRO -> SkipSegmentType.OUTRO
                        MediaSegmentType.RECAP -> SkipSegmentType.RECAP
                        MediaSegmentType.PREVIEW -> SkipSegmentType.PREVIEW
                        MediaSegmentType.COMMERCIAL -> SkipSegmentType.COMMERCIAL
                        MediaSegmentType.UNKNOWN -> null
                    } ?: return@mapNotNull null
                    MediaSegment(
                        type = type,
                        startPositionMs = JellyfinTicks.ticksToMs(seg.startTicks),
                        endPositionMs = JellyfinTicks.ticksToMs(seg.endTicks),
                    )
                }
            }.getOrDefault(emptyList())

            val nextEpisode = if (dto.type == BaseItemKind.EPISODE && dto.seriesId != null) {
                runCatching {
                    val siblingEpisodes = clientManager.apiClient.tvShowsApi.getEpisodes(
                        seriesId = dto.seriesId!!,
                        userId = userId,
                        adjacentTo = itemUuid,
                        fields = listOf(ItemFields.OVERVIEW),
                        enableImages = true,
                        enableUserData = true,
                    ).content.items
                    val currentIdx = siblingEpisodes.indexOfFirst { it.id == itemUuid }
                    if (currentIdx >= 0 && currentIdx + 1 < siblingEpisodes.size) {
                        siblingEpisodes[currentIdx + 1].toMediaItem()
                    } else {
                        null
                    }
                }.getOrNull()
            } else {
                null
            }

            val transcodeReason = when {
                serverRefusesDirectPlay -> "Server marked item incompatible with Direct Play"
                requestedTranscode -> "Quality limit (${effectiveQuality.shortLabel})"
                else -> null
            }

            val mediaItem = dto.toMediaItem()
            PlaybackDetails(
                itemId = dto.id.toString(),
                title = mediaItem.title,
                subtitle = mediaItem.displaySubtitle,
                streamUrl = streamUrl,
                mediaSourceId = mediaSourceId,
                playSessionId = playSessionId,
                resumePositionMs = resumePositionMs,
                durationMs = durationMs,
                isDirectPlay = !isTranscode,
                isHls = isTranscode,
                quality = effectiveQuality,
                container = if (isTranscode) "HLS" else container,
                httpHeaders = clientManager.buildHttpHeaders(),
                chapters = chapters,
                trickplay = trickplay,
                segments = segments,
                nextEpisode = nextEpisode,
                initialAudioStreamIndex = audioStreamIndex,
                initialSubtitleStreamIndex = subtitleStreamIndex,
                videoCodec = if (isTranscode) "H.264" else primaryVideo?.codec?.uppercase(),
                audioCodec = if (isTranscode) "AAC" else primaryAudio?.codec?.uppercase(),
                videoWidth = primaryVideo?.width,
                videoHeight = primaryVideo?.height,
                videoFrameRate = primaryVideo?.realFrameRate ?: primaryVideo?.averageFrameRate,
                videoBitRate = effectiveQuality.videoBitRate ?: primarySource?.bitrate ?: primaryVideo?.bitRate,
                transcodeReason = transcodeReason,
                externalSubtitles = externalSubtitles,
            )
        }
    }

    override fun getTrickplayTileUrl(
        itemId: String,
        trickplay: TrickplayMetadata,
        tileIndex: Int,
    ): String? {
        if (clientManager.apiClient.baseUrl.isNullOrBlank()) return null
        val itemUuid = runCatching { UUID.fromString(itemId) }.getOrNull() ?: return null
        val sourceUuid = trickplay.mediaSourceId?.let { runCatching { UUID.fromString(it) }.getOrNull() }
        return clientManager.apiClient.trickplayApi.getTrickplayTileImageUrl(
            itemId = itemUuid,
            width = trickplay.resolutionWidth,
            index = tileIndex,
            mediaSourceId = sourceUuid,
        )
    }

    override fun getImageUrl(
        itemId: String,
        imageType: MediaImageType,
        maxWidth: Int,
        maxHeight: Int?,
        tag: String?,
    ): String? {
        if (clientManager.apiClient.baseUrl.isNullOrBlank()) return null
        val uuid = runCatching { UUID.fromString(itemId) }.getOrNull() ?: return null
        val sdkType = when (imageType) {
            MediaImageType.PRIMARY -> ImageType.PRIMARY
            MediaImageType.BACKDROP -> ImageType.BACKDROP
            MediaImageType.THUMB -> ImageType.THUMB
            MediaImageType.LOGO -> ImageType.LOGO
        }
        val outputFormat = if (imageType == MediaImageType.LOGO) ImageFormat.PNG else ImageFormat.JPG
        return clientManager.apiClient.imageApi.getItemImageUrl(
            itemId = uuid,
            imageType = sdkType,
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            quality = if (outputFormat == ImageFormat.JPG) 90 else null,
            tag = tag,
            format = outputFormat,
        )
    }

    private fun resolveIncludeTypes(collectionType: String?): List<BaseItemKind> =
        when (collectionType?.lowercase()) {
            CollectionType.MOVIES.serialName -> listOf(BaseItemKind.MOVIE)
            CollectionType.TVSHOWS.serialName -> listOf(BaseItemKind.SERIES)
            else -> listOf(BaseItemKind.MOVIE, BaseItemKind.SERIES, BaseItemKind.VIDEO)
        }

    private suspend fun requireUserId(): UUID {
        val session = sessionStore.getSession()
            ?: error("No authenticated Jellyfin session found.")
        if (clientManager.apiClient.baseUrl.isNullOrBlank() ||
            clientManager.apiClient.accessToken.isNullOrBlank()
        ) {
            clientManager.configure(
                baseUrl = session.serverUrl,
                accessToken = session.accessToken,
            )
        }
        return UUID.fromString(session.userId)
    }

    /**
     * Extras and trailers often share the parent movie's backdrop; prefer unique PRIMARY / THUMB /
     * SCREENSHOT imagery first so each bonus feature looks visually distinct.
     */
    private fun BaseItemDto.toExtraMediaItem(): MediaItem {
        val base = toMediaItem()
        val uniqueArt = buildImageUrl(this, ImageType.PRIMARY, maxWidth = 640)
            ?: buildImageUrl(this, ImageType.THUMB, maxWidth = 640)
            ?: buildImageUrl(this, ImageType.SCREENSHOT, maxWidth = 640)
            ?: base.backdropUrl
        return base.copy(
            imageUrl = uniqueArt,
            backdropUrl = uniqueArt ?: base.backdropUrl,
        )
    }

    private fun BaseItemDto.toMediaItem(): MediaItem {
        val streams = mediaStreams.orEmpty()
        val audioOpts = streams.filter { it.type == MediaStreamType.AUDIO }.map { stream ->
            MediaStreamOption(
                index = stream.index,
                label = stream.displayTitle ?: listOfNotNull(
                    stream.language?.uppercase(),
                    stream.codec?.uppercase(),
                    stream.channels?.let(::channelLabel),
                ).joinToString(" • ").ifBlank { "Audio #${stream.index}" },
                language = stream.language,
                isDefault = stream.isDefault,
            )
        }
        val subtitleOpts = streams.filter { it.type == MediaStreamType.SUBTITLE }.map { stream ->
            MediaStreamOption(
                index = stream.index,
                label = stream.displayTitle ?: listOfNotNull(
                    stream.language?.uppercase(),
                    if (stream.isForced) "Forced" else null,
                    stream.codec?.uppercase(),
                ).joinToString(" • ").ifBlank { "Subtitle #${stream.index}" },
                language = stream.language,
                isDefault = stream.isDefault,
            )
        }

        return MediaItem(
            id = id.toString(),
            title = name ?: "Untitled",
            type = when (type) {
                BaseItemKind.MOVIE -> MediaItemType.MOVIE
                BaseItemKind.SERIES -> MediaItemType.SERIES
                BaseItemKind.SEASON -> MediaItemType.SEASON
                BaseItemKind.EPISODE -> MediaItemType.EPISODE
                BaseItemKind.BOX_SET -> MediaItemType.COLLECTION
                else -> MediaItemType.OTHER
            },
            overview = overview,
            year = productionYear,
            imageUrl = when (type) {
                BaseItemKind.EPISODE -> buildImageUrl(this, ImageType.PRIMARY, maxWidth = 640)
                    ?: seriesId?.let { sId ->
                        seriesPrimaryImageTag?.let { tag ->
                            getImageUrl(
                                itemId = sId.toString(),
                                imageType = MediaImageType.PRIMARY,
                                maxWidth = 480,
                                tag = tag,
                            )
                        }
                    }

                else -> buildImageUrl(this, ImageType.PRIMARY, maxWidth = 480)
            },
            backdropUrl = buildBackdropUrl(this, maxWidth = 1920)
                ?: buildImageUrl(this, ImageType.THUMB, maxWidth = 1280),
            runTimeMs = JellyfinTicks.ticksToMs(runTimeTicks),
            resumePositionMs = JellyfinTicks.ticksToMs(userData?.playbackPositionTicks),
            isPlayed = userData?.played == true,
            isFavorite = userData?.isFavorite == true,
            seriesId = seriesId?.toString(),
            seriesName = seriesName,
            seasonIndex = parentIndexNumber,
            episodeIndex = indexNumber,
            logoUrl = buildImageUrl(this, ImageType.LOGO, maxWidth = 640),
            officialRating = officialRating,
            communityRating = communityRating,
            genres = genres.orEmpty(),
            tagline = taglines?.firstOrNull(),
            cast = people.orEmpty().take(16).map { person ->
                MediaPerson(
                    id = person.id.toString(),
                    name = person.name.orEmpty(),
                    role = person.role,
                    imageUrl = person.primaryImageTag?.let { tag ->
                        clientManager.apiClient.imageApi.getItemImageUrl(
                            itemId = person.id,
                            imageType = ImageType.PRIMARY,
                            maxWidth = 240,
                            quality = 85,
                            tag = tag,
                            format = ImageFormat.JPG,
                        )
                    },
                )
            },
            localTrailerCount = localTrailerCount ?: 0,
            specialFeatureCount = specialFeatureCount ?: 0,
            technicalBadges = buildTechnicalBadges(streams),
            audioStreams = audioOpts,
            subtitleStreams = subtitleOpts,
            childCount = childCount,
        )
    }

    private fun buildTechnicalBadges(streams: List<MediaStream>): List<String> {
        val badges = mutableListOf<String>()
        val video = streams.firstOrNull { it.type == MediaStreamType.VIDEO }
        if (video != null) {
            val w = video.width ?: 0
            val h = video.height ?: 0
            when {
                w >= 3800 || h >= 2100 -> badges += "4K"
                w >= 1900 || h >= 1000 -> badges += "1080p"
                w >= 1200 || h >= 700 -> badges += "720p"
            }
            when {
                video.videoRangeType == VideoRangeType.DOVI ||
                    video.videoRangeType == VideoRangeType.DOVI_WITH_HDR10 ||
                    video.videoRangeType == VideoRangeType.DOVI_WITH_HDR10_PLUS -> badges += "Dolby Vision"
                video.videoRangeType == VideoRangeType.HDR10_PLUS -> badges += "HDR10+"
                video.videoRangeType == VideoRangeType.HDR10 ||
                    video.videoRange == VideoRange.HDR -> badges += "HDR"
            }
            when (video.codec?.lowercase()) {
                "hevc", "h265" -> badges += "HEVC"
                "av1" -> badges += "AV1"
                "h264", "avc" -> badges += "H.264"
            }
        }
        val audio = streams.firstOrNull { it.type == MediaStreamType.AUDIO && it.isDefault }
            ?: streams.firstOrNull { it.type == MediaStreamType.AUDIO }
        if (audio != null) {
            val titleUpper = audio.displayTitle.orEmpty().uppercase()
            when {
                "ATMOS" in titleUpper -> badges += "Atmos"
                audio.codec.equals("truehd", true) -> badges += "TrueHD"
                audio.codec.equals("dts", true) -> badges += "DTS"
                audio.codec.equals("eac3", true) -> badges += "EAC3"
                audio.codec.equals("ac3", true) -> badges += "AC3"
            }
            audio.channels?.let(::channelLabel)?.let { badges += it }
        }
        return badges.distinct().take(5)
    }

    private fun channelLabel(channels: Int): String? = when (channels) {
        1 -> "Mono"
        2 -> "2.0"
        6 -> "5.1"
        8 -> "7.1"
        in 3..16 -> "${channels}ch"
        else -> null
    }

    private fun buildImageUrl(
        dto: BaseItemDto,
        imageType: ImageType,
        maxWidth: Int,
    ): String? {
        val tag = dto.imageTags?.get(imageType) ?: return null
        val outputFormat = if (imageType == ImageType.LOGO) ImageFormat.PNG else ImageFormat.JPG
        return clientManager.apiClient.imageApi.getItemImageUrl(
            itemId = dto.id,
            imageType = imageType,
            maxWidth = maxWidth,
            quality = if (outputFormat == ImageFormat.JPG) 90 else null,
            tag = tag,
            format = outputFormat,
        )
    }

    private fun buildBackdropUrl(
        dto: BaseItemDto,
        maxWidth: Int,
    ): String? {
        val directTag = dto.backdropImageTags?.firstOrNull()
        if (directTag != null) {
            return clientManager.apiClient.imageApi.getItemImageUrl(
                itemId = dto.id,
                imageType = ImageType.BACKDROP,
                maxWidth = maxWidth,
                quality = 90,
                tag = directTag,
                format = ImageFormat.JPG,
            )
        }
        val parentId = dto.parentBackdropItemId
        val parentTag = dto.parentBackdropImageTags?.firstOrNull()
        if (parentId != null && parentTag != null) {
            return clientManager.apiClient.imageApi.getItemImageUrl(
                itemId = parentId,
                imageType = ImageType.BACKDROP,
                maxWidth = maxWidth,
                quality = 90,
                tag = parentTag,
                format = ImageFormat.JPG,
            )
        }
        return null
    }

    private companion object {
        val SUPPORTED_COLLECTION_TYPES = setOf(
            CollectionType.MOVIES,
            CollectionType.TVSHOWS,
            CollectionType.HOMEVIDEOS,
            CollectionType.MUSICVIDEOS,
            CollectionType.BOXSETS,
            CollectionType.FOLDERS,
        )

        val ITEM_LIST_FIELDS = listOf(
            ItemFields.OVERVIEW,
            ItemFields.PRIMARY_IMAGE_ASPECT_RATIO,
            ItemFields.GENRES,
            ItemFields.TAGLINES,
            ItemFields.LOCAL_TRAILER_COUNT,
            ItemFields.SPECIAL_FEATURE_COUNT,
        )

        val EPISODE_FIELDS = listOf(
            ItemFields.OVERVIEW,
            ItemFields.MEDIA_SOURCES,
            ItemFields.MEDIA_STREAMS,
            ItemFields.GENRES,
        )
    }
    private inline fun <T> runCatchingNonCancel(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (ce: CancellationException) {
        throw ce
    } catch (e: InvalidStatusException) {
        if (e.status == 401) {
            onUnauthorized?.invoke()
        }
        Result.failure(e)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
