package com.personal.jellyfintv.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Shapes
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme

/**
 * Design tokens inspired by Google TV and the official Android TV JetStream / Material 3 guidelines
 * (https://developer.android.com/design/ui/tv).
 */
object TvPalette {
    val Background = Color(0xFF0C0D12)
    val Surface = Color(0xFF0C0D12)
    val SurfaceContainerLow = Color(0xFF13151D)
    val SurfaceContainer = Color(0xFF191C26)
    val SurfaceContainerHigh = Color(0xFF232735)
    val SurfaceContainerHighest = Color(0xFF2E3345)

    val Scrim = Color(0xFF07080C)
    val RailContainer = Color(0xBD0C0D12)
    val DrawerContainer = Color(0xF511131B)

    // Luminous Google TV accent scheme (high legibility on dark living-room displays)
    val Primary = Color(0xFFD6E3FF)
    val OnPrimary = Color(0xFF0B254E)
    val PrimaryContainer = Color(0xFF244374)
    val OnPrimaryContainer = Color(0xFFE7EEFF)

    val Secondary = Color(0xFFBFC7DC)
    val OnSecondary = Color(0xFF273041)
    val SecondaryContainer = Color(0xFF2D3548)
    val OnSecondaryContainer = Color(0xFFDFE5F5)

    val Tertiary = Color(0xFFB7C9FF)
    val OnTertiary = Color(0xFF142A5E)
    val TertiaryContainer = Color(0xFF273D73)
    val OnTertiaryContainer = Color(0xFFE1E8FF)

    val OnSurface = Color(0xFFF2F3F7)
    val OnSurfaceVariant = Color(0xFFAEB4C4)
    val MutedText = Color(0xFF81889B)

    val Outline = Color(0xFF3E4457)
    val OutlineVariant = Color(0xFF292D3B)
    val FocusRing = Color(0xFFF5F7FC)
    val FocusGlow = Color(0x40A8C7FA)

    val Error = Color(0xFFFFB4AB)
    val OnError = Color(0xFF690005)
    val ErrorContainer = Color(0xFF531D1E)
    val OnErrorContainer = Color(0xFFFFDAD6)

    val StarGold = Color(0xFFF9C851)
    val SuccessBadge = Color(0xFF7DD89E)
    val ProgressTrack = Color(0x55FFFFFF)
    val ProgressFill = Color(0xFFD6E3FF)
}

object TvDimens {
    // 5% overscan-safe margins scaled for 960x540dp baseline
    val SafeHorizontal = 48.dp
    val SafeVertical = 27.dp
    val TopBarHeight = 72.dp
    val CardGap = 20.dp
    val SectionGap = 22.dp
    val FocusBorderWidth = 3.dp
}

private val JellyfinTvColorScheme = darkColorScheme(
    primary = TvPalette.Primary,
    onPrimary = TvPalette.OnPrimary,
    primaryContainer = TvPalette.PrimaryContainer,
    onPrimaryContainer = TvPalette.OnPrimaryContainer,
    secondary = TvPalette.Secondary,
    onSecondary = TvPalette.OnSecondary,
    secondaryContainer = TvPalette.SecondaryContainer,
    onSecondaryContainer = TvPalette.OnSecondaryContainer,
    tertiary = TvPalette.Tertiary,
    onTertiary = TvPalette.OnTertiary,
    tertiaryContainer = TvPalette.TertiaryContainer,
    onTertiaryContainer = TvPalette.OnTertiaryContainer,
    background = TvPalette.Background,
    onBackground = TvPalette.OnSurface,
    surface = TvPalette.Surface,
    onSurface = TvPalette.OnSurface,
    surfaceVariant = TvPalette.SurfaceContainer,
    onSurfaceVariant = TvPalette.OnSurfaceVariant,
    scrim = TvPalette.Scrim,
    border = TvPalette.Outline,
    borderVariant = TvPalette.OutlineVariant,
    error = TvPalette.Error,
    onError = TvPalette.OnError,
    errorContainer = TvPalette.ErrorContainer,
    onErrorContainer = TvPalette.OnErrorContainer,
)

private val JellyfinTvTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
    ),
)

private val JellyfinTvShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun JellyfinTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JellyfinTvColorScheme,
        typography = JellyfinTvTypography,
        shapes = JellyfinTvShapes,
        content = content,
    )
}
