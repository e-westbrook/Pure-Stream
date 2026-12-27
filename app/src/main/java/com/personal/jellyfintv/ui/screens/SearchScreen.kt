package com.personal.jellyfintv.ui.screens

import android.view.KeyCharacterMap
import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.AssistChip
import androidx.tv.material3.AssistChipDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.personal.jellyfintv.R
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.data.model.MediaPerson
import com.personal.jellyfintv.ui.state.SearchViewModel
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette

/**
 * Two-pane Google TV Search screen pairing a custom Material 3 TV keypad,
 * dual-mode voice search (inline SpeechRecognizer with RecognizerIntent fallback),
 * physical keyboard capture, and live multi-type results.
 */
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onMovieClick: (MediaItem) -> Unit,
    onSeriesClick: (MediaItem) -> Unit,
    onEpisodeClick: (MediaItem) -> Unit,
    onPersonClick: (MediaPerson) -> Unit,
    onAutoPlayMatch: (MediaItem) -> Unit = {},
    voiceSearchTrigger: Int = 0,
    onVoiceSearchTriggered: () -> Unit = {},
    contentFocusRequester: FocusRequester = remember { FocusRequester() },
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val voice = rememberVoiceSearchController(
        onFinalQuery = viewModel::submitVoiceQuery,
        onNotice = viewModel::showVoiceNotice,
    )

    LaunchedEffect(voiceSearchTrigger) {
        if (voiceSearchTrigger > 0) {
            voice.start()
            onVoiceSearchTriggered()
        }
    }

    LaunchedEffect(state.pendingAutoPlayItem) {
        val target = state.pendingAutoPlayItem ?: return@LaunchedEffect
        viewModel.consumeAutoPlayItem()
        onAutoPlayMatch(target)
    }

    val pulseTransition = rememberInfiniteTransition(label = "mic-pulse")
    val micScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mic-scale",
    )

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(TvPalette.Background)
            .padding(
                top = TvDimens.TopBarHeight + 4.dp,
                start = TvDimens.SafeHorizontal,
                end = TvDimens.SafeHorizontal,
                bottom = 16.dp,
            )
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                @Suppress("DEPRECATION")
                if (native.action == KeyEvent.ACTION_MULTIPLE) {
                    val chars = native.characters
                    if (!chars.isNullOrEmpty()) {
                        viewModel.onQueryChanged(state.query + chars)
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }
                if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                when (native.keyCode) {
                    KeyEvent.KEYCODE_SEARCH,
                    KeyEvent.KEYCODE_VOICE_ASSIST,
                    -> {
                        voice.start()
                        true
                    }
                    KeyEvent.KEYCODE_DEL -> {
                        if (state.query.isNotEmpty()) {
                            viewModel.onQueryChanged(state.query.dropLast(1))
                            true
                        } else {
                            false
                        }
                    }
                    KeyEvent.KEYCODE_SPACE -> {
                        if (native.deviceId != KeyCharacterMap.VIRTUAL_KEYBOARD &&
                            state.query.isNotEmpty()
                        ) {
                            viewModel.onQueryChanged(state.query + " ")
                            true
                        } else {
                            false
                        }
                    }
                    else -> {
                        val unicode = native.getUnicodeChar(native.metaState)
                        val isPrintable = unicode in 33..126 &&
                            native.keyCode != KeyEvent.KEYCODE_DPAD_CENTER &&
                            native.keyCode != KeyEvent.KEYCODE_ENTER &&
                            native.keyCode != KeyEvent.KEYCODE_NUMPAD_ENTER
                        if (isPrintable) {
                            viewModel.onQueryChanged(state.query + unicode.toChar())
                            true
                        } else {
                            false
                        }
                    }
                }
            },
        horizontalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        // Left pane: query pill + voice mic button + Google TV keypad + recent searches
        Column(
            modifier = Modifier
                .width(316.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .background(TvPalette.SurfaceContainerHigh, RoundedCornerShape(21.dp))
                        .border(
                            width = 1.dp,
                            color = if (voice.state.isListening) TvPalette.Primary else Color(0x2EFFFFFF),
                            shape = RoundedCornerShape(21.dp),
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (voice.state.isListening) {
                        VoiceWaveformIndicator(rmsLevel = voice.state.rmsLevel)
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = null,
                            tint = TvPalette.Primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    val displayText = when {
                        voice.state.isListening && voice.state.partialTranscript.isNotBlank() ->
                            voice.state.partialTranscript
                        voice.state.isListening -> "Listening..."
                        state.query.isEmpty() -> "Search library..."
                        else -> state.query
                    }
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.titleSmall,
                        color = when {
                            voice.state.isListening -> TvPalette.Primary
                            state.query.isEmpty() -> TvPalette.MutedText
                            else -> Color.White
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                TvIconCircleButton(
                    iconRes = R.drawable.ic_mic,
                    contentDescription = if (voice.state.isListening) "Stop listening" else "Voice search",
                    onClick = voice.start,
                    size = 42.dp,
                    primaryStyle = voice.state.isListening,
                    activeTint = if (voice.state.isListening) Color(0xFFFF6B8A) else null,
                    modifier = if (voice.state.isListening) Modifier.scale(micScale) else Modifier,
                )
            }

            AnimatedVisibility(
                visible = !state.voiceNotice.isNullOrBlank(),
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TvPalette.PrimaryContainer.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = state.voiceNotice.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TvPalette.Primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            GoogleTvKeyboard(
                onKeyPress = { ch -> viewModel.onQueryChanged(state.query + ch) },
                onSpace = {
                    if (state.query.isNotEmpty() && !state.query.endsWith(" ")) {
                        viewModel.onQueryChanged(state.query + " ")
                    }
                },
                onBackspace = {
                    if (state.query.isNotEmpty()) {
                        viewModel.onQueryChanged(state.query.dropLast(1))
                    }
                },
                onClear = viewModel::clearQuery,
                onSearch = { viewModel.submitSearch() },
                initialFocusRequester = contentFocusRequester,
            )

            if (state.recentSearches.isNotEmpty()) {
                Text(
                    text = "RECENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = TvPalette.MutedText,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.recentSearches.take(5)) { recent ->
                        AssistChip(
                            onClick = { viewModel.submitSearch(recent) },
                            colors = AssistChipDefaults.colors(
                                containerColor = TvPalette.SurfaceContainerHigh,
                                contentColor = TvPalette.OnSurface,
                                focusedContainerColor = TvPalette.FocusRing,
                                focusedContentColor = Color(0xFF0C1018),
                            ),
                        ) {
                            Text(
                                text = recent,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Right pane: live multi-type results
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (state.isSearching) {
                item(key = "searching-skeleton") {
                    LibraryGridSkeleton()
                }
            } else if (!state.errorMessage.isNullOrBlank()) {
                item(key = "search-error") {
                    EmptyStateBanner(
                        iconRes = R.drawable.ic_info,
                        title = "Search unavailable",
                        message = state.errorMessage.orEmpty(),
                    )
                }
            } else if (state.query.trim().length < 2) {
                item(key = "search-hint") {
                    EmptyStateBanner(
                        iconRes = R.drawable.ic_search,
                        title = "Discover movies, shows & cast",
                        message = "Tap the mic to speak (e.g. \"Play The Hobbit\"), use the keypad, or type with a keyboard.",
                    )
                }
            } else if (state.results.isEmpty) {
                item(key = "search-empty") {
                    EmptyStateBanner(
                        iconRes = R.drawable.ic_search,
                        title = "No matches found",
                        message = "Nothing matched \"${state.query}\". Try a shorter keyword, actor name, or voice search.",
                    )
                }
            }

            if (state.results.movies.isNotEmpty()) {
                item(key = "movies-results") {
                    SearchSectionRow(title = "Movies (${state.results.movies.size})") {
                        items(state.results.movies, key = { "sm-${it.id}" }) { movie ->
                            MediaPosterCard(
                                item = movie,
                                cardWidth = 138.dp,
                                onClick = { onMovieClick(movie) },
                            )
                        }
                    }
                }
            }

            if (state.results.series.isNotEmpty()) {
                item(key = "series-results") {
                    SearchSectionRow(title = "TV Shows (${state.results.series.size})") {
                        items(state.results.series, key = { "ss-${it.id}" }) { show ->
                            MediaPosterCard(
                                item = show,
                                cardWidth = 138.dp,
                                onClick = { onSeriesClick(show) },
                            )
                        }
                    }
                }
            }

            if (state.results.episodes.isNotEmpty()) {
                item(key = "episode-results") {
                    SearchSectionRow(title = "Episodes (${state.results.episodes.size})") {
                        items(state.results.episodes, key = { "se-${it.id}" }) { ep ->
                            ContinueWatchingCard(
                                item = ep,
                                cardWidth = 220.dp,
                                onClick = { onEpisodeClick(ep) },
                            )
                        }
                    }
                }
            }

            if (state.results.people.isNotEmpty()) {
                item(key = "people-results") {
                    SearchSectionRow(title = "Cast & Crew (${state.results.people.size})") {
                        items(state.results.people, key = { "sp-${it.id}" }) { person ->
                            PersonCard(person = person, onClick = { onPersonClick(person) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceWaveformIndicator(
    rmsLevel: Float,
    modifier: Modifier = Modifier,
) {
    val idleTransition = rememberInfiniteTransition(label = "voice-wave-idle")
    val idlePhase by idleTransition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "voice-wave-phase",
    )
    val multipliers = remember { listOf(0.55f, 1.0f, 0.78f, 0.45f) }

    Row(
        modifier = modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        multipliers.forEachIndexed { index, factor ->
            val fallback = if (index % 2 == 0) idlePhase else (0.73f - idlePhase).coerceIn(0.18f, 0.55f)
            val targetFraction = (maxOf(rmsLevel, fallback * 0.65f) * factor).coerceIn(0.22f, 1f)
            val animatedFraction by animateFloatAsState(
                targetValue = targetFraction,
                animationSpec = tween(durationMillis = 90),
                label = "wave-bar-$index",
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp * animatedFraction)
                    .background(Color(0xFFFF6B8A), RoundedCornerShape(2.dp)),
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SearchSectionRow(
    title: String,
    content: LazyListScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TvPalette.OnSurface,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(TvDimens.CardGap),
            modifier = Modifier.focusRestorer(),
            content = content,
        )
    }
}
