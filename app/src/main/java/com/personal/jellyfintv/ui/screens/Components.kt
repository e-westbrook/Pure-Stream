package com.personal.jellyfintv.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette

@Composable
fun FullBleedBackdrop(
    imageUrl: String?,
    modifier: Modifier = Modifier,
    strongLeftScrim: Boolean = true,
    ambientTint: Color = TvPalette.Background,
    imageScale: Float = 1f,
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .background(TvPalette.Background)
            .clipToBounds(),
    ) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .crossfade(350)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayerScale(imageScale),
            )
        }
        if (strongLeftScrim) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to ambientTint.copy(alpha = 0.90f),
                            0.38f to ambientTint.copy(alpha = 0.56f),
                            0.72f to ambientTint.copy(alpha = 0.14f),
                            1f to Color.Transparent,
                        ),
                    ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to TvPalette.Background.copy(alpha = 0.22f),
                        0.45f to Color.Transparent,
                        0.82f to ambientTint.copy(alpha = 0.80f),
                        1f to TvPalette.Background,
                    ),
                ),
        )
    }
}

private fun Modifier.graphicsLayerScale(scale: Float): Modifier =
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }

/**
 * Shimmer skeleton block for smooth perceived loading instead of plain "Loading..." text.
 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer-offset",
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            TvPalette.SurfaceContainer,
            TvPalette.SurfaceContainerHigh,
            TvPalette.SurfaceContainer,
        ),
        start = Offset(translate, 0f),
        end = Offset(translate + 320f, 180f),
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush),
    )
}

@Composable
fun HomeLoadingSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TvPalette.Background)
            .padding(horizontal = TvDimens.SafeHorizontal, vertical = TvDimens.TopBarHeight + 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ShimmerBox(modifier = Modifier.width(340.dp).height(44.dp), cornerRadius = 10.dp)
            ShimmerBox(modifier = Modifier.width(240.dp).height(18.dp), cornerRadius = 6.dp)
            ShimmerBox(modifier = Modifier.width(460.dp).height(34.dp), cornerRadius = 8.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ShimmerBox(modifier = Modifier.width(128.dp).height(44.dp), cornerRadius = 24.dp)
                ShimmerBox(modifier = Modifier.width(116.dp).height(44.dp), cornerRadius = 24.dp)
            }
        }
        ShimmerBox(modifier = Modifier.width(180.dp).height(24.dp), cornerRadius = 6.dp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap)) {
            items(4) {
                ShimmerBox(modifier = Modifier.width(256.dp).aspectRatio(16f / 9f))
            }
        }
    }
}

@Composable
fun LibraryGridSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
    ) {
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap)) {
                repeat(5) {
                    ShimmerBox(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(2f / 3f),
                    )
                }
            }
        }
    }
}
