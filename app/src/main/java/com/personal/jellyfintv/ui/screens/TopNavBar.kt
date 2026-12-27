package com.personal.jellyfintv.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Tab
import androidx.tv.material3.TabDefaults
import androidx.tv.material3.TabRow
import androidx.tv.material3.TabRowDefaults
import androidx.tv.material3.Text
import com.personal.jellyfintv.R
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette

data class TopNavTabItem(
    val id: String,
    val label: String,
    @param:DrawableRes val iconRes: Int,
)

/**
 * Primary top navigation matching Android TV's PillIndicator TabRow pattern
 * with a safe Profile/Settings avatar button and live clock.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TopNavTabBar(
    tabs: List<TopNavTabItem>,
    selectedTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    onEnterContent: () -> Unit,
    onOpenProfileSettings: () -> Unit,
    username: String,
    modifier: Modifier = Modifier,
    isScrolled: Boolean = false,
    onOpenVoiceSearch: (() -> Unit)? = null,
) {
    val safeSelectedIndex = selectedTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
    val tabRequesters = remember(tabs.size) { List(tabs.size) { FocusRequester() } }
    val selectedRequester = tabRequesters.getOrNull(safeSelectedIndex)
    var tabRowHasFocus by remember { mutableStateOf(false) }

    val topBarStart by animateColorAsState(
        targetValue = if (isScrolled) Color(0xFF0A0C12) else Color(0xD80A0C12),
        animationSpec = tween(220),
        label = "topbar-start",
    )
    val topBarMid by animateColorAsState(
        targetValue = if (isScrolled) Color(0xEB0A0C12) else Color(0x550A0C12),
        animationSpec = tween(220),
        label = "topbar-mid",
    )
    val topBarEnd by animateColorAsState(
        targetValue = if (isScrolled) Color(0x440A0C12) else Color.Transparent,
        animationSpec = tween(220),
        label = "topbar-end",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TvDimens.TopBarHeight)
            .background(
                Brush.verticalGradient(
                    0f to topBarStart,
                    0.68f to topBarMid,
                    1f to topBarEnd,
                ),
            )
            .padding(horizontal = TvDimens.SafeHorizontal),
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(TvPalette.Primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_play_arrow),
                    contentDescription = null,
                    tint = TvPalette.OnPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = "Jellyfin TV",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TvPalette.OnSurface,
            )
        }

        if (tabs.isNotEmpty()) {
            TabRow(
                selectedTabIndex = safeSelectedIndex,
                modifier = Modifier
                    .align(Alignment.Center)
                    .onFocusChanged { tabRowHasFocus = it.hasFocus }
                    .focusRestorer(selectedRequester ?: FocusRequester.Default)
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionDown) {
                            onEnterContent()
                            true
                        } else {
                            false
                        }
                    },
                separator = { Spacer(modifier = Modifier.width(6.dp)) },
                indicator = { tabPositions, doesTabRowHaveFocus ->
                    tabPositions.getOrNull(safeSelectedIndex)?.let { currentTabPosition ->
                        TabRowDefaults.PillIndicator(
                            currentTabPosition = currentTabPosition,
                            doesTabRowHaveFocus = doesTabRowHaveFocus,
                            activeColor = TvPalette.FocusRing,
                            inactiveColor = Color(0x47FFFFFF),
                        )
                    }
                },
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = index == safeSelectedIndex
                    Tab(
                        selected = isSelected,
                        onFocus = {
                            if (tabRowHasFocus && !isSelected) {
                                onSelectTab(index)
                            }
                        },
                        onClick = {
                            if (isSelected) {
                                onEnterContent()
                            } else {
                                onSelectTab(index)
                            }
                        },
                        colors = TabDefaults.pillIndicatorTabColors(
                            contentColor = Color(0xFFE5E7EE),
                            inactiveContentColor = Color(0xFFC8CCD6),
                            selectedContentColor = Color.White,
                            focusedContentColor = Color(0xFF0C1018),
                            focusedSelectedContentColor = Color(0xFF0C1018),
                        ),
                        modifier = Modifier.focusRequester(tabRequesters[index]),
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionDown) {
                        onEnterContent()
                        true
                    } else {
                        false
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (onOpenVoiceSearch != null) {
                TvIconCircleButton(
                    iconRes = R.drawable.ic_mic,
                    contentDescription = "Voice search",
                    onClick = onOpenVoiceSearch,
                    size = 36.dp,
                )
            }
            LiveClockText()
            Surface(
                onClick = onOpenProfileSettings,
                shape = ClickableSurfaceDefaults.shape(shape = CircleShape),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.1f),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = TvPalette.PrimaryContainer,
                    contentColor = TvPalette.Primary,
                    focusedContainerColor = Color.White,
                    focusedContentColor = Color(0xFF0C1018),
                ),
                border = ClickableSurfaceDefaults.border(
                    focusedBorder = Border(BorderStroke(2.dp, TvPalette.Primary), shape = CircleShape),
                ),
                modifier = Modifier
                    .size(36.dp)
                    .semantics { contentDescription = "Profile and Settings" },
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = username.take(1).uppercase().ifEmpty { "U" },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@DrawableRes
fun libraryIconRes(collectionType: String?): Int = when (collectionType?.lowercase()) {
    "movies" -> R.drawable.ic_movie
    "tvshows" -> R.drawable.ic_tv
    "homevideos", "musicvideos" -> R.drawable.ic_video_library
    else -> R.drawable.ic_folder
}

fun formatDurationMs(durationMs: Long): String {
    if (durationMs <= 0L) return "0:00"
    val totalSeconds = durationMs / 1_000L
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun formatMinutesShort(minutes: Int): String = when {
    minutes >= 60 -> {
        val h = minutes / 60
        val m = minutes % 60
        if (m == 0) "${h}h" else "${h}h ${m}m"
    }
    else -> "${minutes}m"
}
