package com.personal.jellyfintv.ui.screens.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.RadioButton
import androidx.tv.material3.RadioButtonDefaults
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.personal.jellyfintv.R
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.StreamQuality
import com.personal.jellyfintv.data.settings.SubtitleBgOption
import com.personal.jellyfintv.data.settings.SubtitleSizeOption
import com.personal.jellyfintv.player.MediaTrackInfo
import com.personal.jellyfintv.player.PlayerUiState
import com.personal.jellyfintv.player.VideoResizeMode
import com.personal.jellyfintv.ui.screens.PlaceholderArt
import com.personal.jellyfintv.ui.screens.PrimaryActionPill
import com.personal.jellyfintv.ui.screens.SecondaryActionPill
import com.personal.jellyfintv.ui.theme.TvPalette
import java.util.Locale
import kotlinx.coroutines.delay

val PLAYBACK_SPEEDS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@Composable
fun UpNextEpisodeCard(
    episode: MediaItem,
    countdownSec: Int,
    onPlayNow: () -> Unit,
    onCancel: () -> Unit,
) {
    val playNowRequester = remember { FocusRequester() }

    LaunchedEffect(episode.id) {
        delay(50)
        runCatching { playNowRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .width(370.dp)
            .background(TvPalette.DrawerContainer, RoundedCornerShape(16.dp))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp))
            .padding(16.dp)
            .focusGroup(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "UP NEXT IN ${countdownSec}S",
            style = MaterialTheme.typography.labelSmall,
            color = TvPalette.Primary,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(124.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(TvPalette.SurfaceContainer),
            ) {
                val art = episode.backdropUrl ?: episode.imageUrl
                if (!art.isNullOrBlank()) {
                    AsyncImage(
                        model = art,
                        contentDescription = episode.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    PlaceholderArt(title = episode.title)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (!episode.displaySubtitle.isNullOrBlank()) {
                    Text(
                        text = episode.displaySubtitle.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TvPalette.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryActionPill(
                label = "Play Now",
                iconRes = R.drawable.ic_play_arrow,
                onClick = onPlayNow,
                modifier = Modifier.focusRequester(playNowRequester),
            )
            SecondaryActionPill(
                label = "Cancel",
                onClick = onCancel,
            )
        }
    }
}

@Composable
fun StatsForNerdsOverlay(
    state: PlayerUiState,
    modifier: Modifier = Modifier,
) {
    val bufferSec = ((state.bufferedPositionMs - state.currentPositionMs).coerceAtLeast(0L)) / 1000.0
    val bitrateText = state.videoBitRate?.takeIf { it > 0 }?.let {
        String.format(Locale.US, "%.2f Mbps", it / 1_000_000.0)
    } ?: "Unknown"
    val resText = if (state.videoWidth != null && state.videoHeight != null) {
        "${state.videoWidth}x${state.videoHeight}"
    } else {
        "Unknown"
    }
    val fpsText = state.videoFrameRate?.takeIf { it > 0f }?.let {
        String.format(Locale.US, "%.3f fps", it)
    } ?: "Unknown"

    Column(
        modifier = modifier
            .width(320.dp)
            .background(Color(0xD90A0D14), RoundedCornerShape(12.dp))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "STATS FOR NERDS",
            style = MaterialTheme.typography.labelSmall,
            color = TvPalette.Primary,
        )
        StatLine("Mode", if (state.isDirectPlay) "Direct Play" else "HLS Transcode")
        state.transcodeReason?.let { StatLine("Reason", it) }
        StatLine("Container", state.container?.uppercase() ?: "Unknown")
        StatLine("Video", "${state.videoCodec ?: "?"} • $resText @ $fpsText")
        StatLine("Audio", state.audioCodec ?: "?")
        StatLine("Bitrate", bitrateText)
        StatLine("Buffer", String.format(Locale.US, "%.1fs ahead", bufferSec))
        StatLine("Dropped", "${state.droppedFrames} frames")
        StatLine("Match FPS", if (state.matchFrameRate) "Enabled" else "Disabled")
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = TvPalette.OnSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TrackPickerSideSheet(
    title: String,
    includeOffOption: Boolean,
    tracks: List<MediaTrackInfo>,
    onSelect: (MediaTrackInfo?) -> Unit,
    onClose: () -> Unit,
) {
    val firstFocusRequester = remember { FocusRequester() }

    // Explicitly move focus into the sheet once AnimatedVisibility places the rows.
    LaunchedEffect(title) {
        delay(60)
        runCatching { firstFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x6605060A)),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(380.dp)
                .fillMaxHeight()
                .background(TvPalette.DrawerContainer)
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TvPalette.OnSurface,
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (includeOffOption) {
                    val noneSelected = tracks.none { it.isSelected }
                    item(key = "track-off") {
                        RadioOptionRow(
                            label = "Off",
                            isSelected = noneSelected,
                            onClick = { onSelect(null) },
                            modifier = Modifier.focusRequester(firstFocusRequester),
                        )
                    }
                }
                if (!includeOffOption && tracks.isEmpty()) {
                    item {
                        Text(
                            text = "No alternate audio tracks detected.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvPalette.MutedText,
                        )
                    }
                } else {
                    itemsIndexed(items = tracks, key = { _, t -> t.id }) { idx, track ->
                        val attachFirst = !includeOffOption && idx == 0
                        RadioOptionRow(
                            label = track.label,
                            isSelected = track.isSelected,
                            onClick = { onSelect(track) },
                            modifier = if (attachFirst) Modifier.focusRequester(firstFocusRequester) else Modifier,
                        )
                    }
                }
            }

            SecondaryActionPill(
                label = "Close",
                onClick = onClose,
                modifier = if (!includeOffOption && tracks.isEmpty()) {
                    Modifier.focusRequester(firstFocusRequester)
                } else {
                    Modifier
                },
            )
        }
    }
}

@Composable
fun StreamSettingsSideSheet(
    selectedQuality: StreamQuality,
    playbackSpeed: Float,
    resizeMode: VideoResizeMode,
    subtitleSize: SubtitleSizeOption,
    subtitleBg: SubtitleBgOption,
    subtitleDelayMs: Long,
    showStatsOverlay: Boolean,
    containerLabel: String?,
    isDirectPlay: Boolean,
    onSelectQuality: (StreamQuality) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectResizeMode: (VideoResizeMode) -> Unit,
    onSelectSubtitleSize: (SubtitleSizeOption) -> Unit,
    onSelectSubtitleBg: (SubtitleBgOption) -> Unit,
    onAdjustSubtitleDelayMs: (Long) -> Unit,
    onResetSubtitleDelay: () -> Unit,
    onToggleStatsOverlay: () -> Unit,
    onClose: () -> Unit,
) {
    val firstFocusRequester = remember { FocusRequester() }

    // Explicitly transfer D-pad focus into the Stream Settings sheet when opened.
    LaunchedEffect(Unit) {
        delay(60)
        runCatching { firstFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x6605060A)),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(420.dp)
                .fillMaxHeight()
                .background(TvPalette.DrawerContainer)
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Stream Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = TvPalette.OnSurface,
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                item(key = "section-quality") {
                    SectionLabel("QUALITY & BITRATE")
                }
                itemsIndexed(
                    items = StreamQuality.entries,
                    key = { _, q -> "q-${q.id}" },
                ) { idx, quality ->
                    RadioOptionRow(
                        label = quality.label,
                        supportingText = quality.description,
                        isSelected = quality == selectedQuality,
                        onClick = { onSelectQuality(quality) },
                        modifier = if (idx == 0) Modifier.focusRequester(firstFocusRequester) else Modifier,
                    )
                }

                item(key = "section-speed") {
                    SectionLabel("PLAYBACK SPEED")
                }
                itemsIndexed(
                    items = PLAYBACK_SPEEDS,
                    key = { _, s -> "speed-$s" },
                ) { _, speed ->
                    RadioOptionRow(
                        label = if (speed == 1.0f) "1.0x (Normal)" else "${speed}x",
                        isSelected = speed == playbackSpeed,
                        onClick = { onSelectSpeed(speed) },
                    )
                }

                item(key = "section-resize") {
                    SectionLabel("DISPLAY ASPECT")
                }
                itemsIndexed(
                    items = VideoResizeMode.entries,
                    key = { _, m -> "resize-${m.name}" },
                ) { _, mode ->
                    RadioOptionRow(
                        label = mode.label,
                        isSelected = mode == resizeMode,
                        onClick = { onSelectResizeMode(mode) },
                    )
                }

                item(key = "section-sub-delay") {
                    SectionLabel("SUBTITLE DELAY")
                }
                item(key = "sub-delay-controls") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TvPalette.SurfaceContainer, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (subtitleDelayMs == 0L) "0 ms" else "+$subtitleDelayMs ms",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryActionPill(
                                label = "-250",
                                onClick = { onAdjustSubtitleDelayMs(-250L) },
                            )
                            SecondaryActionPill(
                                label = "+250",
                                onClick = { onAdjustSubtitleDelayMs(250L) },
                            )
                            if (subtitleDelayMs != 0L) {
                                SecondaryActionPill(
                                    label = "Reset",
                                    onClick = onResetSubtitleDelay,
                                )
                            }
                        }
                    }
                }

                item(key = "section-sub-size") {
                    SectionLabel("SUBTITLE SIZE")
                }
                itemsIndexed(
                    items = SubtitleSizeOption.entries,
                    key = { _, s -> "subsize-${s.name}" },
                ) { _, size ->
                    RadioOptionRow(
                        label = size.label,
                        isSelected = size == subtitleSize,
                        onClick = { onSelectSubtitleSize(size) },
                    )
                }

                item(key = "section-sub-bg") {
                    SectionLabel("SUBTITLE BACKGROUND")
                }
                itemsIndexed(
                    items = SubtitleBgOption.entries,
                    key = { _, b -> "subbg-${b.name}" },
                ) { _, bg ->
                    RadioOptionRow(
                        label = bg.label,
                        isSelected = bg == subtitleBg,
                        onClick = { onSelectSubtitleBg(bg) },
                    )
                }

                item(key = "section-diag") {
                    SectionLabel("DIAGNOSTICS")
                }
                item(key = "toggle-stats") {
                    ListItem(
                        selected = showStatsOverlay,
                        onClick = onToggleStatsOverlay,
                        shape = ListItemDefaults.shape(shape = RoundedCornerShape(10.dp)),
                        colors = ListItemDefaults.colors(
                            containerColor = TvPalette.SurfaceContainer,
                            contentColor = TvPalette.OnSurface,
                            selectedContainerColor = TvPalette.PrimaryContainer.copy(alpha = 0.65f),
                            selectedContentColor = TvPalette.Primary,
                            focusedContainerColor = TvPalette.FocusRing,
                            focusedContentColor = Color(0xFF0C1018),
                            focusedSelectedContainerColor = TvPalette.FocusRing,
                            focusedSelectedContentColor = Color(0xFF0C1018),
                        ),
                        border = ListItemDefaults.border(
                            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(10.dp)),
                        ),
                        headlineContent = { Text("Stats for Nerds") },
                        supportingContent = { Text("Show codec, bitrate, buffer & dropped frames") },
                        trailingContent = {
                            Switch(checked = showStatsOverlay, onCheckedChange = null)
                        },
                    )
                }

                item(key = "stream-info") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TvPalette.SurfaceContainer, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "ACTIVE STREAM",
                            style = MaterialTheme.typography.labelSmall,
                            color = TvPalette.MutedText,
                        )
                        val modeText = if (isDirectPlay) {
                            "Direct Play (Original File)"
                        } else {
                            "HLS Transcode (${selectedQuality.shortLabel})"
                        }
                        Text(
                            text = modeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = TvPalette.OnSurface,
                        )
                        if (!containerLabel.isNullOrBlank()) {
                            Text(
                                text = "Container: ${containerLabel.uppercase()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TvPalette.OnSurfaceVariant,
                            )
                        }
                    }
                }
            }

            SecondaryActionPill(
                label = "Close",
                onClick = onClose,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = TvPalette.Primary,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
    )
}

@Composable
fun RadioOptionRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
) {
    var isFocused by remember { mutableStateOf(false) }

    ListItem(
        selected = isSelected,
        onClick = onClick,
        shape = ListItemDefaults.shape(shape = RoundedCornerShape(10.dp)),
        colors = ListItemDefaults.colors(
            containerColor = TvPalette.SurfaceContainer,
            contentColor = TvPalette.OnSurface,
            selectedContainerColor = TvPalette.PrimaryContainer.copy(alpha = 0.65f),
            selectedContentColor = TvPalette.Primary,
            focusedContainerColor = TvPalette.FocusRing,
            focusedContentColor = Color(0xFF0C1018),
            focusedSelectedContainerColor = TvPalette.FocusRing,
            focusedSelectedContentColor = Color(0xFF0C1018),
        ),
        border = ListItemDefaults.border(
            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(10.dp)),
        ),
        leadingContent = {
            RadioButton(
                selected = isSelected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = if (isFocused) Color(0xFF0C1018) else TvPalette.Primary,
                    unselectedColor = if (isFocused) Color(0xFF32394A) else TvPalette.OnSurfaceVariant,
                ),
            )
        },
        headlineContent = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        supportingContent = if (!supportingText.isNullOrBlank()) {
            {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        } else {
            null
        },
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused },
    )
}
