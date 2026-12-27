package com.personal.jellyfintv.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.personal.jellyfintv.ui.theme.TvPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-screen TV modal reader for truncated biographies and movie/show synopses.
 * Supports D-pad Up/Down scrolling while keeping the Close button focused.
 */
@Composable
fun FullTextReaderDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
) {
    val closeRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    BackHandler(onBack = onDismiss)

    LaunchedEffect(Unit) {
        delay(50)
        runCatching { closeRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC906080D))
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.key) {
                    Key.DirectionDown -> {
                        if (scrollState.canScrollForward) {
                            scope.launch { scrollState.animateScrollBy(140f) }
                            true
                        } else {
                            false
                        }
                    }
                    Key.DirectionUp -> {
                        if (scrollState.canScrollBackward) {
                            scope.launch { scrollState.animateScrollBy(-140f) }
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            }
            .padding(horizontal = 48.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .background(TvPalette.DrawerContainer, RoundedCornerShape(20.dp))
                .border(BorderStroke(1.dp, Color(0x28FFFFFF)), RoundedCornerShape(20.dp))
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = TvPalette.Primary,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(scrollState),
            ) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                    color = TvPalette.OnSurface.copy(alpha = 0.92f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val scrollHint = when {
                    scrollState.canScrollForward || scrollState.canScrollBackward -> "Use ↑/↓ to scroll"
                    else -> ""
                }
                Text(
                    text = scrollHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = TvPalette.MutedText,
                )
                PrimaryActionPill(
                    label = "Close",
                    onClick = onDismiss,
                    modifier = Modifier.focusRequester(closeRequester),
                )
            }
        }
    }
}

/**
 * Centered icon + title + hint empty state for TV grids, search results, and filmographies.
 */
@Composable
fun EmptyStateBanner(
    @DrawableRes iconRes: Int,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(Color(0x1FFFFFFF), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = TvPalette.Primary,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TvPalette.OnSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 460.dp),
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(6.dp))
            SecondaryActionPill(
                label = actionLabel,
                onClick = onAction,
            )
        }
    }
}

/**
 * Displays an overview or biography that becomes focusable/clickable with a "Read more" link
 * only when the text actually overflows [maxLines] on the current TV display.
 */
@Composable
fun ExpandableOverviewText(
    text: String,
    maxLines: Int,
    style: TextStyle,
    color: Color,
    linkLabel: String = "Read more",
    onOpenDialog: () -> Unit,
) {
    var hasOverflow by remember(text, maxLines) { mutableStateOf(false) }

    if (hasOverflow) {
        Surface(
            onClick = onOpenDialog,
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(8.dp)),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.01f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                focusedContainerColor = Color(0x33FFFFFF),
            ),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = text,
                    style = style,
                    color = color,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = linkLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TvPalette.Primary,
                )
            }
        }
    } else {
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                if (result.hasVisualOverflow) {
                    hasOverflow = true
                }
            },
        )
    }
}
