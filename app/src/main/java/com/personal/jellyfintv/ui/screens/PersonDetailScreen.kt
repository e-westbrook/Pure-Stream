package com.personal.jellyfintv.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.personal.jellyfintv.R
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.ui.state.PersonDetailViewModel
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette
import com.personal.jellyfintv.ui.theme.rememberDynamicAmbientColor
import kotlinx.coroutines.delay

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PersonDetailScreen(
    viewModel: PersonDetailViewModel,
    onBack: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onPlayItemClick: ((MediaItem) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val person = state.person
    val ambientTint = rememberDynamicAmbientColor(imageUrl = person?.imageUrl)
    val firstCardRequester = remember { FocusRequester() }
    var showBioDialog by remember { mutableStateOf(false) }
    var quickActionItem by remember { mutableStateOf<MediaItem?>(null) }
    var requestedInitialFocus by remember { mutableStateOf(false) }

    LaunchedEffect(person?.items?.isNotEmpty()) {
        if (!requestedInitialFocus && person?.items?.isNotEmpty() == true) {
            requestedInitialFocus = true
            delay(50)
            runCatching { firstCardRequester.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TvPalette.Background),
    ) {
        // Lightweight GPU-only dynamic ambient wash derived from the person's portrait.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            ambientTint.copy(alpha = 0.55f),
                            TvPalette.Background,
                        ),
                        radius = 1200f,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = TvDimens.SafeHorizontal,
                    end = TvDimens.SafeHorizontal,
                    top = TvDimens.SafeVertical,
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TvIconCircleButton(
                    iconRes = R.drawable.ic_arrow_back,
                    contentDescription = "Back",
                    onClick = onBack,
                )

                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TvPalette.SurfaceContainer),
                ) {
                    if (!person?.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = person.imageUrl,
                            contentDescription = state.personName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        PlaceholderArt(title = state.personName)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = state.personName,
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                    )
                    if (!person?.overview.isNullOrBlank()) {
                        ExpandableOverviewText(
                            text = person.overview.orEmpty(),
                            maxLines = 4,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvPalette.OnSurfaceVariant,
                            linkLabel = "Read full biography",
                            onOpenDialog = { showBioDialog = true },
                        )
                    }
                    if (person != null) {
                        val countLabel = if (person.items.size == 1) {
                            "1 title in your library"
                        } else {
                            "${person.items.size} titles in your library"
                        }
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = TvPalette.Primary,
                        )
                    }
                }
            }

            when {
                state.isLoading -> LibraryGridSkeleton()
                !state.errorMessage.isNullOrBlank() -> EmptyStateBanner(
                    iconRes = R.drawable.ic_info,
                    title = "Couldn't load profile",
                    message = state.errorMessage.orEmpty(),
                    actionLabel = "Retry",
                    onAction = viewModel::load,
                )
                person != null && person.items.isEmpty() -> EmptyStateBanner(
                    iconRes = R.drawable.ic_person,
                    title = "No matching titles",
                    message = "No movies or TV shows featuring ${state.personName} were found in your library.",
                )
                person != null -> {
                    Spacer(modifier = Modifier.height(2.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
                        verticalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 40.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .focusRestorer(firstCardRequester),
                    ) {
                        itemsIndexed(person.items, key = { _, item -> "pf-${item.id}" }) { index, item ->
                            MediaPosterCard(
                                item = item,
                                onClick = { onItemClick(item) },
                                onLongClick = { quickActionItem = item },
                                modifier = if (index == 0) {
                                    Modifier.focusRequester(firstCardRequester)
                                } else {
                                    Modifier
                                },
                            )
                        }
                    }
                }
            }
        }

        if (showBioDialog && person != null && !person.overview.isNullOrBlank()) {
            FullTextReaderDialog(
                title = state.personName,
                subtitle = "Biography",
                body = person.overview.orEmpty(),
                onDismiss = { showBioDialog = false },
            )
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
