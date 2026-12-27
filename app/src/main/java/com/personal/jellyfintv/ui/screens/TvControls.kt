package com.personal.jellyfintv.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.OutlinedButtonDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.personal.jellyfintv.R
import com.personal.jellyfintv.data.model.MediaItem
import com.personal.jellyfintv.ui.theme.TvPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun TvTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveRight: (() -> Unit)? = null,
) {
    val inputFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var isInputFocused by remember { mutableStateOf(false) }
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
    }

    LaunchedEffect(value) {
        if (value != textFieldValue.text) {
            textFieldValue = TextFieldValue(text = value, selection = TextRange(value.length))
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TvPalette.OnSurfaceVariant,
            )
        }
        Surface(
            onClick = { inputFocusRequester.requestFocus() },
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = TvPalette.SurfaceContainerHigh,
                focusedContainerColor = TvPalette.SurfaceContainerHighest,
            ),
            border = ClickableSurfaceDefaults.border(
                border = Border(
                    border = BorderStroke(
                        width = if (isInputFocused) 2.dp else 1.dp,
                        color = if (isInputFocused) TvPalette.Primary else TvPalette.Outline,
                    ),
                    shape = RoundedCornerShape(10.dp),
                ),
                focusedBorder = Border(
                    border = BorderStroke(width = 2.5.dp, color = TvPalette.FocusRing),
                    shape = RoundedCornerShape(10.dp),
                ),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label.ifEmpty { placeholder } },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TvPalette.MutedText,
                    )
                }
                BasicTextField(
                    value = textFieldValue,
                    onValueChange = { updated ->
                        textFieldValue = updated
                        if (updated.text != value) {
                            onValueChange(updated.text)
                        }
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TvPalette.OnSurface,
                        fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                    ),
                    cursorBrush = SolidColor(TvPalette.Primary),
                    visualTransformation = if (isPassword) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = imeAction,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onImeAction?.invoke() },
                        onDone = { onImeAction?.invoke() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(inputFocusRequester)
                        .onFocusChanged { isInputFocused = it.isFocused }
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (keyEvent.key) {
                                Key.DirectionDown -> {
                                    if (onMoveDown != null) onMoveDown()
                                    else focusManager.moveFocus(FocusDirection.Down)
                                    true
                                }
                                Key.DirectionUp -> {
                                    if (onMoveUp != null) onMoveUp()
                                    else focusManager.moveFocus(FocusDirection.Up)
                                    true
                                }
                                Key.DirectionRight -> {
                                    val atEnd = textFieldValue.selection.start == textFieldValue.text.length &&
                                        textFieldValue.selection.end == textFieldValue.text.length
                                    if (atEnd) {
                                        if (onMoveRight != null) onMoveRight()
                                        else focusManager.moveFocus(FocusDirection.Right)
                                        true
                                    } else {
                                        false
                                    }
                                }
                                else -> false
                            }
                        }
                        .semantics { contentDescription = label.ifEmpty { placeholder } },
                )
            }
        }
    }
}

@Composable
fun PrimaryActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        shape = ButtonDefaults.shape(shape = RoundedCornerShape(28.dp)),
        colors = ButtonDefaults.colors(
            containerColor = TvPalette.Primary,
            contentColor = TvPalette.OnPrimary,
            focusedContainerColor = Color.White,
            focusedContentColor = Color(0xFF0A1B38),
        ),
        scale = ButtonDefaults.scale(focusedScale = 1.06f),
        glow = ButtonDefaults.glow(
            focusedGlow = Glow(elevationColor = TvPalette.FocusGlow, elevation = 12.dp),
        ),
        modifier = modifier,
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun SecondaryActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        shape = OutlinedButtonDefaults.shape(shape = RoundedCornerShape(28.dp)),
        colors = OutlinedButtonDefaults.colors(
            containerColor = Color(0x33FFFFFF),
            contentColor = TvPalette.OnSurface,
            focusedContainerColor = TvPalette.FocusRing,
            focusedContentColor = Color(0xFF0F1219),
        ),
        border = OutlinedButtonDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, Color(0x40FFFFFF)),
                shape = RoundedCornerShape(28.dp),
            ),
            focusedBorder = Border.None,
        ),
        scale = OutlinedButtonDefaults.scale(focusedScale = 1.06f),
        modifier = modifier,
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun TvIconCircleButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    primaryStyle: Boolean = false,
    activeTint: Color? = null,
) {
    var previousTint by remember { mutableStateOf(activeTint) }
    val toggleScale = remember { Animatable(1f) }

    LaunchedEffect(activeTint) {
        if (previousTint != activeTint) {
            previousTint = activeTint
            toggleScale.snapTo(1.22f)
            toggleScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
            )
        }
    }

    IconButton(
        onClick = onClick,
        shape = IconButtonDefaults.shape(shape = CircleShape),
        colors = IconButtonDefaults.colors(
            containerColor = when {
                primaryStyle -> TvPalette.Primary
                activeTint != null -> activeTint.copy(alpha = 0.24f)
                else -> Color(0x38FFFFFF)
            },
            contentColor = when {
                primaryStyle -> TvPalette.OnPrimary
                activeTint != null -> activeTint
                else -> TvPalette.OnSurface
            },
            focusedContainerColor = Color.White,
            focusedContentColor = activeTint ?: Color(0xFF0C1018),
        ),
        scale = IconButtonDefaults.scale(focusedScale = 1.12f),
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = toggleScale.value
                scaleY = toggleScale.value
            },
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

@Composable
fun MetadataPillRow(
    item: MediaItem,
    modifier: Modifier = Modifier,
) {
    val badges = buildList {
        item.year?.let { add(it.toString()) }
        item.runTimeMinutes?.let { add(formatMinutesShort(it)) }
        item.genres.take(2).forEach { add(it) }
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!item.officialRating.isNullOrBlank()) {
            MetaBadge(text = item.officialRating)
        }
        if (item.communityRating != null && item.communityRating > 0f) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .background(Color(0x33FFFFFF), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_star),
                    contentDescription = "Rating",
                    tint = TvPalette.StarGold,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = String.format(Locale.US, "%.1f", item.communityRating),
                    style = MaterialTheme.typography.labelMedium,
                    color = TvPalette.OnSurface,
                )
            }
        }
        if (badges.isNotEmpty()) {
            Text(
                text = badges.joinToString("  •  "),
                style = MaterialTheme.typography.bodyMedium,
                color = TvPalette.OnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun TechBadgeRow(
    badges: List<String>,
    modifier: Modifier = Modifier,
) {
    if (badges.isEmpty()) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        badges.forEach { badge ->
            Box(
                modifier = Modifier
                    .background(Color(0x28FFFFFF), RoundedCornerShape(5.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TvPalette.OnSurface.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
fun MetaBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0x33FFFFFF),
    contentColor: Color = TvPalette.OnSurface,
) {
    Box(
        modifier = modifier
            .background(containerColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
        )
    }
}

@Composable
fun SimpleProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(TvPalette.ProgressTrack),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(TvPalette.Primary),
        )
    }
}

/**
 * Subtle live clock for 10-foot living-room displays.
 */
@Composable
fun LiveClockText(
    modifier: Modifier = Modifier,
    color: Color = TvPalette.OnSurfaceVariant,
) {
    var timeText by remember { mutableStateOf(formatCurrentTime()) }

    LaunchedEffect(Unit) {
        while (true) {
            timeText = formatCurrentTime()
            delay(15_000L)
        }
    }

    Text(
        text = timeText,
        style = MaterialTheme.typography.labelLarge,
        color = color,
        modifier = modifier,
    )
}

internal fun formatCurrentTime(): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
