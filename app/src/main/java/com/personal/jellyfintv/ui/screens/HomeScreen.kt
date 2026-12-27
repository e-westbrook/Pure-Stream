package com.personal.jellyfintv.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Carousel
import androidx.tv.material3.CarouselDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.tv.material3.rememberCarouselState
import coil.compose.AsyncImage
import com.personal.jellyfintv.R
import com.personal.jellyfintv.data.model.LibraryView
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaItemType
import com.personal.jellyfintv.ui.state.HomeViewModel
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette
import com.personal.jellyfintv.ui.theme.rememberDynamicAmbientColor

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onPlayItemClick: (MediaItem) -> Unit,
    onOpenDetailsClick: (MediaItem) -> Unit,
    onLibraryClick: (LibraryView) -> Unit,
    onLibrariesLoaded: (List<LibraryView>) -> Unit = {},
    onScrolledChanged: (Boolean) -> Unit = {},
    contentFocusRequester: FocusRequester = remember { FocusRequester() },
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 140
        }
    }
    LaunchedEffect(isScrolled) {
        onScrolledChanged(isScrolled)
    }
    var requestedInitialFocus by rememberSaveable { mutableStateOf(false) }
    var quickActionItem by remember { mutableStateOf<MediaItem?>(null) }

    // Automatically refresh shelves when returning from playback or detail screens.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.libraries) {
        if (state.libraries.isNotEmpty()) {
            onLibrariesLoaded(state.libraries)
        }
    }

    LaunchedEffect(
        state.featuredItems.isNotEmpty(),
        state.continueWatching.isNotEmpty(),
        state.libraries.isNotEmpty(),
    ) {
        if (!requestedInitialFocus &&
            (state.featuredItems.isNotEmpty() || state.continueWatching.isNotEmpty() || state.libraries.isNotEmpty())
        ) {
            requestedInitialFocus = true
            runCatching { contentFocusRequester.requestFocus() }
        }
    }

    if (state.isLoading && state.libraries.isEmpty() && state.featuredItems.isEmpty()) {
        HomeLoadingSkeleton(modifier = modifier)
        return
    }

    val hasHero = state.featuredItems.isNotEmpty()
    val hasContinueWatching = state.continueWatching.isNotEmpty()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(TvPalette.Background),
            contentPadding = PaddingValues(bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(TvDimens.SectionGap),
        ) {
            if (hasHero) {
                item(key = "hero-carousel") {
                    FeaturedHeroCarousel(
                        items = state.featuredItems,
                        primaryActionFocusRequester = contentFocusRequester,
                        onPlayClick = { item ->
                            if (item.type == MediaItemType.SERIES || item.type == MediaItemType.COLLECTION) {
                                onOpenDetailsClick(item)
                            } else {
                                onPlayItemClick(item)
                            }
                        },
                        onDetailsClick = onOpenDetailsClick,
                    )
                }
            } else {
                item(key = "home-spacer") {
                    Spacer(modifier = Modifier.height(TvDimens.TopBarHeight))
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                item(key = "error") {
                    Text(
                        text = state.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvPalette.Error,
                        modifier = Modifier.padding(horizontal = TvDimens.SafeHorizontal),
                    )
                }
            }

            if (hasContinueWatching) {
                item(key = "continue-watching") {
                    ShelfSection(title = "Continue Watching") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = TvDimens.SafeHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
                            modifier = Modifier.focusRestorer(),
                        ) {
                            items(
                                items = state.continueWatching,
                                key = { "resume-${it.id}" },
                            ) { item ->
                                val isFirstFallback = !hasHero && item.id == state.continueWatching.first().id
                                ContinueWatchingCard(
                                    item = item,
                                    onClick = { onPlayItemClick(item) },
                                    onLongClick = { quickActionItem = item },
                                    modifier = if (isFirstFallback) {
                                        Modifier.focusRequester(contentFocusRequester)
                                    } else {
                                        Modifier
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (state.nextUp.isNotEmpty()) {
                item(key = "next-up") {
                    ShelfSection(title = "Next Up") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = TvDimens.SafeHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
                            modifier = Modifier.focusRestorer(),
                        ) {
                            items(
                                items = state.nextUp,
                                key = { "nextup-${it.id}" },
                            ) { episode ->
                                ContinueWatchingCard(
                                    item = episode,
                                    onClick = { onPlayItemClick(episode) },
                                    onLongClick = { quickActionItem = episode },
                                )
                            }
                        }
                    }
                }
            }

            if (state.favorites.isNotEmpty()) {
                item(key = "favorites") {
                    ShelfSection(title = "Favorites") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = TvDimens.SafeHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
                            modifier = Modifier.focusRestorer(),
                        ) {
                            items(
                                items = state.favorites,
                                key = { "fav-${it.id}" },
                            ) { item ->
                                MediaPosterCard(
                                    item = item,
                                    onClick = { onOpenDetailsClick(item) },
                                    onLongClick = { quickActionItem = item },
                                )
                            }
                        }
                    }
                }
            }

            if (state.collections.isNotEmpty()) {
                item(key = "collections") {
                    ShelfSection(title = "Collections") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = TvDimens.SafeHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
                            modifier = Modifier.focusRestorer(),
                        ) {
                            items(
                                items = state.collections,
                                key = { "col-${it.id}" },
                            ) { collection ->
                                MediaPosterCard(
                                    item = collection,
                                    onClick = { onOpenDetailsClick(collection) },
                                )
                            }
                        }
                    }
                }
            }

            if (state.libraries.isNotEmpty()) {
                item(key = "libraries-row") {
                    ShelfSection(title = "Your Libraries") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = TvDimens.SafeHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
                            modifier = Modifier.focusRestorer(),
                        ) {
                            items(
                                items = state.libraries,
                                key = { "lib-${it.id}" },
                            ) { library ->
                                val isFirstFallback = !hasHero && !hasContinueWatching && library.id == state.libraries.first().id
                                LibraryBannerCard(
                                    library = library,
                                    onClick = { onLibraryClick(library) },
                                    modifier = if (isFirstFallback) {
                                        Modifier.focusRequester(contentFocusRequester)
                                    } else {
                                        Modifier
                                    },
                                )
                            }
                        }
                    }
                }
            }

            items(
                items = state.latestShelves,
                key = { "shelf-${it.library.id}" },
            ) { shelf ->
                ShelfSection(title = "Recently Added in ${shelf.library.name}") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = TvDimens.SafeHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
                        modifier = Modifier.focusRestorer(),
                    ) {
                        items(
                            items = shelf.items,
                            key = { "${shelf.library.id}-${it.id}" },
                        ) { item ->
                            MediaPosterCard(
                                item = item,
                                onClick = { onOpenDetailsClick(item) },
                                onLongClick = { quickActionItem = item },
                            )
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
                onPlay = { onPlayItemClick(item) },
                onOpenDetails = { onOpenDetailsClick(item) },
                onToggleFavorite = { viewModel.toggleFavorite(item) },
                onTogglePlayed = { viewModel.togglePlayed(item) },
                onGoToSeries = if (!item.seriesId.isNullOrBlank()) {
                    { onOpenDetailsClick(item) }
                } else {
                    null
                },
                onDismiss = { quickActionItem = null },
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun FeaturedHeroCarousel(
    items: List<MediaItem>,
    primaryActionFocusRequester: FocusRequester,
    onPlayClick: (MediaItem) -> Unit,
    onDetailsClick: (MediaItem) -> Unit,
) {
    val carouselState = rememberCarouselState()

    Carousel(
        itemCount = items.size,
        carouselState = carouselState,
        autoScrollDurationMillis = 8_000L,
        modifier = Modifier
            .fillMaxWidth()
            .height(312.dp),
        carouselIndicator = {
            CarouselDefaults.IndicatorRow(
                itemCount = items.size,
                activeItemIndex = carouselState.activeItemIndex,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = TvDimens.SafeHorizontal, bottom = 22.dp),
                spacing = 6.dp,
                indicator = { isActive ->
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (isActive) 22.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (isActive) Color.White else Color(0x66FFFFFF)),
                    )
                },
            )
        },
    ) { index ->
        val item = items[index]
        HeroSlide(
            item = item,
            primaryActionFocusRequester = primaryActionFocusRequester,
            onPlayClick = { onPlayClick(item) },
            onDetailsClick = { onDetailsClick(item) },
        )
    }
}

@Composable
private fun HeroSlide(
    item: MediaItem,
    primaryActionFocusRequester: FocusRequester,
    onPlayClick: () -> Unit,
    onDetailsClick: () -> Unit,
) {
    val artUrl = item.backdropUrl ?: item.imageUrl
    val ambientTint = rememberDynamicAmbientColor(imageUrl = artUrl)

    val kenBurnsTransition = rememberInfiniteTransition(label = "hero-parallax")
    val heroScale by kenBurnsTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "hero-scale",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        FullBleedBackdrop(
            imageUrl = artUrl,
            modifier = Modifier.fillMaxSize(),
            strongLeftScrim = true,
            ambientTint = ambientTint,
            imageScale = heroScale,
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = TvDimens.SafeHorizontal,
                    end = TvDimens.SafeHorizontal,
                    top = 56.dp,
                    bottom = 14.dp,
                )
                .widthIn(max = 540.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (!item.seriesName.isNullOrBlank()) {
                Text(
                    text = item.displaySubtitle ?: item.seriesName,
                    style = MaterialTheme.typography.labelLarge,
                    color = TvPalette.Primary,
                )
            }

            if (!item.logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.logoUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier
                        .height(58.dp)
                        .widthIn(max = 320.dp),
                )
            } else {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            MetadataPillRow(item = item)

            if (!item.overview.isNullOrBlank()) {
                Text(
                    text = item.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvPalette.OnSurface.copy(alpha = 0.84f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            item.resumeFraction?.let { fraction ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SimpleProgressBar(
                        fraction = fraction,
                        modifier = Modifier
                            .width(140.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                    )
                    item.remainingMinutes?.let { mins ->
                        Text(
                            text = "${formatMinutesShort(mins)} remaining",
                            style = MaterialTheme.typography.labelSmall,
                            color = TvPalette.OnSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val primaryLabel = when {
                    item.resumePositionMs > 0L -> "Resume"
                    item.type == MediaItemType.SERIES -> "View Episodes"
                    else -> "Watch Now"
                }
                PrimaryActionPill(
                    label = primaryLabel,
                    iconRes = if (item.type == MediaItemType.SERIES) R.drawable.ic_tv else R.drawable.ic_play_arrow,
                    onClick = onPlayClick,
                    modifier = Modifier.focusRequester(primaryActionFocusRequester),
                )
                SecondaryActionPill(
                    label = "Details",
                    iconRes = R.drawable.ic_info,
                    onClick = onDetailsClick,
                )
            }
        }
    }
}

@Composable
private fun ShelfSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TvPalette.OnSurface,
            modifier = Modifier.padding(start = TvDimens.SafeHorizontal),
        )
        content()
    }
}
