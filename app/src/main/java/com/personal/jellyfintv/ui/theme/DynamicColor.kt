package com.personal.jellyfintv.ui.theme

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ambientColorCache = LruCache<String, Int>(64)

/**
 * Extracts a muted dominant tint from artwork using AndroidX Palette and animates smoothly
 * between colors for living-room ambient backdrop glow.
 */
@Composable
fun rememberDynamicAmbientColor(
    imageUrl: String?,
    fallback: Color = TvPalette.Background,
): Color {
    val context = LocalContext.current
    var targetColor by remember { mutableStateOf(fallback) }

    LaunchedEffect(imageUrl) {
        if (imageUrl.isNullOrBlank()) {
            targetColor = fallback
            return@LaunchedEffect
        }
        val cached = ambientColorCache.get(imageUrl)
        if (cached != null) {
            targetColor = Color(cached)
            return@LaunchedEffect
        }

        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(160)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                val bitmap: Bitmap? = (result as? SuccessResult)
                    ?.drawable
                    ?.let { it as? BitmapDrawable }
                    ?.bitmap
                if (bitmap != null) {
                    val palette = Palette.from(bitmap).maximumColorCount(8).generate()
                    val rgb = palette.darkVibrantSwatch?.rgb
                        ?: palette.darkMutedSwatch?.rgb
                        ?: palette.mutedSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb
                    rgb
                } else {
                    null
                }
            }.getOrNull()
        }

        if (extracted != null) {
            ambientColorCache.put(imageUrl, extracted)
            targetColor = Color(extracted)
        } else {
            targetColor = fallback
        }
    }

    val animated by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 550),
        label = "dynamic-ambient-color",
    )
    return animated
}
