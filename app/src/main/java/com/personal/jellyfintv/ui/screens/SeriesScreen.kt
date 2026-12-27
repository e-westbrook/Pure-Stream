package com.personal.jellyfintv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Tab
import androidx.tv.material3.TabDefaults
import androidx.tv.material3.TabRow
import androidx.tv.material3.TabRowDefaults
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.personal.jellyfintv.R
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaPerson
import com.personal.jellyfintv.ui.state.SeriesViewModel
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette
import com.personal.jellyfintv.ui.theme.rememberDynamicAmbientColor
import kotlinx.coroutines.delay
import androidx.compose.ui.text.font.FontWeight

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SeriesScreen(
    viewModel: SeriesViewModel,
    onBack: () -> Unit,
    onEpisodeClick: (episode: MediaItem, restart: Boolean) -> Unit,
    onPersonClick: (MediaPerson) -> Unit,
    onSimilarClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val seriesItem = state.seriesItem
    val primaryPlayRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    var showOverviewDialog by remember { mutableStateOf(false) }
    val backdropUrl = seriesItem?.backdropUrl ?: seriesItem?.imageUrl
    val ambientTint = rememberDynamicAmbientColor(imageUrl = backdropUrl)

    LaunchedEffect(state.nextEpisode != null) {
        if (state.nextEpisode != null) {
            runCatching { primaryPlayRequester.requestFocus() }
            delay(40)
            listState.scrollToItem(0)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TvPalette.Background),
    ) {
        FullBleedBackdrop(
            imageUrl = backdropUrl,
            modifier = Modifier.fillMaxSize(),
            strongLeftScrim = true,
            ambientTint = ambientTint,
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = TvDimens.SafeVertical,
                bottom = 48.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "series-hero") {
                Column(
                    modifier = Modifier.padding(horizontal = TvDimens.SafeHorizontal),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TvIconCircleButton(
                        iconRes = R.drawable.ic_arrow_back,
                        contentDescription = "Back",
                        onClick = onBack,
                    )

                    Column(
                        modifier = Modifier.widthIn(max = 620.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!seriesItem?.logoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = seriesItem.logoUrl,
                                contentDescription = state.seriesName,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .height(58.dp)
                                    .widthIn(max = 360.dp),
                            )
                        } else {
                            Text(
                                text = state.seriesName,
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (seriesItem != null) {
                            MetadataPillRow(item = seriesItem)
                        }

                        if (!state.overview.isNullOrBlank()) {
                            ExpandableOverviewText(
                                text = state.overview.orEmpty(),
                                maxLines = 3,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TvPalette.OnSurface.copy(alpha = 0.90f),
                                onOpenDialog = { showOverviewDialog = true },
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            state.nextEpisode?.let { nextEp ->
                                val epCode = if (nextEp.seasonIndex != null && nextEp.episodeIndex != null) {
                                    "S${nextEp.seasonIndex} E${nextEp.episodeIndex}"
                                } else {
                                    nextEp.episodeIndex?.let { "E$it" }.orEmpty()
                                }
                                val ctaLabel = if (nextEp.resumePositionMs > 0L) {
                                    "Resume $epCode"
                                } else {
                                    "Play $epCode"
                                }
                                PrimaryActionPill(
                                    label = ctaLabel.trim(),
                                    iconRes = R.drawable.ic_play_arrow,
                                    onClick = { onEpisodeClick(nextEp, false) },
                                    modifier = Modifier.focusRequester(primaryPlayRequester),
                                )
                                if (nextEp.resumePositionMs > 0L) {
                                    SecondaryActionPill(
                                        label = "Restart",
                                        iconRes = R.drawable.ic_refresh,
                                        onClick = { onEpisodeClick(nextEp, true) },
                                    )
                                }
                            }
                            state.trailers.firstOrNull()?.let { trailer ->
                                SecondaryActionPill(
                                    label = "Trailer",
                                    iconRes = R.drawable.ic_movie,
                                    onClick = { onEpisodeClick(trailer, true) },
                                )
                            }
                            if (seriesItem != null) {
                                TvIconCircleButton(
                                    iconRes = if (seriesItem.isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border,
                                    contentDescription = if (seriesItem.isFavorite) "Remove Favorite" else "Mark Favorite",
                                    activeTint = if (seriesItem.isFavorite) Color(0xFFFF6B8A) else null,
                                    onClick = viewModel::toggleFavorite,
                                )
                                TvIconCircleButton(
                                    iconRes = if (seriesItem.isPlayed) R.drawable.ic_check_circle else R.drawable.ic_check,
                                    contentDescription = if (seriesItem.isPlayed) "Mark Unwatched" else "Mark Series Watched",
                                    activeTint = if (seriesItem.isPlayed) TvPalette.SuccessBadge else null,
                                    onClick = viewModel::toggleSeriesPlayed,
                                )
                            }
                        }
                    }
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

            if (state.isLoadingSeasons) {
                item(key = "loading-seasons") {
                    ShimmerBox(
                        modifier = Modifier
                            .padding(horizontal = TvDimens.SafeHorizontal)
                            .width(260.dp)
                            .height(36.dp),
                        cornerRadius = 8.dp,
                    )
                }
            } else if (state.seasons.isNotEmpty() || state.hasExtras) {
                item(key = "seasons-tabs") {
                    val totalSeasonTabs = state.seasons.size
                    val selectedIndex = if (state.isExtrasTabSelected) {
                        totalSeasonTabs
                    } else {
                        state.seasons.indexOfFirst { it.id == state.selectedTabId }.coerceAtLeast(0)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = TvDimens.SafeHorizontal),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TabRow(
                            selectedTabIndex = selectedIndex,
                            separator = { Spacer(modifier = Modifier.width(20.dp)) },
                            indicator = { tabPositions, doesTabRowHaveFocus ->
                                tabPositions.getOrNull(selectedIndex)?.let { currentTabPosition ->
                                    TabRowDefaults.UnderlinedIndicator(
                                        currentTabPosition = currentTabPosition,
                                        doesTabRowHaveFocus = doesTabRowHaveFocus,
                                        activeColor = TvPalette.Primary,
                                        inactiveColor = TvPalette.Primary.copy(alpha = 0.85f),
                                    )
                                }
                            },
                        ) {
                            state.seasons.forEachIndexed { index, season ->
                                Tab(
                                    selected = index == selectedIndex,
                                    onFocus = { viewModel.selectSeason(season.id, immediate = false) },
                                    onClick = { viewModel.selectSeason(season.id, immediate = true) },
                                    colors = TabDefaults.underlinedIndicatorTabColors(
                                        contentColor = TvPalette.OnSurfaceVariant,
                                        inactiveContentColor = TvPalette.OnSurfaceVariant.copy(alpha = 0.78f),
                                        selectedContentColor = TvPalette.Primary,
                                        focusedContentColor = Color.White,
                                        focusedSelectedContentColor = TvPalette.Primary,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_tv),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = season.name,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }

                            if (state.hasExtras) {
                                Tab(
                                    selected = state.isExtrasTabSelected,
                                    onFocus = { viewModel.selectExtrasTab() },
                                    onClick = { viewModel.selectExtrasTab() },
                                    colors = TabDefaults.underlinedIndicatorTabColors(
                                        contentColor = TvPalette.OnSurfaceVariant,
                                        inactiveContentColor = TvPalette.OnSurfaceVariant.copy(alpha = 0.78f),
                                        selectedContentColor = TvPalette.Primary,
                                        focusedContentColor = Color.White,
                                        focusedSelectedContentColor = TvPalette.Primary,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_video_library),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "Extras (${state.allExtras.size})",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }

                        if (!state.isExtrasTabSelected && state.episodes.isNotEmpty()) {
                            val allWatched = state.episodes.all { it.isPlayed }
                            SecondaryActionPill(
                                label = if (allWatched) "Mark Season Unwatched" else "Mark Season Watched",
                                iconRes = if (allWatched) R.drawable.ic_check_circle else R.drawable.ic_check,
                                onClick = { viewModel.markCurrentSeasonPlayed(!allWatched) },
                            )
                        }
                    }
                }
            }

            if (state.isExtrasTabSelected) {
                items(
                    items = state.allExtras,
                    key = { "extra-${it.id}" },
                ) { extra ->
                    val isTrailer = state.trailers.any { it.id == extra.id }
                    Box(modifier = Modifier.padding(horizontal = TvDimens.SafeHorizontal)) {
                        EpisodeListItem(
                            episode = extra,
                            overlineOverride = if (isTrailer) "TRAILER" else "EXTRA",
                            onClick = { onEpisodeClick(extra, true) },
                        )
                    }
                }
            } else if (state.isLoadingEpisodes) {
                items(3) {
                    ShimmerBox(
                        modifier = Modifier
                            .padding(horizontal = TvDimens.SafeHorizontal)
                            .fillMaxWidth()
                            .height(110.dp),
                        cornerRadius = 14.dp,
                    )
                }
            } else {
                items(
                    items = state.episodes,
                    key = { it.id },
                ) { episode ->
                    val isNextUp = episode.id == state.nextEpisode?.id
                    Box(modifier = Modifier.padding(horizontal = TvDimens.SafeHorizontal)) {
                        EpisodeListItem(
                            episode = episode,
                            isHighlighted = isNextUp,
                            onClick = { onEpisodeClick(episode, false) },
                            onLongClick = { viewModel.toggleEpisodePlayed(episode) },
                        )
                    }
                }
            }

            if (!seriesItem?.cast.isNullOrEmpty()) {
                item(key = "series-cast-row") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Cast & Crew",
                            style = MaterialTheme.typography.titleLarge,
                            color = TvPalette.OnSurface,
                            modifier = Modifier.padding(horizontal = TvDimens.SafeHorizontal),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = TvDimens.SafeHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.focusRestorer(),
                        ) {
                            items(seriesItem.cast, key = { "sperson-${it.id}" }) { person ->
                                PersonCard(
                                    person = person,
                                    onClick = { onPersonClick(person) },
                                )
                            }
                        }
                    }
                }
            }

            if (state.similar.isNotEmpty()) {
                item(key = "series-similar-row") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "More Like This",
                            style = MaterialTheme.typography.titleLarge,
                            color = TvPalette.OnSurface,
                            modifier = Modifier.padding(horizontal = TvDimens.SafeHorizontal),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = TvDimens.SafeHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
                            modifier = Modifier.focusRestorer(),
                        ) {
                            items(state.similar, key = { "ssim-${it.id}" }) { item ->
                                MediaPosterCard(
                                    item = item,
                                    onClick = { onSimilarClick(item) },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showOverviewDialog && !state.overview.isNullOrBlank()) {
            FullTextReaderDialog(
                title = state.seriesName,
                subtitle = seriesItem?.year?.toString(),
                body = state.overview.orEmpty(),
                onDismiss = { showOverviewDialog = false },
            )
        }
    }
}

@Composable
private fun EpisodeListItem(
    episode: MediaItem,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    overlineOverride: String? = null,
    isHighlighted: Boolean = false,
) {
    var isFocused by remember { mutableStateOf(false) }
    val numberPrefix = overlineOverride ?: buildList {
        episode.episodeIndex?.let { add("EPISODE $it") }
        if (isHighlighted && !episode.isPlayed) add("NEXT UP")
    }.joinToString(" • ").ifBlank { null }

    val metaParts = buildList {
        episode.runTimeMinutes?.let { add(formatMinutesShort(it)) }
        episode.remainingMinutes?.let { add("${formatMinutesShort(it)} left") }
    }

    ListItem(
        selected = isHighlighted,
        onClick = onClick,
        onLongClick = onLongClick,
        shape = ListItemDefaults.shape(shape = RoundedCornerShape(14.dp)),
        scale = ListItemDefaults.scale(focusedScale = 1.02f),
        colors = ListItemDefaults.colors(
            containerColor = TvPalette.SurfaceContainer.copy(alpha = 0.85f),
            selectedContainerColor = TvPalette.PrimaryContainer.copy(alpha = 0.45f),
            contentColor = TvPalette.OnSurface,
            focusedContainerColor = TvPalette.SurfaceContainerHigh,
            focusedContentColor = Color.White,
        ),
        border = ListItemDefaults.border(
            border = Border(
                border = BorderStroke(
                    1.dp,
                    if (isHighlighted) TvPalette.Primary.copy(alpha = 0.5f) else Color(0x14FFFFFF),
                ),
                shape = RoundedCornerShape(14.dp),
            ),
            focusedBorder = Border(
                border = BorderStroke(TvDimens.FocusBorderWidth, TvPalette.FocusRing),
                shape = RoundedCornerShape(14.dp),
            ),
        ),
        glow = ListItemDefaults.glow(
            focusedGlow = Glow(elevationColor = TvPalette.FocusGlow, elevation = 12.dp),
        ),
        modifier = Modifier.onFocusChanged { isFocused = it.isFocused },
        leadingContent = {
            Box(
                modifier = Modifier
                    .width(184.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(TvPalette.SurfaceContainerLow),
            ) {
                val thumb = episode.imageUrl ?: episode.backdropUrl
                if (!thumb.isNullOrBlank()) {
                    AsyncImage(
                        model = thumb,
                        contentDescription = episode.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    PlaceholderArt(title = episode.title)
                }

                episode.resumeFraction?.let { fraction ->
                    CardProgressStrip(
                        fraction = fraction,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(4.dp),
                    )
                }
            }
        },
        overlineContent = if (numberPrefix != null || metaParts.isNotEmpty()) {
            {
                Text(
                    text = listOfNotNull(numberPrefix, metaParts.joinToString(" • ").ifBlank { null })
                        .joinToString("  •  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = TvPalette.Primary,
                )
            }
        } else {
            null
        },
        headlineContent = {
            Text(
                text = episode.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (isFocused) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier,
            )
        },
        supportingContent = if (!episode.overview.isNullOrBlank()) {
            {
                Text(
                    text = episode.overview,
                    style = MaterialTheme.typography.bodySmall,
                    color = TvPalette.OnSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            null
        },
        trailingContent = if (episode.isPlayed) {
            {
                MetaBadge(
                    text = "WATCHED",
                    containerColor = TvPalette.SuccessBadge.copy(alpha = 0.2f),
                    contentColor = TvPalette.SuccessBadge,
                )
            }
        } else {
            null
        },
    )
}
