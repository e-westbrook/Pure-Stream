package com.personal.jellyfintv.ui.navigation

import android.net.Uri
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.personal.jellyfintv.R
import com.personal.jellyfintv.data.auth.SessionState
import com.personal.jellyfintv.data.model.MediaItemType
import com.personal.jellyfintv.data.model.PlaybackDetails
import com.personal.jellyfintv.data.settings.AppSettings
import com.personal.jellyfintv.di.AppContainer
import com.personal.jellyfintv.ui.screens.AmbientScreensaverOverlay
import com.personal.jellyfintv.ui.screens.HomeScreen
import com.personal.jellyfintv.ui.screens.LibraryScreen
import com.personal.jellyfintv.ui.screens.LoginScreen
import com.personal.jellyfintv.ui.screens.MovieDetailScreen
import com.personal.jellyfintv.ui.screens.PersonDetailScreen
import com.personal.jellyfintv.ui.screens.PlayerScreen
import com.personal.jellyfintv.ui.screens.PrimaryActionPill
import com.personal.jellyfintv.ui.screens.ProfileSettingsOverlay
import com.personal.jellyfintv.ui.screens.SearchScreen
import com.personal.jellyfintv.ui.screens.SecondaryActionPill
import com.personal.jellyfintv.ui.screens.SeriesScreen
import com.personal.jellyfintv.ui.screens.TopNavTabBar
import com.personal.jellyfintv.ui.screens.TopNavTabItem
import com.personal.jellyfintv.ui.screens.libraryIconRes
import com.personal.jellyfintv.ui.state.HomeViewModel
import com.personal.jellyfintv.ui.state.LibraryViewModel
import com.personal.jellyfintv.ui.state.LoginViewModel
import com.personal.jellyfintv.ui.state.MovieDetailViewModel
import com.personal.jellyfintv.ui.state.PersonDetailViewModel
import com.personal.jellyfintv.ui.state.PlayerViewModel
import com.personal.jellyfintv.ui.state.SearchViewModel
import com.personal.jellyfintv.ui.state.SeriesViewModel
import com.personal.jellyfintv.ui.theme.TvPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun JellyfinAppRoot(
    appContainer: AppContainer,
    deepLinkItemId: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
    incomingSearchQuery: String? = null,
    onSearchQueryConsumed: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val sessionState by appContainer.authRepository.sessionState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        appContainer.authRepository.restoreSession()
    }

    when (val state = sessionState) {
        SessionState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(TvPalette.Background),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(TvPalette.PrimaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_play_arrow),
                            contentDescription = null,
                            tint = TvPalette.Primary,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Text(
                        text = "Jellyfin TV",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TvPalette.OnSurface,
                    )
                    Text(
                        text = "Connecting to your saved server...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvPalette.OnSurfaceVariant,
                    )
                }
            }
        }

        SessionState.Unauthenticated -> {
            val savedProfiles by appContainer.authRepository.savedProfiles.collectAsStateWithLifecycle(
                initialValue = emptyList(),
            )
            val savedServerUrls = remember(savedProfiles) {
                savedProfiles.map { it.serverUrl }.distinct()
            }
            val loginViewModel: LoginViewModel = viewModel(
                factory = LoginViewModel.factory(appContainer.authRepository),
            )
            LoginScreen(
                viewModel = loginViewModel,
                savedServerUrls = savedServerUrls,
                modifier = modifier,
            )
        }

        is SessionState.Offline -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(TvPalette.Background)
                    .padding(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .background(TvPalette.SurfaceContainer, MaterialTheme.shapes.large)
                        .padding(horizontal = 40.dp, vertical = 32.dp),
                ) {
                    Text(
                        text = "Unable to reach server",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TvPalette.OnSurface,
                    )
                    Text(
                        text = state.session.serverUrl,
                        style = MaterialTheme.typography.titleMedium,
                        color = TvPalette.Primary,
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvPalette.Error,
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PrimaryActionPill(
                            label = "Retry",
                            iconRes = R.drawable.ic_refresh,
                            onClick = { scope.launch { appContainer.authRepository.restoreSession() } },
                        )
                        SecondaryActionPill(
                            label = "Sign Out",
                            iconRes = R.drawable.ic_logout,
                            onClick = { scope.launch { appContainer.authRepository.logout() } },
                        )
                    }
                }
            }
        }

        is SessionState.Authenticated -> {
            JellyfinAuthenticatedNavHost(
                appContainer = appContainer,
                username = state.session.username,
                serverLabel = state.session.serverName.ifBlank { "Jellyfin Server" },
                serverUrl = state.session.serverUrl,
                deepLinkItemId = deepLinkItemId,
                onDeepLinkConsumed = onDeepLinkConsumed,
                incomingSearchQuery = incomingSearchQuery,
                onSearchQueryConsumed = onSearchQueryConsumed,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun JellyfinAuthenticatedNavHost(
    appContainer: AppContainer,
    username: String,
    serverLabel: String,
    serverUrl: String,
    deepLinkItemId: String?,
    onDeepLinkConsumed: () -> Unit,
    incomingSearchQuery: String?,
    onSearchQueryConsumed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()

    LaunchedEffect(deepLinkItemId) {
        if (!deepLinkItemId.isNullOrBlank()) {
            navController.navigate(AppDestination.Player.createRoute(deepLinkItemId))
            onDeepLinkConsumed()
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppDestination.Home.route,
        enterTransition = { fadeIn(tween(180)) },
        exitTransition = { fadeOut(tween(140)) },
        popEnterTransition = { fadeIn(tween(180)) },
        popExitTransition = { fadeOut(tween(140)) },
        modifier = modifier
            .fillMaxSize()
            .background(TvPalette.Background),
    ) {
        composable(AppDestination.Home.route) {
            TabbedBrowseScreen(
                appContainer = appContainer,
                username = username,
                serverLabel = serverLabel,
                serverUrl = serverUrl,
                incomingSearchQuery = incomingSearchQuery,
                onSearchQueryConsumed = onSearchQueryConsumed,
                onOpenPlayer = { itemId ->
                    navController.navigate(AppDestination.Player.createRoute(itemId))
                },
                onOpenSeries = { seriesId, seriesName ->
                    navController.navigate(
                        AppDestination.Series.createRoute(
                            seriesId = seriesId,
                            seriesName = seriesName,
                        ),
                    )
                },
                onOpenMovie = { movieId, movieTitle ->
                    navController.navigate(
                        AppDestination.MovieDetail.createRoute(
                            itemId = movieId,
                            movieTitle = movieTitle,
                        ),
                    )
                },
                onOpenCollection = { collectionId, collectionName ->
                    navController.navigate(
                        AppDestination.Library.createRoute(
                            libraryId = collectionId,
                            libraryName = collectionName,
                            collectionType = "boxsets",
                        ),
                    )
                },
                onOpenPerson = { personId, personName ->
                    navController.navigate(
                        AppDestination.PersonDetail.createRoute(
                            personId = personId,
                            personName = personName,
                        ),
                    )
                },
            )
        }

        composable(
            route = AppDestination.Library.route,
            arguments = listOf(
                navArgument(AppDestination.Library.ARG_LIBRARY_ID) { type = NavType.StringType },
                navArgument(AppDestination.Library.ARG_LIBRARY_NAME) { type = NavType.StringType },
                navArgument(AppDestination.Library.ARG_COLLECTION_TYPE) { type = NavType.StringType },
            ),
        ) { backStack ->
            val libraryId = backStack.arguments?.getString(AppDestination.Library.ARG_LIBRARY_ID).orEmpty()
            val libraryName = backStack.arguments?.getString(AppDestination.Library.ARG_LIBRARY_NAME)?.let(Uri::decode).orEmpty()
            val collectionType = backStack.arguments?.getString(AppDestination.Library.ARG_COLLECTION_TYPE)?.let(Uri::decode)

            val libVm: LibraryViewModel = viewModel(
                factory = LibraryViewModel.factory(
                    libraryId = libraryId,
                    libraryName = libraryName,
                    collectionType = collectionType,
                    libraryRepository = appContainer.libraryRepository,
                ),
            )
            LibraryScreen(
                viewModel = libVm,
                onBack = { navController.popBackStack() },
                onItemClick = { item ->
                    when (item.type) {
                        MediaItemType.SERIES -> navController.navigate(AppDestination.Series.createRoute(item.id, item.title))
                        MediaItemType.MOVIE -> navController.navigate(AppDestination.MovieDetail.createRoute(item.id, item.title))
                        else -> navController.navigate(AppDestination.Player.createRoute(item.id))
                    }
                },
                onPlayItemClick = { item ->
                    navController.navigate(AppDestination.Player.createRoute(item.id))
                },
                showBackButton = true,
            )
        }

        composable(
            route = AppDestination.MovieDetail.route,
            arguments = listOf(
                navArgument(AppDestination.MovieDetail.ARG_ITEM_ID) { type = NavType.StringType },
                navArgument(AppDestination.MovieDetail.ARG_MOVIE_TITLE) { type = NavType.StringType },
            ),
        ) { backStack ->
            val itemId = backStack.arguments
                ?.getString(AppDestination.MovieDetail.ARG_ITEM_ID)
                .orEmpty()
            val movieTitle = backStack.arguments
                ?.getString(AppDestination.MovieDetail.ARG_MOVIE_TITLE)
                ?.let(Uri::decode)
                .orEmpty()

            val movieViewModel: MovieDetailViewModel = viewModel(
                factory = MovieDetailViewModel.factory(
                    itemId = itemId,
                    fallbackTitle = movieTitle,
                    libraryRepository = appContainer.libraryRepository,
                ),
            )
            MovieDetailScreen(
                viewModel = movieViewModel,
                onBack = { navController.popBackStack() },
                onPlayClick = { playable, audioIdx, subIdx, restart ->
                    navController.navigate(
                        AppDestination.Player.createRoute(
                            itemId = playable.id,
                            audioStreamIndex = audioIdx,
                            subtitleStreamIndex = subIdx,
                            restart = restart,
                        ),
                    )
                },
                onPersonClick = { person ->
                    navController.navigate(
                        AppDestination.PersonDetail.createRoute(
                            personId = person.id,
                            personName = person.name,
                        ),
                    )
                },
                onSimilarClick = { similar ->
                    when (similar.type) {
                        MediaItemType.SERIES -> navController.navigate(
                            AppDestination.Series.createRoute(similar.id, similar.title),
                        )
                        else -> navController.navigate(
                            AppDestination.MovieDetail.createRoute(similar.id, similar.title),
                        )
                    }
                },
            )
        }

        composable(
            route = AppDestination.Series.route,
            arguments = listOf(
                navArgument(AppDestination.Series.ARG_SERIES_ID) { type = NavType.StringType },
                navArgument(AppDestination.Series.ARG_SERIES_NAME) { type = NavType.StringType },
            ),
        ) { backStack ->
            val seriesId = backStack.arguments
                ?.getString(AppDestination.Series.ARG_SERIES_ID)
                .orEmpty()
            val seriesName = backStack.arguments
                ?.getString(AppDestination.Series.ARG_SERIES_NAME)
                ?.let(Uri::decode)
                .orEmpty()

            val seriesViewModel: SeriesViewModel = viewModel(
                factory = SeriesViewModel.factory(
                    seriesId = seriesId,
                    seriesName = seriesName,
                    libraryRepository = appContainer.libraryRepository,
                ),
            )
            SeriesScreen(
                viewModel = seriesViewModel,
                onBack = { navController.popBackStack() },
                onEpisodeClick = { episode, restart ->
                    navController.navigate(
                        AppDestination.Player.createRoute(
                            itemId = episode.id,
                            restart = restart,
                        ),
                    )
                },
                onPersonClick = { person ->
                    navController.navigate(
                        AppDestination.PersonDetail.createRoute(
                            personId = person.id,
                            personName = person.name,
                        ),
                    )
                },
                onSimilarClick = { similar ->
                    when (similar.type) {
                        MediaItemType.SERIES -> navController.navigate(
                            AppDestination.Series.createRoute(similar.id, similar.title),
                        )
                        else -> navController.navigate(
                            AppDestination.MovieDetail.createRoute(similar.id, similar.title),
                        )
                    }
                },
            )
        }

        composable(
            route = AppDestination.PersonDetail.route,
            arguments = listOf(
                navArgument(AppDestination.PersonDetail.ARG_PERSON_ID) { type = NavType.StringType },
                navArgument(AppDestination.PersonDetail.ARG_PERSON_NAME) { type = NavType.StringType },
            ),
        ) { backStack ->
            val personId = backStack.arguments
                ?.getString(AppDestination.PersonDetail.ARG_PERSON_ID)
                .orEmpty()
            val personName = backStack.arguments
                ?.getString(AppDestination.PersonDetail.ARG_PERSON_NAME)
                ?.let(Uri::decode)
                .orEmpty()

            val personViewModel: PersonDetailViewModel = viewModel(
                factory = PersonDetailViewModel.factory(
                    personId = personId,
                    fallbackName = personName,
                    libraryRepository = appContainer.libraryRepository,
                ),
            )
            PersonDetailScreen(
                viewModel = personViewModel,
                onBack = { navController.popBackStack() },
                onItemClick = { item ->
                    when (item.type) {
                        MediaItemType.SERIES -> navController.navigate(
                            AppDestination.Series.createRoute(item.id, item.title),
                        )
                        MediaItemType.MOVIE -> navController.navigate(
                            AppDestination.MovieDetail.createRoute(item.id, item.title),
                        )
                        else -> navController.navigate(AppDestination.Player.createRoute(item.id))
                    }
                },
                onPlayItemClick = { item ->
                    when (item.type) {
                        MediaItemType.SERIES -> navController.navigate(
                            AppDestination.Series.createRoute(item.id, item.title),
                        )
                        else -> navController.navigate(AppDestination.Player.createRoute(item.id))
                    }
                },
            )
        }

        composable(
            route = AppDestination.Player.route,
            arguments = listOf(
                navArgument(AppDestination.Player.ARG_ITEM_ID) { type = NavType.StringType },
                navArgument(AppDestination.Player.ARG_AUDIO_IDX) {
                    type = NavType.IntType
                    defaultValue = -1
                },
                navArgument(AppDestination.Player.ARG_SUB_IDX) {
                    type = NavType.IntType
                    defaultValue = -1
                },
                navArgument(AppDestination.Player.ARG_RESTART) {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) { backStack ->
            val itemId = backStack.arguments
                ?.getString(AppDestination.Player.ARG_ITEM_ID)
                .orEmpty()
            val rawAudioIdx = backStack.arguments?.getInt(AppDestination.Player.ARG_AUDIO_IDX) ?: -1
            val rawSubIdx = backStack.arguments?.getInt(AppDestination.Player.ARG_SUB_IDX) ?: -1
            val startFromBeginning = backStack.arguments?.getBoolean(AppDestination.Player.ARG_RESTART) ?: false

            val playerViewModel: PlayerViewModel = viewModel(
                factory = PlayerViewModel.factory(
                    itemId = itemId,
                    libraryRepository = appContainer.libraryRepository,
                    settingsStore = appContainer.settingsStore,
                    initialAudioStreamIndex = rawAudioIdx.takeIf { it >= 0 },
                    initialSubtitleStreamIndex = rawSubIdx.takeIf {
                        it >= 0 || it == PlaybackDetails.SUBTITLE_OFF_INDEX
                    },
                    startFromBeginning = startFromBeginning,
                    playerControllerFactory = appContainer::createPlayerController,
                ),
            )
            PlayerScreen(
                viewModel = playerViewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

@Composable
private fun TabbedBrowseScreen(
    appContainer: AppContainer,
    username: String,
    serverLabel: String,
    serverUrl: String,
    incomingSearchQuery: String?,
    onSearchQueryConsumed: () -> Unit,
    onOpenPlayer: (String) -> Unit,
    onOpenSeries: (seriesId: String, seriesName: String) -> Unit,
    onOpenMovie: (movieId: String, movieTitle: String) -> Unit,
    onOpenCollection: (collectionId: String, collectionName: String) -> Unit,
    onOpenPerson: (personId: String, personName: String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var selectedTabIndex by rememberSaveable {
        mutableIntStateOf(if (!incomingSearchQuery.isNullOrBlank()) 1 else 0)
    }
    var voiceSearchTrigger by remember { mutableIntStateOf(0) }
    var showProfileSettings by remember { mutableStateOf(false) }
    var showAmbientMode by remember { mutableStateOf(false) }
    var isBrowseScrolled by remember { mutableStateOf(false) }
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(selectedTabIndex) {
        isBrowseScrolled = false
    }

    val settings by appContainer.settingsStore.settingsFlow.collectAsStateWithLifecycle(
        initialValue = AppSettings(),
    )
    val savedProfiles by appContainer.authRepository.savedProfiles.collectAsStateWithLifecycle(
        initialValue = emptyList(),
    )

    val homeContentRequester = remember { FocusRequester() }
    val searchContentRequester = remember { FocusRequester() }
    val libraryContentRequester = remember { FocusRequester() }

    val homeViewModel: HomeViewModel = viewModel(
        key = "tab-home",
        factory = HomeViewModel.factory(
            libraryRepository = appContainer.libraryRepository,
            authRepository = appContainer.authRepository,
            watchNextPublisher = appContainer.watchNextPublisher,
        ),
    )
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val libraries = homeState.libraries

    val searchViewModel: SearchViewModel = viewModel(
        key = "tab-search",
        factory = SearchViewModel.factory(
            libraryRepository = appContainer.libraryRepository,
            settingsStore = appContainer.settingsStore,
        ),
    )

    LaunchedEffect(incomingSearchQuery) {
        val pending = incomingSearchQuery
        if (!pending.isNullOrBlank()) {
            selectedTabIndex = 1
            searchViewModel.submitVoiceQuery(pending)
            onSearchQueryConsumed()
        }
    }

    // Launch ambient screensaver automatically after idle timeout on Home.
    LaunchedEffect(lastInteractionMs, selectedTabIndex, showProfileSettings, settings.ambientModeEnabled) {
        if (settings.ambientModeEnabled && selectedTabIndex == 0 && !showProfileSettings && !showAmbientMode &&
            homeState.featuredItems.isNotEmpty()
        ) {
            delay(AMBIENT_IDLE_TIMEOUT_MS)
            showAmbientMode = true
        }
    }

    BackHandler(enabled = showProfileSettings) {
        showProfileSettings = false
    }

    val topTabs = remember(libraries) {
        buildList {
            add(TopNavTabItem(id = HOME_TAB_ID, label = "Home", iconRes = R.drawable.ic_home))
            add(TopNavTabItem(id = SEARCH_TAB_ID, label = "Search", iconRes = R.drawable.ic_search))
            libraries.forEach { library ->
                add(
                    TopNavTabItem(
                        id = library.id,
                        label = library.name,
                        iconRes = libraryIconRes(library.collectionType),
                    ),
                )
            }
        }
    }

    val safeTabIndex = selectedTabIndex.coerceIn(0, (topTabs.size - 1).coerceAtLeast(0))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvPalette.Background)
            .onPreviewKeyEvent { keyEvent ->
                lastInteractionMs = System.currentTimeMillis()
                val native = keyEvent.nativeKeyEvent
                if (native.action == KeyEvent.ACTION_DOWN &&
                    (native.keyCode == KeyEvent.KEYCODE_SEARCH ||
                        native.keyCode == KeyEvent.KEYCODE_VOICE_ASSIST) &&
                    selectedTabIndex != 1
                ) {
                    selectedTabIndex = 1
                    voiceSearchTrigger++
                    true
                } else {
                    false
                }
            },
    ) {
        AnimatedContent(
            targetState = safeTabIndex,
            transitionSpec = {
                val isForward = targetState > initialState
                val enterOffset: (Int) -> Int = { width -> if (isForward) width / 4 else -width / 4 }
                val exitOffset: (Int) -> Int = { width -> if (isForward) -width / 4 else width / 4 }
                (slideInHorizontally(tween(300, easing = FastOutSlowInEasing), enterOffset) +
                    fadeIn(tween(260)))
                    .togetherWith(
                        slideOutHorizontally(tween(300, easing = FastOutSlowInEasing), exitOffset) +
                            fadeOut(tween(180)),
                    )
            },
            label = "tab-page-transition",
            modifier = Modifier.fillMaxSize(),
        ) { tabIndex ->
            when {
                tabIndex == 0 -> HomeScreen(
                    viewModel = homeViewModel,
                    onPlayItemClick = { item -> onOpenPlayer(item.id) },
                    onOpenDetailsClick = { item ->
                        when (item.type) {
                            MediaItemType.SERIES -> onOpenSeries(item.id, item.title)
                            MediaItemType.EPISODE -> onOpenSeries(
                                item.seriesId ?: item.id,
                                item.seriesName ?: item.title,
                            )
                            MediaItemType.COLLECTION -> onOpenCollection(item.id, item.title)
                            else -> onOpenMovie(item.id, item.title)
                        }
                    },
                    onLibraryClick = { library ->
                        val idx = libraries.indexOfFirst { it.id == library.id }
                        if (idx >= 0) selectedTabIndex = idx + 2
                    },
                    onLibrariesLoaded = { },
                    onScrolledChanged = { scrolled -> if (tabIndex == safeTabIndex) isBrowseScrolled = scrolled },
                    contentFocusRequester = homeContentRequester,
                )

                tabIndex == 1 -> SearchScreen(
                    viewModel = searchViewModel,
                    onMovieClick = { item -> onOpenMovie(item.id, item.title) },
                    onSeriesClick = { item -> onOpenSeries(item.id, item.title) },
                    onEpisodeClick = { item -> onOpenPlayer(item.id) },
                    onPersonClick = { person -> onOpenPerson(person.id, person.name) },
                    onAutoPlayMatch = { matched ->
                        when (matched.type) {
                            MediaItemType.SERIES -> onOpenSeries(matched.id, matched.title)
                            MediaItemType.COLLECTION -> onOpenCollection(matched.id, matched.title)
                            else -> onOpenPlayer(matched.id)
                        }
                    },
                    voiceSearchTrigger = voiceSearchTrigger,
                    onVoiceSearchTriggered = { voiceSearchTrigger = 0 },
                    contentFocusRequester = searchContentRequester,
                )

                else -> {
                    val library = libraries.getOrNull(tabIndex - 2) ?: return@AnimatedContent
                    val libraryViewModel: LibraryViewModel = viewModel(
                        key = "tab-library-${library.id}",
                        factory = LibraryViewModel.factory(
                            libraryId = library.id,
                            libraryName = library.name,
                            collectionType = library.collectionType,
                            libraryRepository = appContainer.libraryRepository,
                        ),
                    )
                    LibraryScreen(
                        viewModel = libraryViewModel,
                        onBack = { selectedTabIndex = 0 },
                        onItemClick = { item ->
                            when (item.type) {
                                MediaItemType.SERIES -> onOpenSeries(item.id, item.title)
                                MediaItemType.MOVIE -> onOpenMovie(item.id, item.title)
                                MediaItemType.COLLECTION -> onOpenCollection(item.id, item.title)
                                else -> onOpenPlayer(item.id)
                            }
                        },
                        onPlayItemClick = { item -> onOpenPlayer(item.id) },
                        onScrolledChanged = { scrolled -> if (tabIndex == safeTabIndex) isBrowseScrolled = scrolled },
                        showBackButton = false,
                        contentFocusRequester = libraryContentRequester,
                    )
                }
            }
        }

        TopNavTabBar(
            tabs = topTabs,
            selectedTabIndex = safeTabIndex,
            username = username,
            isScrolled = isBrowseScrolled,
            onSelectTab = { index -> selectedTabIndex = index },
            onEnterContent = {
                when (safeTabIndex) {
                    0 -> runCatching { homeContentRequester.requestFocus() }
                    1 -> runCatching { searchContentRequester.requestFocus() }
                    else -> runCatching { libraryContentRequester.requestFocus() }
                }
            },
            onOpenProfileSettings = { showProfileSettings = true },
            onOpenVoiceSearch = {
                selectedTabIndex = 1
                voiceSearchTrigger++
            },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        AnimatedVisibility(
            visible = showProfileSettings,
            enter = fadeIn() + slideInHorizontally { it / 2 },
            exit = fadeOut() + slideOutHorizontally { it / 2 },
            modifier = Modifier.fillMaxSize(),
        ) {
            ProfileSettingsOverlay(
                username = username,
                serverLabel = serverLabel,
                serverUrl = serverUrl,
                savedProfiles = savedProfiles,
                settings = settings,
                onSetDefaultQuality = { quality ->
                    scope.launch { appContainer.settingsStore.setDefaultQuality(quality) }
                },
                onSetAutoPlayNext = { enabled ->
                    scope.launch { appContainer.settingsStore.setAutoPlayNext(enabled) }
                },
                onSetAutoSkipIntro = { enabled ->
                    scope.launch { appContainer.settingsStore.setAutoSkipIntro(enabled) }
                },
                onSetMatchFrameRate = { enabled ->
                    scope.launch { appContainer.settingsStore.setMatchFrameRate(enabled) }
                },
                onSetAmbientModeEnabled = { enabled ->
                    scope.launch { appContainer.settingsStore.setAmbientModeEnabled(enabled) }
                },
                onSetSubtitleSize = { size ->
                    scope.launch { appContainer.settingsStore.setSubtitleSize(size) }
                },
                onSetSubtitleBg = { bg ->
                    scope.launch { appContainer.settingsStore.setSubtitleBg(bg) }
                },
                onStartAmbientMode = { showAmbientMode = true },
                onSwitchProfile = { profile ->
                    scope.launch { appContainer.authRepository.switchProfile(profile) }
                },
                onAddAccount = {
                    scope.launch { appContainer.authRepository.startAddAccount() }
                },
                onRefreshHome = {
                    homeViewModel.refresh()
                    showProfileSettings = false
                },
                onSignOut = {
                    showProfileSettings = false
                    scope.launch { appContainer.authRepository.logout() }
                },
                onClose = { showProfileSettings = false },
            )
        }

        AnimatedVisibility(
            visible = showAmbientMode,
            enter = fadeIn(tween(800)),
            exit = fadeOut(tween(400)),
            modifier = Modifier.fillMaxSize(),
        ) {
            AmbientScreensaverOverlay(
                items = homeState.featuredItems,
                onDismiss = {
                    showAmbientMode = false
                    lastInteractionMs = System.currentTimeMillis()
                },
            )
        }
    }
}

private const val HOME_TAB_ID = "home"
private const val SEARCH_TAB_ID = "search"
private const val AMBIENT_IDLE_TIMEOUT_MS = 90_000L
