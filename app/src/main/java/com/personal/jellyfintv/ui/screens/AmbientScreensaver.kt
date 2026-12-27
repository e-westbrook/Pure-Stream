package com.personal.jellyfintv.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette
import kotlinx.coroutines.delay
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

/**
 * Full-screen Google TV ambient art & clock slideshow dismissed by any D-pad button.
 */
@Composable
fun AmbientScreensaverOverlay(
    items: List<MediaItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backdrops = remember(items) {
        items.filter { !it.backdropUrl.isNullOrBlank() }.ifEmpty { items }
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(backdrops.size) {
        if (backdrops.size <= 1) return@LaunchedEffect
        while (true) {
            delay(14_000L)
            currentIndex = (currentIndex + 1) % backdrops.size
        }
    }

    val kenBurns = rememberInfiniteTransition(label = "ambient-kb")
    val scale by kenBurns.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ambient-scale",
    )

    val activeItem = backdrops.getOrNull(currentIndex)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    onDismiss()
                    true
                } else {
                    false
                }
            },
    ) {
        Crossfade(
            targetState = activeItem,
            animationSpec = tween(1_200),
            label = "ambient-crossfade",
            modifier = Modifier.fillMaxSize(),
        ) { item ->
            val art = item?.backdropUrl ?: item?.imageUrl
            if (!art.isNullOrBlank()) {
                AsyncImage(
                    model = art,
                    contentDescription = item?.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x44000000),
                        0.55f to Color(0x33000000),
                        1f to Color(0xCC06070B),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = TvDimens.SafeHorizontal, vertical = TvDimens.SafeVertical + 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (activeItem != null) {
                Text(
                    text = activeItem.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                )
                activeItem.displaySubtitle?.let { sub ->
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xCCFFFFFF),
                    )
                }
            }
            Text(
                text = "Press any button to return",
                style = MaterialTheme.typography.bodySmall,
                color = TvPalette.OnSurfaceVariant,
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = TvDimens.SafeHorizontal, vertical = TvDimens.SafeVertical + 12.dp),
        ) {
            LiveClockText(color = Color.White)
        }
    }
}
