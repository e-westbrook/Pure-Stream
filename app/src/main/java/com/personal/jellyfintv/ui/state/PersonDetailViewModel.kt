package com.personal.jellyfintv.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.PersonDetail
import com.personal.jellyfintv.data.repository.JellyfinLibraryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PersonDetailUiState(
    val personName: String = "",
    val person: PersonDetail? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class PersonDetailViewModel(
    private val personId: String,
    private val fallbackName: String,
    private val libraryRepository: JellyfinLibraryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PersonDetailUiState(personName = fallbackName))
    val uiState: StateFlow<PersonDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = libraryRepository.getPersonDetails(personId)
            result.onSuccess { person ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        personName = person.name,
                        person = person,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Failed to load person details.",
                    )
                }
            }
        }
    }

    fun toggleFavorite(item: MediaItem) {
        val desired = !item.isFavorite
        updateItem(item.copy(isFavorite = desired))
        viewModelScope.launch {
            libraryRepository.setFavorite(item.id, desired)
                .onSuccess { updated -> updateItem(item.copy(isFavorite = updated)) }
                .onFailure { updateItem(item) }
        }
    }

    fun togglePlayed(item: MediaItem) {
        val desired = !item.isPlayed
        updateItem(item.copy(isPlayed = desired, resumePositionMs = if (desired) 0L else item.resumePositionMs))
        viewModelScope.launch {
            libraryRepository.setPlayed(item.id, desired)
                .onSuccess { updated ->
                    updateItem(item.copy(isPlayed = updated, resumePositionMs = if (updated) 0L else item.resumePositionMs))
                }
                .onFailure { updateItem(item) }
        }
    }

    private fun updateItem(updated: MediaItem) {
        _uiState.update { st ->
            val current = st.person ?: return@update st
            st.copy(
                person = current.copy(
                    items = current.items.map { if (it.id == updated.id) updated else it },
                ),
            )
        }
    }

    companion object {
        fun factory(
            personId: String,
            fallbackName: String,
            libraryRepository: JellyfinLibraryRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PersonDetailViewModel(personId, fallbackName, libraryRepository) as T
        }
    }
}
