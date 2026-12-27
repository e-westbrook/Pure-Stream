package com.personal.jellyfintv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.personal.jellyfintv.ui.theme.TvPalette

private val ALPHA_ROWS = listOf(
    listOf("a", "b", "c", "d", "e", "f"),
    listOf("g", "h", "i", "j", "k", "l"),
    listOf("m", "n", "o", "p", "q", "r"),
    listOf("s", "t", "u", "v", "w", "x"),
    listOf("y", "z", "1", "2", "3", "4"),
    listOf("5", "6", "7", "8", "9", "0"),
)

private val SYMBOL_ROWS = listOf(
    listOf(":", "-", "&", "'", ".", ","),
    listOf("!", "?", "(", ")", "/", "@"),
    listOf("#", "$", "%", "+", "=", "_"),
)

/**
 * Custom Google TV / Material 3 TV on-screen keypad designed for D-pad search without
 * invoking the stock Android IME. Sized to fit cleanly inside 1080p/4K TV safe areas.
 */
@Composable
fun GoogleTvKeyboard(
    onKeyPress: (String) -> Unit,
    onSpace: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    initialFocusRequester: FocusRequester = remember { FocusRequester() },
) {
    var showSymbols by remember { mutableStateOf(false) }
    val rows = if (showSymbols) SYMBOL_ROWS else ALPHA_ROWS

    Column(
        modifier = modifier
            .width(316.dp)
            .background(TvPalette.SurfaceContainer.copy(alpha = 0.96f), RoundedCornerShape(16.dp))
            .padding(10.dp)
            .focusGroup(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        rows.forEachIndexed { rowIdx, keys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                keys.forEachIndexed { colIdx, key ->
                    val attachInitial = rowIdx == 0 && colIdx == 0
                    TvKeyTile(
                        label = key.uppercase(),
                        onClick = { onKeyPress(key) },
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .then(if (attachInitial) Modifier.focusRequester(initialFocusRequester) else Modifier),
                        accessibilityLabel = "Type $key",
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            TvKeyTile(
                label = "SPACE",
                onClick = onSpace,
                modifier = Modifier
                    .weight(1.7f)
                    .height(34.dp),
                containerColor = Color(0xFF282F40),
                accessibilityLabel = "Space",
            )
            TvKeyTile(
                label = "⌫",
                onClick = onBackspace,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp),
                containerColor = Color(0xFF282F40),
                accessibilityLabel = "Backspace",
            )
            TvKeyTile(
                label = if (showSymbols) "ABC" else "#&!",
                onClick = { showSymbols = !showSymbols },
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp),
                containerColor = Color(0xFF282F40),
                accessibilityLabel = if (showSymbols) "Letters" else "Symbols",
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            TvKeyTile(
                label = "Clear",
                onClick = onClear,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp),
                containerColor = Color(0xFF282F40),
                accessibilityLabel = "Clear search",
            )
            TvKeyTile(
                label = "Search",
                onClick = onSearch,
                modifier = Modifier
                    .weight(1.4f)
                    .height(34.dp),
                containerColor = TvPalette.Primary,
                contentColor = TvPalette.OnPrimary,
                accessibilityLabel = "Submit search",
            )
        }
    }
}

@Composable
private fun TvKeyTile(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFF1F2430),
    contentColor: Color = TvPalette.OnSurface,
    accessibilityLabel: String = label,
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(8.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.09f),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = containerColor,
            contentColor = contentColor,
            focusedContainerColor = Color.White,
            focusedContentColor = Color(0xFF0C1018),
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Color(0x18FFFFFF)), shape = RoundedCornerShape(8.dp)),
            focusedBorder = Border(BorderStroke(2.dp, TvPalette.Primary), shape = RoundedCornerShape(8.dp)),
        ),
        glow = ClickableSurfaceDefaults.glow(
            focusedGlow = Glow(elevationColor = TvPalette.FocusGlow, elevation = 10.dp),
        ),
        modifier = modifier.semantics { contentDescription = accessibilityLabel },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}
