package com.personal.jellyfintv.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.SearchResults
import com.personal.jellyfintv.data.repository.JellyfinLibraryRepository
import com.personal.jellyfintv.data.settings.AppSettingsStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val results: SearchResults = SearchResults(),
    val recentSearches: List<String> = emptyList(),
    val pendingAutoPlayItem: MediaItem? = null,
    val voiceNotice: String? = null,
    val errorMessage: String? = null,
)

class SearchViewModel(
    private val libraryRepository: JellyfinLibraryRepository,
    private val settingsStore: AppSettingsStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var noticeJob: Job? = null

    init {
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { settings ->
                _uiState.update { it.copy(recentSearches = settings.recentSearches) }
            }
        }
    }

    fun onQueryChanged(query: String) {
        _uiState.update { it.copy(query = query, errorMessage = null) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(isSearching = false, results = SearchResults()) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            executeSearch(query, saveToRecents = false, autoPlayTopMatch = false)
        }
    }

    fun submitSearch(query: String = _uiState.value.query) {
        val cleaned = query.trim()
        _uiState.update { it.copy(query = cleaned, errorMessage = null) }
        searchJob?.cancel()
        if (cleaned.isEmpty()) return
        searchJob = viewModelScope.launch {
            executeSearch(cleaned, saveToRecents = true, autoPlayTopMatch = false)
        }
    }

    fun submitVoiceQuery(rawQuery: String) {
        val intent = VoiceCommandParser.parse(rawQuery)
        if (intent.searchQuery.isEmpty()) return
        _uiState.update { it.copy(query = intent.searchQuery, errorMessage = null) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(
                query = intent.searchQuery,
                saveToRecents = true,
                autoPlayTopMatch = intent.autoPlayTopMatch,
            )
        }
    }

    fun consumeAutoPlayItem() {
        _uiState.update { it.copy(pendingAutoPlayItem = null) }
    }

    fun showVoiceNotice(message: String) {
        noticeJob?.cancel()
        _uiState.update { it.copy(voiceNotice = message) }
        noticeJob = viewModelScope.launch {
            delay(NOTICE_DURATION_MS)
            _uiState.update { st -> if (st.voiceNotice == message) st.copy(voiceNotice = null) else st }
        }
    }

    fun clearQuery() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                query = "",
                isSearching = false,
                results = SearchResults(),
                pendingAutoPlayItem = null,
                errorMessage = null,
            )
        }
    }

    fun clearRecents() {
        viewModelScope.launch {
            settingsStore.clearRecentSearches()
        }
    }

    private suspend fun executeSearch(
        query: String,
        saveToRecents: Boolean,
        autoPlayTopMatch: Boolean,
    ) {
        _uiState.update { it.copy(isSearching = true, errorMessage = null) }
        val result = libraryRepository.search(query)
        result.onSuccess { results ->
            if (saveToRecents) {
                settingsStore.addRecentSearch(query)
            }
            val matched = if (autoPlayTopMatch) {
                VoiceCommandParser.pickBestMatch(query, results)
            } else {
                null
            }
            _uiState.update {
                it.copy(
                    isSearching = false,
                    results = results,
                    pendingAutoPlayItem = matched,
                )
            }
            if (autoPlayTopMatch && matched != null) {
                showVoiceNotice("Opening ${matched.title}")
            } else if (autoPlayTopMatch) {
                showVoiceNotice("No match found for \"$query\"")
            }
        }.onFailure { error ->
            _uiState.update {
                it.copy(
                    isSearching = false,
                    errorMessage = error.message ?: "Search failed.",
                )
            }
        }
    }

    companion object {
        const val DEBOUNCE_MS = 320L
        private const val NOTICE_DURATION_MS = 3_500L

        fun factory(
            libraryRepository: JellyfinLibraryRepository,
            settingsStore: AppSettingsStore,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SearchViewModel(libraryRepository, settingsStore) as T
        }
    }
}
