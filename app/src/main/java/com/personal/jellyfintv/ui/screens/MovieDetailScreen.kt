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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.CompactCard
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.FilterChipDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.personal.jellyfintv.R
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaPerson
import com.personal.jellyfintv.data.model.PlaybackDetails
import com.personal.jellyfintv.ui.state.MovieDetailViewModel
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette
import com.personal.jellyfintv.ui.theme.rememberDynamicAmbientColor
import kotlinx.coroutines.delay

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun MovieDetailScreen(
    viewModel: MovieDetailViewModel,
    onBack: () -> Unit,
    onPlayClick: (item: MediaItem, audioIdx: Int?, subIdx: Int?, restart: Boolean) -> Unit,
    onPersonClick: (MediaPerson) -> Unit,
    onSimilarClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val movie = state.movie
    val primaryPlayRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    var showOverviewDialog by remember { mutableStateOf(false) }
    val backdropUrl = movie?.backdropUrl ?: movie?.imageUrl
    val ambientTint = rememberDynamicAmbientColor(imageUrl = backdropUrl)

    LaunchedEffect(movie != null) {
        if (movie != null) {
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
            verticalArrangement = Arrangement.spacedBy(26.dp),
        ) {
            item(key = "movie-hero") {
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
                        if (!movie?.logoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = movie.logoUrl,
                                contentDescription = state.movieTitle,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .height(58.dp)
                                    .widthIn(max = 360.dp),
                            )
                        } else {
                            Text(
                                text = state.movieTitle,
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (!movie?.tagline.isNullOrBlank()) {
                            Text(
                                text = movie.tagline.orEmpty(),
                                style = MaterialTheme.typography.titleSmall.copy(fontStyle = FontStyle.Italic),
                                color = TvPalette.Primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (movie != null) {
                            MetadataPillRow(item = movie)
                            TechBadgeRow(badges = movie.technicalBadges)
                        }

                        if (!movie?.overview.isNullOrBlank()) {
                            ExpandableOverviewText(
                                text = movie.overview.orEmpty(),
                                maxLines = 3,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TvPalette.OnSurface.copy(alpha = 0.90f),
                                onOpenDialog = { showOverviewDialog = true },
                            )
                        }

                        movie?.resumeFraction?.let { fraction ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SimpleProgressBar(
                                    fraction = fraction,
                                    modifier = Modifier
                                        .width(180.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                )
                                movie.remainingMinutes?.let { mins ->
                                    Text(
                                        text = "${formatMinutesShort(mins)} remaining",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TvPalette.OnSurfaceVariant,
                                    )
                                }
                            }
                        }

                        if (movie != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PrimaryActionPill(
                                    label = if (movie.resumePositionMs > 0L) "Resume" else "Play Movie",
                                    iconRes = R.drawable.ic_play_arrow,
                                    onClick = {
                                        onPlayClick(
                                            movie,
                                            state.selectedAudioIndex,
                                            state.selectedSubtitleIndex,
                                            false,
                                        )
                                    },
                                    modifier = Modifier.focusRequester(primaryPlayRequester),
                                )
                                if (movie.resumePositionMs > 0L) {
                                    SecondaryActionPill(
                                        label = "Restart",
                                        iconRes = R.drawable.ic_refresh,
                                        onClick = {
                                            onPlayClick(
                                                movie,
                                                state.selectedAudioIndex,
                                                state.selectedSubtitleIndex,
                                                true,
                                            )
                                        },
                                    )
                                }
                                state.trailers.firstOrNull()?.let { trailer ->
                                    SecondaryActionPill(
                                        label = "Trailer",
                                        iconRes = R.drawable.ic_movie,
                                        onClick = { onPlayClick(trailer, null, null, true) },
                                    )
                                }
                                TvIconCircleButton(
                                    iconRes = if (movie.isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border,
                                    contentDescription = if (movie.isFavorite) "Remove Favorite" else "Mark Favorite",
                                    activeTint = if (movie.isFavorite) Color(0xFFFF6B8A) else null,
                                    onClick = viewModel::toggleFavorite,
                                )
                                TvIconCircleButton(
                                    iconRes = if (movie.isPlayed) R.drawable.ic_check_circle else R.drawable.ic_check,
                                    contentDescription = if (movie.isPlayed) "Mark Unwatched" else "Mark Watched",
                                    activeTint = if (movie.isPlayed) TvPalette.SuccessBadge else null,
                                    onClick = viewModel::togglePlayed,
                                )
                            }
                        }
                    }
                }
            }

            // Pre-play Audio & Subtitle track selectors
            if (movie != null && (movie.audioStreams.size > 1 || movie.subtitleStreams.isNotEmpty())) {
                item(key = "preplay-streams") {
                    Column(
                        modifier = Modifier.padding(horizontal = TvDimens.SafeHorizontal),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (movie.audioStreams.size > 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Audio",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TvPalette.OnSurfaceVariant,
                                    modifier = Modifier.width(72.dp),
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(movie.audioStreams, key = { "au-${it.index}" }) { opt ->
                                        FilterChip(
                                            selected = state.selectedAudioIndex == opt.index,
                                            onClick = { viewModel.selectAudioStream(opt.index) },
                                            colors = streamChipColors(),
                                        ) {
                                            Text(opt.label, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                        if (movie.subtitleStreams.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Subtitles",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TvPalette.OnSurfaceVariant,
                                    modifier = Modifier.width(72.dp),
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item(key = "sub-none") {
                                        FilterChip(
                                            selected = state.selectedSubtitleIndex == PlaybackDetails.SUBTITLE_OFF_INDEX ||
                                                state.selectedSubtitleIndex == null,
                                            onClick = { viewModel.selectSubtitleStream(PlaybackDetails.SUBTITLE_OFF_INDEX) },
                                            colors = streamChipColors(),
                                        ) {
                                            Text("Off", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    items(movie.subtitleStreams, key = { "su-${it.index}" }) { opt ->
                                        FilterChip(
                                            selected = state.selectedSubtitleIndex == opt.index,
                                            onClick = { viewModel.selectSubtitleStream(opt.index) },
                                            colors = streamChipColors(),
                                        ) {
                                            Text(opt.label, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.isLoading && movie == null) {
                item(key = "loading") {
                    LibraryGridSkeleton(modifier = Modifier.padding(horizontal = TvDimens.SafeHorizontal))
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

            val bonusItems = state.trailers + state.extras
            if (bonusItems.isNotEmpty()) {
                item(key = "extras-row") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Extras & Special Features",
                            style = MaterialTheme.typography.titleLarge,
                            color = TvPalette.OnSurface,
                            modifier = Modifier.padding(horizontal = TvDimens.SafeHorizontal),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = TvDimens.SafeHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
                            modifier = Modifier.focusRestorer(),
                        ) {
                            items(
                                items = bonusItems,
                                key = { "extra-${it.id}" },
                            ) { extra ->
                                ExtraFeatureCard(
                                    item = extra,
                                    isTrailer = state.trailers.any { it.id == extra.id },
                                    onClick = { onPlayClick(extra, null, null, false) },
                                )
                            }
                        }
                    }
                }
            }

            if (!movie?.cast.isNullOrEmpty()) {
                item(key = "cast-row") {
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
                            items(
                                items = movie.cast,
                                key = { "person-${it.id}" },
                            ) { person ->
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
                item(key = "similar-row") {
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
                            items(
                                items = state.similar,
                                key = { "sim-${it.id}" },
                            ) { similar ->
                                MediaPosterCard(
                                    item = similar,
                                    onClick = { onSimilarClick(similar) },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showOverviewDialog && movie != null && !movie.overview.isNullOrBlank()) {
            FullTextReaderDialog(
                title = movie.title,
                subtitle = movie.year?.toString(),
                body = movie.overview.orEmpty(),
                onDismiss = { showOverviewDialog = false },
            )
        }
    }
}

@Composable
fun ExtraFeatureCard(
    item: MediaItem,
    isTrailer: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val meta = buildList {
        if (isTrailer) add("Trailer") else add("Extra")
        item.runTimeMinutes?.let { add(formatMinutesShort(it)) }
    }.joinToString(" • ")

    CompactCard(
        onClick = onClick,
        shape = CardDefaults.shape(shape = RoundedCornerShape(12.dp)),
        scale = CardDefaults.scale(focusedScale = 1.06f),
        colors = CardDefaults.compactCardColors(
            containerColor = TvPalette.SurfaceContainer,
            contentColor = TvPalette.OnSurface,
        ),
        border = CardDefaults.border(
            border = Border(BorderStroke(1.dp, Color(0x1AFFFFFF)), shape = RoundedCornerShape(12.dp)),
            focusedBorder = Border(BorderStroke(TvDimens.FocusBorderWidth, TvPalette.FocusRing), shape = RoundedCornerShape(12.dp)),
        ),
        glow = CardDefaults.glow(
            focusedGlow = Glow(elevationColor = TvPalette.FocusGlow, elevation = 14.dp),
        ),
        scrimBrush = Brush.verticalGradient(
            0f to Color.Transparent,
            0.45f to Color(0x33080A10),
            1f to Color(0xEA080A10),
        ),
        modifier = modifier
            .width(248.dp)
            .aspectRatio(16f / 9f)
            .onFocusChanged { isFocused = it.isFocused },
        image = {
            val art = item.imageUrl ?: item.backdropUrl
            if (!art.isNullOrBlank()) {
                AsyncImage(
                    model = art,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                PlaceholderArt(title = item.title)
            }
            item.resumeFraction?.let { fraction ->
                CardProgressStrip(
                    fraction = fraction,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(4.dp),
                )
            }
        },
        title = {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .then(if (isFocused) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier),
            )
        },
        subtitle = {
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = TvPalette.Primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
            )
        },
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun streamChipColors() = FilterChipDefaults.colors(
    containerColor = Color(0xCC131722),
    contentColor = Color(0xFFF0F3FA),
    selectedContainerColor = TvPalette.PrimaryContainer,
    selectedContentColor = TvPalette.Primary,
    focusedContainerColor = TvPalette.FocusRing,
    focusedContentColor = Color(0xFF0C1018),
    focusedSelectedContainerColor = TvPalette.FocusRing,
    focusedSelectedContentColor = Color(0xFF0C1018),
)
