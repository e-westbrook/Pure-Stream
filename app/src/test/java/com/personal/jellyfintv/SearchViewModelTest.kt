package com.personal.jellyfintv

import com.personal.jellyfintv.data.model.LibraryView
import com.personal.jellyfintv.data.model.MediaImageType
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaItemType
import com.personal.jellyfintv.data.model.MediaSeason
import com.personal.jellyfintv.data.model.PageResult
import com.personal.jellyfintv.data.model.PersonDetail
import com.personal.jellyfintv.data.model.PlaybackDetails
import com.personal.jellyfintv.data.model.SearchResults
import com.personal.jellyfintv.data.model.StreamQuality
import com.personal.jellyfintv.data.model.TrickplayMetadata
import com.personal.jellyfintv.data.repository.JellyfinLibraryRepository
import com.personal.jellyfintv.data.settings.AppSettings
import com.personal.jellyfintv.data.settings.AppSettingsStore
import com.personal.jellyfintv.data.settings.SubtitleBgOption
import com.personal.jellyfintv.data.settings.SubtitleSizeOption
import com.personal.jellyfintv.ui.state.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepo: FakeSearchLibraryRepository
    private lateinit var fakeSettings: FakeAppSettingsStore
    private lateinit var viewModel: SearchViewModel

    private val hobbitMovie = MediaItem(
        id = "m1",
        title = "The Hobbit",
        type = MediaItemType.MOVIE,
        overview = null,
        year = 2012,
        imageUrl = null,
        backdropUrl = null,
        runTimeMs = 10_000_000L,
        resumePositionMs = 0L,
        isPlayed = false,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepo = FakeSearchLibraryRepository(
            result = SearchResults(movies = listOf(hobbitMovie)),
        )
        fakeSettings = FakeAppSettingsStore()
        viewModel = SearchViewModel(fakeRepo, fakeSettings)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onQueryChanged_debouncesSearchAndDoesNotSaveRecents() = runTest {
        viewModel.onQueryChanged("h")
        advanceUntilIdle()
        assertEquals(0, fakeRepo.searchCalls.size)

        viewModel.onQueryChanged("hob")
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS - 1)
        assertEquals(0, fakeRepo.searchCalls.size)

        advanceTimeBy(1)
        advanceUntilIdle()
        assertEquals(listOf("hob"), fakeRepo.searchCalls)
        assertEquals(listOf(hobbitMovie), viewModel.uiState.value.results.movies)
        assertTrue(viewModel.uiState.value.recentSearches.isEmpty())
    }

    @Test
    fun submitVoiceQuery_withPlayPrefix_setsPendingAutoPlayItemAndSavesRecent() = runTest {
        viewModel.submitVoiceQuery("Play The Hobbit")
        advanceUntilIdle()

        assertEquals(listOf("The Hobbit"), fakeRepo.searchCalls)
        assertEquals(listOf("The Hobbit"), viewModel.uiState.value.recentSearches)
        assertEquals(hobbitMovie, viewModel.uiState.value.pendingAutoPlayItem)

        viewModel.consumeAutoPlayItem()
        assertNull(viewModel.uiState.value.pendingAutoPlayItem)
    }

    @Test
    fun clearQuery_resetsResultsAndQuery() = runTest {
        viewModel.submitSearch("The Hobbit")
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.results.movies.size)

        viewModel.clearQuery()
        assertEquals("", viewModel.uiState.value.query)
        assertTrue(viewModel.uiState.value.results.isEmpty)
    }
}

private class FakeAppSettingsStore : AppSettingsStore {
    private val state = MutableStateFlow(AppSettings())
    override val settingsFlow: Flow<AppSettings> = state

    override suspend fun setDefaultQuality(quality: StreamQuality) {
        state.value = state.value.copy(defaultQuality = quality)
    }

    override suspend fun setAutoPlayNext(enabled: Boolean) {
        state.value = state.value.copy(autoPlayNext = enabled)
    }

    override suspend fun setAutoSkipIntro(enabled: Boolean) {
        state.value = state.value.copy(autoSkipIntro = enabled)
    }

    override suspend fun setMatchFrameRate(enabled: Boolean) {
        state.value = state.value.copy(matchFrameRate = enabled)
    }

    override suspend fun setAmbientModeEnabled(enabled: Boolean) {
        state.value = state.value.copy(ambientModeEnabled = enabled)
    }

    override suspend fun setSubtitleSize(size: SubtitleSizeOption) {
        state.value = state.value.copy(subtitleSize = size)
    }

    override suspend fun setSubtitleBg(bg: SubtitleBgOption) {
        state.value = state.value.copy(subtitleBg = bg)
    }

    override suspend fun addRecentSearch(query: String) {
        state.value = state.value.copy(
            recentSearches = (listOf(query) + state.value.recentSearches).distinct(),
        )
    }

    override suspend fun clearRecentSearches() {
        state.value = state.value.copy(recentSearches = emptyList())
    }
}

private class FakeSearchLibraryRepository(
    private val result: SearchResults,
) : JellyfinLibraryRepository {
    val searchCalls = mutableListOf<String>()

    override suspend fun search(query: String, limit: Int): Result<SearchResults> {
        searchCalls += query
        return Result.success(result)
    }

    override suspend fun getUserViews(): Result<List<LibraryView>> = Result.success(emptyList())
    override suspend fun getContinueWatching(limit: Int): Result<List<MediaItem>> = Result.success(emptyList())
    override suspend fun getLatestItems(libraryId: String, collectionType: String?, limit: Int): Result<List<MediaItem>> = Result.success(emptyList())
    override suspend fun getLibraryItems(libraryId: String, collectionType: String?): Result<List<MediaItem>> = Result.success(emptyList())
    override suspend fun getLibraryItemsPaged(libraryId: String, collectionType: String?, startIndex: Int, limit: Int): Result<PageResult<MediaItem>> = Result.success(PageResult(emptyList(), 0))
    override suspend fun getGlobalNextUp(limit: Int): Result<List<MediaItem>> = Result.success(emptyList())
    override suspend fun getFavorites(limit: Int): Result<List<MediaItem>> = Result.success(emptyList())
    override suspend fun getCollections(limit: Int): Result<List<MediaItem>> = Result.success(emptyList())
    override suspend fun getCollectionItems(collectionId: String): Result<List<MediaItem>> = Result.success(emptyList())
    override suspend fun getSeasons(seriesId: String): Result<List<MediaSeason>> = Result.success(emptyList())
    override suspend fun getEpisodes(seriesId: String, seasonId: String): Result<List<MediaItem>> = Result.success(emptyList())
    override suspend fun getNextUpEpisode(seriesId: String): Result<MediaItem?> = Result.success(null)
    override suspend fun getItemDetails(itemId: String): Result<MediaItem> = Result.failure(UnsupportedOperationException())
    override suspend fun getSpecialFeatures(itemId: String): Result<List<MediaItem>> = Result.success(emptyList())
    override suspend fun getLocalTrailers(itemId: String): Result<List<MediaItem>> = Result.success(emptyList())
    override suspend fun getSimilarItems(itemId: String, limit: Int): Result<List<MediaItem>> = Result.success(emptyList())
    override suspend fun getPersonDetails(personId: String): Result<PersonDetail> = Result.failure(UnsupportedOperationException())
    override suspend fun setFavorite(itemId: String, favorite: Boolean): Result<Boolean> = Result.success(favorite)
    override suspend fun setPlayed(itemId: String, played: Boolean): Result<Boolean> = Result.success(played)
    override suspend fun getDirectPlayDetails(itemId: String): Result<PlaybackDetails> = Result.failure(UnsupportedOperationException())
    override suspend fun getPlaybackDetails(itemId: String, quality: StreamQuality, startPositionOverrideMs: Long?, audioStreamIndex: Int?, subtitleStreamIndex: Int?): Result<PlaybackDetails> = Result.failure(UnsupportedOperationException())
    override fun getTrickplayTileUrl(itemId: String, trickplay: TrickplayMetadata, tileIndex: Int): String? = null
    override fun getImageUrl(itemId: String, imageType: MediaImageType, maxWidth: Int, maxHeight: Int?, tag: String?): String? = null
}
