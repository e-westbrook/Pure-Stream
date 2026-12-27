package com.personal.jellyfintv.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.repository.JellyfinLibraryRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MovieDetailUiState(
    val movieTitle: String = "",
    val movie: MediaItem? = null,
    val trailers: List<MediaItem> = emptyList(),
    val extras: List<MediaItem> = emptyList(),
    val similar: List<MediaItem> = emptyList(),
    val selectedAudioIndex: Int? = null,
    val selectedSubtitleIndex: Int? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class MovieDetailViewModel(
    private val itemId: String,
    private val fallbackTitle: String,
    private val libraryRepository: JellyfinLibraryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MovieDetailUiState(movieTitle = fallbackTitle))
    val uiState: StateFlow<MovieDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.movie == null, errorMessage = null) }
            val detailsDeferred = async { libraryRepository.getItemDetails(itemId) }
            val trailersDeferred = async { libraryRepository.getLocalTrailers(itemId) }
            val extrasDeferred = async { libraryRepository.getSpecialFeatures(itemId) }
            val similarDeferred = async { libraryRepository.getSimilarItems(itemId) }

            val detailsResult = detailsDeferred.await()
            val trailers = trailersDeferred.await().getOrDefault(emptyList())
            val extras = extrasDeferred.await().getOrDefault(emptyList())
            val similar = similarDeferred.await().getOrDefault(emptyList())

            detailsResult.onSuccess { movie ->
                val defaultAudio = movie.audioStreams.firstOrNull { it.isDefault }?.index
                    ?: movie.audioStreams.firstOrNull()?.index
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        movieTitle = movie.title,
                        movie = movie,
                        trailers = trailers,
                        extras = extras,
                        similar = similar,
                        selectedAudioIndex = it.selectedAudioIndex ?: defaultAudio,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        trailers = trailers,
                        extras = extras,
                        similar = similar,
                        errorMessage = error.message ?: "Failed to load movie details.",
                    )
                }
            }
        }
    }

    fun toggleFavorite() {
        val current = _uiState.value.movie ?: return
        val desired = !current.isFavorite
        viewModelScope.launch {
            _uiState.update { it.copy(movie = current.copy(isFavorite = desired)) }
            val result = libraryRepository.setFavorite(current.id, desired)
            result.onSuccess { updated ->
                _uiState.update { st -> st.copy(movie = st.movie?.copy(isFavorite = updated)) }
            }.onFailure {
                _uiState.update { st -> st.copy(movie = st.movie?.copy(isFavorite = current.isFavorite)) }
            }
        }
    }

    fun togglePlayed() {
        val current = _uiState.value.movie ?: return
        val desired = !current.isPlayed
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    movie = current.copy(
                        isPlayed = desired,
                        resumePositionMs = if (desired) 0L else current.resumePositionMs,
                    ),
                )
            }
            val result = libraryRepository.setPlayed(current.id, desired)
            result.onSuccess { updated ->
                _uiState.update { st ->
                    st.copy(
                        movie = st.movie?.copy(
                            isPlayed = updated,
                            resumePositionMs = if (updated) 0L else st.movie.resumePositionMs,
                        ),
                    )
                }
            }.onFailure {
                _uiState.update { st -> st.copy(movie = current) }
            }
        }
    }

    fun selectAudioStream(index: Int?) {
        _uiState.update { it.copy(selectedAudioIndex = index) }
    }

    fun selectSubtitleStream(index: Int?) {
        _uiState.update { it.copy(selectedSubtitleIndex = index) }
    }

    companion object {
        fun factory(
            itemId: String,
            fallbackTitle: String,
            libraryRepository: JellyfinLibraryRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                MovieDetailViewModel(
                    itemId = itemId,
                    fallbackTitle = fallbackTitle,
                    libraryRepository = libraryRepository,
                ) as T
        }
    }
}
