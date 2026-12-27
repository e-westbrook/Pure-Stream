package com.personal.jellyfintv.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.FilterChipDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.personal.jellyfintv.R
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.ui.state.LibraryViewModel
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette
import com.personal.jellyfintv.ui.theme.rememberDynamicAmbientColor

private enum class LibraryFilter(val label: String) {
    ALL("All"),
    UNWATCHED("Unwatched"),
    PLAYED("Watched"),
    FAVORITES("Favorites"),
}

private enum class LibrarySort(val label: String) {
    TITLE("A–Z"),
    NEWEST("Newest"),
    RATING("Top Rated"),
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onBack: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onPlayItemClick: ((MediaItem) -> Unit)? = null,
    onScrolledChanged: (Boolean) -> Unit = {},
    showBackButton: Boolean = false,
    contentFocusRequester: FocusRequester = remember { FocusRequester() },
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    val isScrolled by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 24
        }
    }
    LaunchedEffect(isScrolled) {
        onScrolledChanged(isScrolled)
    }
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }
    var sort by remember { mutableStateOf(LibrarySort.TITLE) }
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var focusedItem by remember { mutableStateOf<MediaItem?>(null) }
    var quickActionItem by remember { mutableStateOf<MediaItem?>(null) }

    val availableGenres = remember(state.items) {
        state.items.flatMap { it.genres }.distinct().sorted().take(12)
    }

    val displayedItems = remember(state.items, filter, sort, selectedGenre) {
        val byStatus = when (filter) {
            LibraryFilter.ALL -> state.items
            LibraryFilter.UNWATCHED -> state.items.filter { !it.isPlayed }
            LibraryFilter.PLAYED -> state.items.filter { it.isPlayed }
            LibraryFilter.FAVORITES -> state.items.filter { it.isFavorite }
        }
        val byGenre = if (selectedGenre != null) {
            byStatus.filter { selectedGenre in it.genres }
        } else {
            byStatus
        }
        when (sort) {
            LibrarySort.TITLE -> byGenre.sortedBy { it.title.lowercase() }
            LibrarySort.NEWEST -> byGenre.sortedByDescending { it.year ?: 0 }
            LibrarySort.RATING -> byGenre.sortedByDescending { it.communityRating ?: 0f }
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            state.hasMore && !state.isLoadingMore && lastVisible >= (state.items.size - 12).coerceAtLeast(0)
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    val ambientBackdropUrl = focusedItem?.backdropUrl
        ?: focusedItem?.imageUrl
        ?: displayedItems.firstOrNull { !it.backdropUrl.isNullOrBlank() }?.backdropUrl
    val ambientTint = rememberDynamicAmbientColor(imageUrl = ambientBackdropUrl)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TvPalette.Background),
    ) {
        Crossfade(
            targetState = ambientBackdropUrl,
            label = "library-ambient-backdrop",
            modifier = Modifier.fillMaxSize(),
        ) { url ->
            FullBleedBackdrop(
                imageUrl = url,
                modifier = Modifier.fillMaxSize(),
                strongLeftScrim = true,
                ambientTint = ambientTint,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ambientTint.copy(alpha = 0.68f)),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = TvDimens.SafeHorizontal,
                    end = TvDimens.SafeHorizontal,
                    top = TvDimens.TopBarHeight + 10.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showBackButton) {
                        TvIconCircleButton(
                            iconRes = R.drawable.ic_arrow_back,
                            contentDescription = "Back",
                            onClick = onBack,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = state.libraryName,
                            style = MaterialTheme.typography.headlineLarge,
                            color = TvPalette.OnSurface,
                        )
                        val countText = when {
                            state.hasMore && filter == LibraryFilter.ALL && selectedGenre == null ->
                                "${displayedItems.size} of ${state.totalCount} items"
                            displayedItems.size == 1 -> "1 item"
                            else -> "${displayedItems.size} items"
                        }
                        Text(
                            text = countText,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xD0FFFFFF),
                        )
                    }
                }

                focusedItem?.let { preview ->
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.widthIn(max = 420.dp),
                    ) {
                        Text(
                            text = preview.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        MetadataPillRow(item = preview)
                        if (!preview.overview.isNullOrBlank()) {
                            Text(
                                text = preview.overview,
                                style = MaterialTheme.typography.bodySmall,
                                color = TvPalette.OnSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LibraryFilter.entries.forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { filter = option },
                        modifier = if (option == LibraryFilter.ALL) {
                            Modifier.focusRequester(contentFocusRequester)
                        } else {
                            Modifier
                        },
                        leadingIcon = if (filter == option) {
                            {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else {
                            null
                        },
                        colors = FilterChipDefaults.colors(
                            containerColor = Color(0xCC131722),
                            contentColor = Color(0xFFF0F3FA),
                            selectedContainerColor = TvPalette.PrimaryContainer,
                            selectedContentColor = TvPalette.Primary,
                            focusedContainerColor = TvPalette.FocusRing,
                            focusedContentColor = Color(0xFF0C1018),
                            focusedSelectedContainerColor = TvPalette.FocusRing,
                            focusedSelectedContentColor = Color(0xFF0C1018),
                        ),
                    ) {
                        Text(option.label, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Spacer(modifier = Modifier.size(6.dp))

                LibrarySort.entries.forEach { option ->
                    FilterChip(
                        selected = sort == option,
                        onClick = { sort = option },
                        colors = FilterChipDefaults.colors(
                            containerColor = Color(0xCC131722),
                            contentColor = Color(0xFFE6EAF5),
                            selectedContainerColor = TvPalette.SecondaryContainer,
                            selectedContentColor = TvPalette.OnSecondaryContainer,
                            focusedContainerColor = TvPalette.FocusRing,
                            focusedContentColor = Color(0xFF0C1018),
                            focusedSelectedContainerColor = TvPalette.FocusRing,
                            focusedSelectedContentColor = Color(0xFF0C1018),
                        ),
                    ) {
                        Text(option.label, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                TvIconCircleButton(
                    iconRes = R.drawable.ic_refresh,
                    contentDescription = "Refresh",
                    onClick = viewModel::refresh,
                    size = 38.dp,
                )
            }

            if (availableGenres.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    item(key = "genre-all") {
                        FilterChip(
                            selected = selectedGenre == null,
                            onClick = { selectedGenre = null },
                            colors = genreChipColors(),
                        ) {
                            Text("All Genres", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    items(availableGenres, key = { "genre-$it" }) { genre ->
                        FilterChip(
                            selected = selectedGenre == genre,
                            onClick = {
                                selectedGenre = if (selectedGenre == genre) null else genre
                            },
                            colors = genreChipColors(),
                        ) {
                            Text(genre, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            when {
                state.isLoading -> {
                    LibraryGridSkeleton(modifier = Modifier.padding(top = 6.dp))
                }

                !state.errorMessage.isNullOrBlank() -> {
                    EmptyStateBanner(
                        iconRes = R.drawable.ic_info,
                        title = "Couldn't load ${state.libraryName}",
                        message = state.errorMessage.orEmpty(),
                        actionLabel = "Retry",
                        onAction = viewModel::refresh,
                    )
                }

                displayedItems.isEmpty() -> {
                    val emptySpec = when {
                        selectedGenre != null -> Triple(
                            R.drawable.ic_folder,
                            "No $selectedGenre titles here",
                            "Try clearing the genre filter or picking another category.",
                        )
                        filter == LibraryFilter.FAVORITES -> Triple(
                            R.drawable.ic_favorite_border,
                            "No favorites yet",
                            "Long-press any title or tap the heart icon on its details page to save favorites here.",
                        )
                        filter == LibraryFilter.UNWATCHED -> Triple(
                            R.drawable.ic_check_circle,
                            "All caught up!",
                            "Every title in ${state.libraryName} has been watched.",
                        )
                        filter == LibraryFilter.PLAYED -> Triple(
                            R.drawable.ic_movie,
                            "Nothing watched yet",
                            "Start watching something from ${state.libraryName} to track your history here.",
                        )
                        else -> Triple(
                            R.drawable.ic_folder,
                            "This library is empty",
                            "Add media to ${state.libraryName} on your Jellyfin server, then refresh.",
                        )
                    }
                    val hasActiveFilters = filter != LibraryFilter.ALL || selectedGenre != null
                    EmptyStateBanner(
                        iconRes = emptySpec.first,
                        title = emptySpec.second,
                        message = emptySpec.third,
                        actionLabel = if (hasActiveFilters) "Show All Items" else null,
                        onAction = if (hasActiveFilters) {
                            {
                                filter = LibraryFilter.ALL
                                selectedGenre = null
                            }
                        } else {
                            null
                        },
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
                        verticalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .focusRestorer(),
                    ) {
                        items(
                            items = displayedItems,
                            key = { it.id },
                        ) { item ->
                            MediaPosterCard(
                                item = item,
                                onClick = { onItemClick(item) },
                                onFocused = { focusedItem = item },
                                onLongClick = { quickActionItem = item },
                            )
                        }
                        if (state.isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "loading-more") {
                                Text(
                                    text = "Loading more...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TvPalette.OnSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !state.actionNotice.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = TvDimens.TopBarHeight + 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .background(TvPalette.ErrorContainer, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = state.actionNotice.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = TvPalette.Error,
                )
            }
        }

        quickActionItem?.let { item ->
            QuickActionsOverlay(
                item = item,
                onPlay = { (onPlayItemClick ?: onItemClick)(item) },
                onOpenDetails = { onItemClick(item) },
                onToggleFavorite = { viewModel.toggleFavorite(item) },
                onTogglePlayed = { viewModel.togglePlayed(item) },
                onDismiss = { quickActionItem = null },
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun genreChipColors() = FilterChipDefaults.colors(
    containerColor = Color(0xCC131722),
    contentColor = Color(0xFFF0F3FA),
    selectedContainerColor = TvPalette.TertiaryContainer,
    selectedContentColor = TvPalette.Tertiary,
    focusedContainerColor = TvPalette.FocusRing,
    focusedContentColor = Color(0xFF0C1018),
    focusedSelectedContainerColor = TvPalette.FocusRing,
    focusedSelectedContentColor = Color(0xFF0C1018),
)
