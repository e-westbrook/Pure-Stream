package com.personal.jellyfintv.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.repository.JellyfinLibraryRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryUiState(
    val libraryName: String = "",
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val totalCount: Int = 0,
    val items: List<MediaItem> = emptyList(),
    val actionNotice: String? = null,
    val errorMessage: String? = null,
)

class LibraryViewModel(
    private val libraryId: String,
    private val libraryName: String,
    private val collectionType: String?,
    private val libraryRepository: JellyfinLibraryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState(libraryName = libraryName))
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, items = emptyList()) }
            val result = libraryRepository.getLibraryItemsPaged(
                libraryId = libraryId,
                collectionType = collectionType,
                startIndex = 0,
                limit = PAGE_SIZE,
            )
            result.onSuccess { page ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        items = page.items,
                        totalCount = page.totalCount,
                        hasMore = page.items.size < page.totalCount,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Failed to load library items.",
                    )
                }
            }
        }
    }

    fun loadMore() {
        val st = _uiState.value
        if (st.isLoading || st.isLoadingMore || !st.hasMore) return
        val nextStart = st.items.size
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val result = libraryRepository.getLibraryItemsPaged(
                libraryId = libraryId,
                collectionType = collectionType,
                startIndex = nextStart,
                limit = PAGE_SIZE,
            )
            result.onSuccess { page ->
                _uiState.update { current ->
                    val merged = (current.items + page.items).distinctBy { it.id }
                    current.copy(
                        isLoadingMore = false,
                        items = merged,
                        totalCount = page.totalCount,
                        hasMore = merged.size < page.totalCount && page.items.isNotEmpty(),
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoadingMore = false) }
                showNotice(err.message ?: "Failed to load more items.")
            }
        }
    }

    fun toggleFavorite(item: MediaItem) {
        val desired = !item.isFavorite
        viewModelScope.launch {
            _uiState.update { st ->
                st.copy(items = st.items.map { if (it.id == item.id) it.copy(isFavorite = desired) else it })
            }
            val result = libraryRepository.setFavorite(item.id, desired)
            result.onFailure { err ->
                _uiState.update { st ->
                    st.copy(items = st.items.map { if (it.id == item.id) it.copy(isFavorite = item.isFavorite) else it })
                }
                showNotice(err.message ?: "Could not update favorite status.")
            }
        }
    }

    fun togglePlayed(item: MediaItem) {
        val desired = !item.isPlayed
        viewModelScope.launch {
            _uiState.update { st ->
                st.copy(items = st.items.map { if (it.id == item.id) it.copy(isPlayed = desired) else it })
            }
            val result = libraryRepository.setPlayed(item.id, desired)
            result.onFailure { err ->
                _uiState.update { st ->
                    st.copy(items = st.items.map { if (it.id == item.id) it.copy(isPlayed = item.isPlayed) else it })
                }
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

    companion object {
        private const val PAGE_SIZE = 60

        fun factory(
            libraryId: String,
            libraryName: String,
            collectionType: String?,
            libraryRepository: JellyfinLibraryRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                LibraryViewModel(
                    libraryId = libraryId,
                    libraryName = libraryName,
                    collectionType = collectionType,
                    libraryRepository = libraryRepository,
                ) as T
        }
    }
}
