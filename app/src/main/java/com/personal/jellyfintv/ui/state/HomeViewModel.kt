package com.personal.jellyfintv.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personal.jellyfintv.data.auth.AuthRepository
import com.personal.jellyfintv.data.model.LibraryView
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.repository.JellyfinLibraryRepository
import com.personal.jellyfintv.data.tv.WatchNextPublisher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryShelf(
    val library: LibraryView,
    val items: List<MediaItem>,
)

data class HomeUiState(
    val isLoading: Boolean = true,
    val featuredItems: List<MediaItem> = emptyList(),
    val continueWatching: List<MediaItem> = emptyList(),
    val nextUp: List<MediaItem> = emptyList(),
    val favorites: List<MediaItem> = emptyList(),
    val collections: List<MediaItem> = emptyList(),
    val libraries: List<LibraryView> = emptyList(),
    val latestShelves: List<LibraryShelf> = emptyList(),
    val actionNotice: String? = null,
    val errorMessage: String? = null,
)

class HomeViewModel(
    private val libraryRepository: JellyfinLibraryRepository,
    private val authRepository: AuthRepository,
    private val watchNextPublisher: WatchNextPublisher? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.libraries.isEmpty(), errorMessage = null) }
            val resumeDeferred = async { libraryRepository.getContinueWatching(limit = 16) }
            val nextUpDeferred = async { libraryRepository.getGlobalNextUp(limit = 16) }
            val favoritesDeferred = async { libraryRepository.getFavorites(limit = 20) }
            val collectionsDeferred = async { libraryRepository.getCollections(limit = 16) }
            val viewsDeferred = async { libraryRepository.getUserViews() }

            val resumeResult = resumeDeferred.await()
            val viewsResult = viewsDeferred.await()
            val nextUp = nextUpDeferred.await().getOrDefault(emptyList())
            val favorites = favoritesDeferred.await().getOrDefault(emptyList())
            val collections = collectionsDeferred.await().getOrDefault(emptyList())

            val continueWatching = resumeResult.getOrDefault(emptyList())
            val libraries = viewsResult.getOrDefault(emptyList())

            watchNextPublisher?.let { publisher ->
                launch { publisher.syncContinueWatching(continueWatching) }
            }

            val latestShelves = coroutineScope {
                libraries.map { library ->
                    async {
                        val items = libraryRepository.getLatestItems(
                            libraryId = library.id,
                            collectionType = library.collectionType,
                            limit = 14,
                        ).getOrDefault(emptyList())
                        LibraryShelf(library = library, items = items)
                    }
                }.awaitAll().filter { it.items.isNotEmpty() }
            }

            val featured = buildFeaturedItems(
                continueWatching = continueWatching,
                shelves = latestShelves,
            )

            val firstError = resumeResult.exceptionOrNull()?.message
                ?: viewsResult.exceptionOrNull()?.message

            _uiState.update {
                it.copy(
                    isLoading = false,
                    featuredItems = featured,
                    continueWatching = continueWatching,
                    nextUp = nextUp.filterNot { ep -> continueWatching.any { cw -> cw.id == ep.id } },
                    favorites = favorites,
                    collections = collections,
                    libraries = libraries,
                    latestShelves = latestShelves,
                    errorMessage = if (libraries.isEmpty()) firstError else null,
                )
            }
        }
    }

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch {
            val result = libraryRepository.setFavorite(item.id, !item.isFavorite)
            result.onSuccess {
                refresh()
            }.onFailure { err ->
                showNotice(err.message ?: "Could not update favorite status.")
            }
        }
    }

    fun togglePlayed(item: MediaItem) {
        viewModelScope.launch {
            val result = libraryRepository.setPlayed(item.id, !item.isPlayed)
            result.onSuccess {
                refresh()
            }.onFailure { err ->
                showNotice(err.message ?: "Could not update watched status.")
            }
        }
    }

    private fun showNotice(message: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionNotice = message) }
            delay(3_500L)
            _uiState.update { st -> if (st.actionNotice == message) st.copy(actionNotice = null) else st }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }

    private fun buildFeaturedItems(
        continueWatching: List<MediaItem>,
        shelves: List<LibraryShelf>,
    ): List<MediaItem> {
        val seen = linkedSetOf<String>()
        val candidates = buildList {
            addAll(continueWatching.filter { !it.backdropUrl.isNullOrBlank() }.take(3))
            shelves.forEach { shelf ->
                addAll(shelf.items.filter { !it.backdropUrl.isNullOrBlank() }.take(3))
            }
            if (isEmpty()) {
                addAll(continueWatching.take(3))
                shelves.forEach { shelf -> addAll(shelf.items.take(2)) }
            }
        }
        return candidates.filter { seen.add(it.id) }.take(6)
    }

    companion object {
        fun factory(
            libraryRepository: JellyfinLibraryRepository,
            authRepository: AuthRepository,
            watchNextPublisher: WatchNextPublisher? = null,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HomeViewModel(libraryRepository, authRepository, watchNextPublisher) as T
        }
    }
}
