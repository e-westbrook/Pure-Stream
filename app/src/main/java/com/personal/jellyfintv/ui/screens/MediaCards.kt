package com.personal.jellyfintv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardContainerDefaults
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.CompactCard
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.StandardCardContainer
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.personal.jellyfintv.R
import com.personal.jellyfintv.data.model.LibraryView
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaPerson
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette
import java.util.Locale

/**
 * Official Material 3 TV StandardCardContainer hosting a 2:3 poster Card with marquee focus title
 * and optional long-press quick actions menu support.
 */
@Composable
fun MediaPosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 152.dp,
    onFocused: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    var isFocused by remember { mutableStateOf(false) }
    val subtitleText = remember(item.year, item.communityRating, item.type, item.childCount) {
        buildList {
            if (item.type == com.personal.jellyfintv.data.model.MediaItemType.COLLECTION) {
                item.displaySubtitle?.let { add(it) }
            } else {
                item.year?.let { add(it.toString()) }
                item.communityRating?.takeIf { it > 0f }?.let {
                    add("★ ${String.format(Locale.US, "%.1f", it)}")
                }
            }
        }.joinToString(" • ")
    }

    val accessibilityLabel = buildString {
        append(item.title)
        if (item.isFavorite) append(", Favorite")
        if (item.isPlayed) append(", Watched")
    }

    StandardCardContainer(
        modifier = modifier.width(cardWidth),
        contentColor = CardContainerDefaults.contentColor(
            contentColor = TvPalette.OnSurface.copy(alpha = 0.88f),
            focusedContentColor = Color.White,
        ),
        imageCard = { interactionSource ->
            Card(
                onClick = onClick,
                onLongClick = onLongClick,
                interactionSource = interactionSource,
                shape = CardDefaults.shape(shape = RoundedCornerShape(12.dp)),
                scale = CardDefaults.scale(focusedScale = 1.07f),
                colors = CardDefaults.colors(containerColor = TvPalette.SurfaceContainer),
                border = CardDefaults.border(
                    border = Border(
                        border = BorderStroke(1.dp, Color(0x1AFFFFFF)),
                        shape = RoundedCornerShape(12.dp),
                    ),
                    focusedBorder = Border(
                        border = BorderStroke(TvDimens.FocusBorderWidth, TvPalette.FocusRing),
                        shape = RoundedCornerShape(12.dp),
                    ),
                ),
                glow = CardDefaults.glow(
                    focusedGlow = Glow(elevationColor = TvPalette.FocusGlow, elevation = 14.dp),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .semantics { contentDescription = accessibilityLabel }
                    .onFocusChanged {
                        isFocused = it.isFocused
                        if (it.isFocused) onFocused?.invoke()
                    },
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val image = item.imageUrl ?: item.backdropUrl
                    if (!image.isNullOrBlank()) {
                        AsyncImage(
                            model = image,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        PlaceholderArt(title = item.title, genreHint = item.genres.firstOrNull())
                    }

                    if (item.isFavorite) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .size(22.dp)
                                .background(Color(0xCC0D1017), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_favorite),
                                contentDescription = "Favorite",
                                tint = Color(0xFFFF6B8A),
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }

                    if (item.isPlayed) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(22.dp)
                                .background(Color(0xCC0D1017), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = "Played",
                                tint = TvPalette.SuccessBadge,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    item.primaryQualityBadge?.let { quality ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(
                                    end = 6.dp,
                                    bottom = if (item.resumeFraction != null) 10.dp else 6.dp,
                                )
                                .background(Color(0xC80A0E17), RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = quality,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.4.sp,
                                ),
                                color = Color.White,
                            )
                        }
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
                }
            }
        },
        title = {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .then(if (isFocused) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier),
            )
        },
        subtitle = {
            if (subtitleText.isNotEmpty()) {
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xC2E4E7F0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}

/**
 * Official Material 3 TV CompactCard for 16:9 Continue Watching / Next Up tiles.
 */
@Composable
fun ContinueWatchingCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 256.dp,
    onFocused: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    var isFocused by remember { mutableStateOf(false) }
    val primaryTitle = item.seriesName?.takeIf { it.isNotBlank() } ?: item.title
    val secondaryMeta = remember(item) {
        buildList {
            if (!item.seriesName.isNullOrBlank() && item.seasonIndex != null && item.episodeIndex != null) {
                add("S${item.seasonIndex} E${item.episodeIndex}")
            } else {
                item.year?.let { add(it.toString()) }
            }
            item.remainingMinutes?.let { add("${formatMinutesShort(it)} left") }
                ?: if (item.resumePositionMs == 0L && item.title != primaryTitle) add(item.title) else null
        }.joinToString(" • ")
    }

    CompactCard(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = CardDefaults.shape(shape = RoundedCornerShape(12.dp)),
        scale = CardDefaults.scale(focusedScale = 1.06f),
        colors = CardDefaults.compactCardColors(
            containerColor = TvPalette.SurfaceContainer,
            contentColor = TvPalette.OnSurface,
        ),
        border = CardDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, Color(0x1AFFFFFF)),
                shape = RoundedCornerShape(12.dp),
            ),
            focusedBorder = Border(
                border = BorderStroke(TvDimens.FocusBorderWidth, TvPalette.FocusRing),
                shape = RoundedCornerShape(12.dp),
            ),
        ),
        glow = CardDefaults.glow(
            focusedGlow = Glow(elevationColor = TvPalette.FocusGlow, elevation = 14.dp),
        ),
        scrimBrush = Brush.verticalGradient(
            0f to Color.Transparent,
            0.42f to Color(0x33080A10),
            1f to Color(0xEA080A10),
        ),
        modifier = modifier
            .width(cardWidth)
            .aspectRatio(16f / 9f)
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocused?.invoke()
            },
        image = {
            val art = item.backdropUrl ?: item.imageUrl
            if (!art.isNullOrBlank()) {
                AsyncImage(
                    model = art,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                PlaceholderArt(title = item.title, genreHint = item.genres.firstOrNull())
            }
            item.resumeFraction?.let { frac ->
                CardProgressStrip(
                    fraction = frac,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(4.dp),
                )
            }
        },
        title = {
            Text(
                text = primaryTitle,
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
            if (secondaryMeta.isNotEmpty()) {
                Text(
                    text = secondaryMeta,
                    style = MaterialTheme.typography.bodySmall,
                    color = TvPalette.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }
        },
    )
}

/**
 * Official Material 3 TV CompactCard for quick library tiles.
 */
@Composable
fun LibraryBannerCard(
    library: LibraryView,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 232.dp,
) {
    CompactCard(
        onClick = onClick,
        shape = CardDefaults.shape(shape = RoundedCornerShape(14.dp)),
        scale = CardDefaults.scale(focusedScale = 1.06f),
        colors = CardDefaults.compactCardColors(
            containerColor = TvPalette.SurfaceContainerHigh,
            contentColor = Color.White,
        ),
        border = CardDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, Color(0x1FFFFFFF)),
                shape = RoundedCornerShape(14.dp),
            ),
            focusedBorder = Border(
                border = BorderStroke(TvDimens.FocusBorderWidth, TvPalette.FocusRing),
                shape = RoundedCornerShape(14.dp),
            ),
        ),
        glow = CardDefaults.glow(
            focusedGlow = Glow(elevationColor = TvPalette.FocusGlow, elevation = 14.dp),
        ),
        scrimBrush = Brush.verticalGradient(
            0f to Color(0x3310131C),
            1f to Color(0xE60A0C12),
        ),
        modifier = modifier
            .width(cardWidth)
            .aspectRatio(16f / 9f),
        image = {
            val art = library.backdropUrl ?: library.imageUrl
            if (!art.isNullOrBlank()) {
                AsyncImage(
                    model = art,
                    contentDescription = library.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            ) {
                Icon(
                    painter = painterResource(libraryIconRes(library.collectionType)),
                    contentDescription = null,
                    tint = TvPalette.Primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = library.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
    )
}

/**
 * Clickable Cast & Crew card routing to the Person / Filmography screen.
 */
@Composable
fun PersonCard(
    person: MediaPerson,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }

    StandardCardContainer(
        modifier = modifier.width(124.dp),
        contentColor = CardContainerDefaults.contentColor(
            contentColor = TvPalette.OnSurface.copy(alpha = 0.9f),
            focusedContentColor = Color.White,
        ),
        imageCard = { interactionSource ->
            Card(
                onClick = onClick,
                interactionSource = interactionSource,
                shape = CardDefaults.shape(shape = RoundedCornerShape(12.dp)),
                scale = CardDefaults.scale(focusedScale = 1.06f),
                colors = CardDefaults.colors(containerColor = TvPalette.SurfaceContainer),
                border = CardDefaults.border(
                    border = Border(BorderStroke(1.dp, Color(0x14FFFFFF)), shape = RoundedCornerShape(12.dp)),
                    focusedBorder = Border(BorderStroke(TvDimens.FocusBorderWidth, TvPalette.FocusRing), shape = RoundedCornerShape(12.dp)),
                ),
                glow = CardDefaults.glow(
                    focusedGlow = Glow(elevationColor = TvPalette.FocusGlow, elevation = 12.dp),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .onFocusChanged { isFocused = it.isFocused },
            ) {
                if (!person.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = person.imageUrl,
                        contentDescription = person.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    PlaceholderArt(title = person.name)
                }
            }
        },
        title = {
            Text(
                text = person.name,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .then(if (isFocused) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier),
            )
        },
        subtitle = {
            if (!person.role.isNullOrBlank()) {
                Text(
                    text = person.role,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xC2E4E7F0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}

@Composable
fun CardProgressStrip(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.background(TvPalette.ProgressTrack)) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(TvPalette.Primary),
        )
    }
}

@Composable
fun PlaceholderArt(
    title: String,
    modifier: Modifier = Modifier,
    genreHint: String? = null,
) {
    val accentPair = remember(title, genreHint) {
        val hash = ((genreHint ?: title).hashCode() and 0x7FFFFFFF) % 4
        when (hash) {
            0 -> Color(0xFF263352) to Color(0xFF131826)
            1 -> Color(0xFF3A2742) to Color(0xFF17131F)
            2 -> Color(0xFF203A3D) to Color(0xFF111A1E)
            else -> Color(0xFF3B3126) to Color(0xFF181512)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(accentPair.first, accentPair.second))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_movie),
                contentDescription = null,
                tint = Color(0x66FFFFFF),
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = title.take(2).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = Color(0xCCFFFFFF),
            )
        }
    }
}
