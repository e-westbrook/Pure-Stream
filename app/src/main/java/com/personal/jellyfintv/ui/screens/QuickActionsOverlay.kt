package com.personal.jellyfintv.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaItemType
import com.personal.jellyfintv.ui.theme.TvPalette
import kotlinx.coroutines.delay

/**
 * TV modal action sheet triggered by long-pressing OK on any Home or Library media card.
 */
@Composable
fun QuickActionsOverlay(
    item: MediaItem,
    onPlay: () -> Unit,
    onOpenDetails: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePlayed: () -> Unit,
    onDismiss: () -> Unit,
    onGoToSeries: (() -> Unit)? = null,
) {
    val firstRequester = remember { FocusRequester() }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(item.id) {
        delay(50)
        runCatching { firstRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB305060A)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(380.dp)
                .background(TvPalette.DrawerContainer, RoundedCornerShape(18.dp))
                .padding(22.dp)
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 2,
            )
            item.displaySubtitle?.let { sub ->
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = TvPalette.OnSurfaceVariant,
                )
            }

            if (item.type != MediaItemType.SERIES && item.type != MediaItemType.COLLECTION) {
                QuickActionRow(
                    label = if (item.resumePositionMs > 0L) "Resume Playback" else "Play Now",
                    onClick = {
                        onDismiss()
                        onPlay()
                    },
                    modifier = Modifier.focusRequester(firstRequester),
                )
            }
            QuickActionRow(
                label = "Open Details",
                onClick = {
                    onDismiss()
                    onOpenDetails()
                },
                modifier = if (item.type == MediaItemType.SERIES || item.type == MediaItemType.COLLECTION) {
                    Modifier.focusRequester(firstRequester)
                } else {
                    Modifier
                },
            )
            if (item.type == MediaItemType.EPISODE && onGoToSeries != null) {
                QuickActionRow(
                    label = "Go to Series",
                    onClick = {
                        onDismiss()
                        onGoToSeries()
                    },
                )
            }
            if (item.type != MediaItemType.COLLECTION) {
                QuickActionRow(
                    label = if (item.isFavorite) "Remove from Favorites" else "Add to Favorites",
                    onClick = {
                        onToggleFavorite()
                        onDismiss()
                    },
                )
                QuickActionRow(
                    label = if (item.isPlayed) "Mark Unwatched" else "Mark Watched",
                    onClick = {
                        onTogglePlayed()
                        onDismiss()
                    },
                )
            }
            QuickActionRow(
                label = "Cancel",
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun QuickActionRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        selected = false,
        onClick = onClick,
        shape = ListItemDefaults.shape(shape = RoundedCornerShape(10.dp)),
        colors = ListItemDefaults.colors(
            containerColor = TvPalette.SurfaceContainer,
            contentColor = TvPalette.OnSurface,
            focusedContainerColor = TvPalette.FocusRing,
            focusedContentColor = Color(0xFF0C1018),
        ),
        border = ListItemDefaults.border(
            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(10.dp)),
        ),
        headlineContent = { Text(label, style = MaterialTheme.typography.bodyLarge) },
        modifier = modifier.fillMaxWidth(),
    )
}
