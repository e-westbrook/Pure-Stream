package com.personal.jellyfintv.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaSeason
import com.personal.jellyfintv.data.repository.JellyfinLibraryRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SeriesUiState(
    val seriesName: String = "",
    val seriesItem: MediaItem? = null,
    val isLoadingSeasons: Boolean = true,
    val isLoadingEpisodes: Boolean = false,
    val seasons: List<MediaSeason> = emptyList(),
    val trailers: List<MediaItem> = emptyList(),
    val extras: List<MediaItem> = emptyList(),
    val similar: List<MediaItem> = emptyList(),
    val selectedTabId: String? = null,
    val isExtrasTabSelected: Boolean = false,
    val episodes: List<MediaItem> = emptyList(),
    val nextEpisode: MediaItem? = null,
    val errorMessage: String? = null,
) {
    val overview: String? get() = seriesItem?.overview
    val hasExtras: Boolean get() = extras.isNotEmpty() || trailers.isNotEmpty()
    val allExtras: List<MediaItem> get() = trailers + extras
}

class SeriesViewModel(
    private val seriesId: String,
    private val seriesName: String,
    private val libraryRepository: JellyfinLibraryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SeriesUiState(seriesName = seriesName))
    val uiState: StateFlow<SeriesUiState> = _uiState.asStateFlow()

    private var seasonLoadJob: Job? = null

    init {
        loadSeries()
    }

    fun loadSeries() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSeasons = it.seasons.isEmpty(), errorMessage = null) }

            val detailsDeferred = async { libraryRepository.getItemDetails(seriesId) }
            val seasonsDeferred = async { libraryRepository.getSeasons(seriesId) }
            val nextUpDeferred = async { libraryRepository.getNextUpEpisode(seriesId) }
            val trailersDeferred = async { libraryRepository.getLocalTrailers(seriesId) }
            val extrasDeferred = async { libraryRepository.getSpecialFeatures(seriesId) }
            val similarDeferred = async { libraryRepository.getSimilarItems(seriesId) }

            val detailsItem = detailsDeferred.await().getOrNull()
            val seasonsResult = seasonsDeferred.await()
            val nextUpEpisode = nextUpDeferred.await().getOrNull()
            val trailers = trailersDeferred.await().getOrDefault(emptyList())
            val extras = extrasDeferred.await().getOrDefault(emptyList())
            val similar = similarDeferred.await().getOrDefault(emptyList())
            val resolvedName = detailsItem?.title ?: seriesName

            seasonsResult.onSuccess { seasons ->
                // Smart season selection: jump straight to the season holding the next-up / in-progress episode.
                val nextUpSeason = nextUpEpisode?.seasonIndex?.let { sNum ->
                    seasons.firstOrNull { it.seasonNumber == sNum }
                }
                val initialSeason = nextUpSeason
                    ?: seasons.firstOrNull { (it.seasonNumber ?: 0) >= 1 }
                    ?: seasons.firstOrNull()

                _uiState.update {
                    it.copy(
                        seriesName = resolvedName,
                        seriesItem = detailsItem,
                        isLoadingSeasons = false,
                        seasons = seasons,
                        trailers = trailers,
                        extras = extras,
                        similar = similar,
                        nextEpisode = nextUpEpisode ?: it.nextEpisode,
                        selectedTabId = initialSeason?.id ?: if (extras.isNotEmpty() || trailers.isNotEmpty()) EXTRAS_TAB_ID else null,
                        isExtrasTabSelected = initialSeason == null && (extras.isNotEmpty() || trailers.isNotEmpty()),
                    )
                }
                if (initialSeason != null) {
                    loadEpisodes(initialSeason.id)
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        seriesName = resolvedName,
                        seriesItem = detailsItem,
                        trailers = trailers,
                        extras = extras,
                        similar = similar,
                        isLoadingSeasons = false,
                        errorMessage = error.message ?: "Failed to load seasons.",
                    )
                }
            }
        }
    }

    fun selectSeason(seasonId: String, immediate: Boolean = false) {
        if (seasonId == _uiState.value.selectedTabId && !_uiState.value.isExtrasTabSelected && _uiState.value.episodes.isNotEmpty()) {
            return
        }
        _uiState.update {
            it.copy(
                selectedTabId = seasonId,
                isExtrasTabSelected = false,
                errorMessage = null,
            )
        }
        seasonLoadJob?.cancel()
        seasonLoadJob = viewModelScope.launch {
            if (!immediate) {
                delay(SEASON_SWITCH_DEBOUNCE_MS)
            }
            fetchEpisodesForSeason(seasonId)
        }
    }

    fun selectExtrasTab() {
        seasonLoadJob?.cancel()
        _uiState.update {
            it.copy(
                selectedTabId = EXTRAS_TAB_ID,
                isExtrasTabSelected = true,
                errorMessage = null,
            )
        }
    }

    fun toggleFavorite() {
        val current = _uiState.value.seriesItem ?: return
        val desired = !current.isFavorite
        viewModelScope.launch {
            _uiState.update { it.copy(seriesItem = current.copy(isFavorite = desired)) }
            val result = libraryRepository.setFavorite(current.id, desired)
            result.onSuccess { updated ->
                _uiState.update { st -> st.copy(seriesItem = st.seriesItem?.copy(isFavorite = updated)) }
            }.onFailure {
                _uiState.update { st -> st.copy(seriesItem = current) }
            }
        }
    }

    fun toggleSeriesPlayed() {
        val current = _uiState.value.seriesItem ?: return
        val desired = !current.isPlayed
        viewModelScope.launch {
            _uiState.update { it.copy(seriesItem = current.copy(isPlayed = desired)) }
            val result = libraryRepository.setPlayed(current.id, desired)
            result.onSuccess { updated ->
                _uiState.update { st -> st.copy(seriesItem = st.seriesItem?.copy(isPlayed = updated)) }
                _uiState.value.selectedTabId?.takeIf { !_uiState.value.isExtrasTabSelected }?.let { sId ->
                    loadEpisodes(sId)
                }
            }.onFailure {
                _uiState.update { st -> st.copy(seriesItem = current) }
            }
        }
    }

    fun toggleEpisodePlayed(episode: MediaItem) {
        val desired = !episode.isPlayed
        viewModelScope.launch {
            _uiState.update { st ->
                st.copy(
                    episodes = st.episodes.map { ep ->
                        if (ep.id == episode.id) ep.copy(isPlayed = desired, resumePositionMs = 0L) else ep
                    },
                )
            }
            libraryRepository.setPlayed(episode.id, desired).onFailure {
                _uiState.update { st ->
                    st.copy(
                        episodes = st.episodes.map { ep ->
                            if (ep.id == episode.id) episode else ep
                        },
                    )
                }
            }
        }
    }

    fun markCurrentSeasonPlayed(played: Boolean) {
        val currentEpisodes = _uiState.value.episodes
        if (currentEpisodes.isEmpty() || _uiState.value.isExtrasTabSelected) return
        val targets = currentEpisodes.filter { it.isPlayed != played }
        if (targets.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { st ->
                st.copy(
                    episodes = st.episodes.map { ep ->
                        ep.copy(
                            isPlayed = played,
                            resumePositionMs = if (played) 0L else ep.resumePositionMs,
                        )
                    },
                )
            }
            val failedIds = mutableSetOf<String>()
            for (episode in targets) {
                val res = libraryRepository.setPlayed(episode.id, played)
                if (res.isFailure) {
                    failedIds += episode.id
                }
            }
            if (failedIds.isNotEmpty()) {
                val originalById = currentEpisodes.associateBy { it.id }
                _uiState.update { st ->
                    st.copy(
                        episodes = st.episodes.map { ep ->
                            if (ep.id in failedIds) originalById[ep.id] ?: ep else ep
                        },
                        errorMessage = "Some episodes could not be updated.",
                    )
                }
            }
        }
    }

    private fun loadEpisodes(seasonId: String) {
        seasonLoadJob?.cancel()
        seasonLoadJob = viewModelScope.launch {
            fetchEpisodesForSeason(seasonId)
        }
    }

    private suspend fun fetchEpisodesForSeason(seasonId: String) {
        _uiState.update { it.copy(isLoadingEpisodes = true, errorMessage = null) }
        val result = libraryRepository.getEpisodes(
            seriesId = seriesId,
            seasonId = seasonId,
        )
        result.onSuccess { episodes ->
            val next = _uiState.value.nextEpisode?.takeIf { nu -> episodes.any { it.id == nu.id } }
                ?: episodes.firstOrNull { it.resumePositionMs > 0L }
                ?: episodes.firstOrNull { !it.isPlayed }
                ?: episodes.firstOrNull()
            _uiState.update {
                it.copy(
                    isLoadingEpisodes = false,
                    episodes = episodes,
                    nextEpisode = next ?: it.nextEpisode,
                )
            }
        }.onFailure { error ->
            _uiState.update {
                it.copy(
                    isLoadingEpisodes = false,
                    errorMessage = error.message ?: "Failed to load episodes.",
                )
            }
        }
    }

    override fun onCleared() {
        seasonLoadJob?.cancel()
        super.onCleared()
    }

    companion object {
        const val EXTRAS_TAB_ID = "__extras__"
        private const val SEASON_SWITCH_DEBOUNCE_MS = 220L

        fun factory(
            seriesId: String,
            seriesName: String,
            libraryRepository: JellyfinLibraryRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SeriesViewModel(
                    seriesId = seriesId,
                    seriesName = seriesName,
                    libraryRepository = libraryRepository,
                ) as T
        }
    }
}
