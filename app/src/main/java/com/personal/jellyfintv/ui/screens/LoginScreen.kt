package com.personal.jellyfintv.ui.screens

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.AssistChip
import androidx.tv.material3.AssistChipDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.personal.jellyfintv.R
import com.personal.jellyfintv.ui.state.LoginViewModel
import com.personal.jellyfintv.ui.theme.TvDimens
import com.personal.jellyfintv.ui.theme.TvPalette

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    savedServerUrls: List<String> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var passwordVisible by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "qc-wait-pulse")
    val waitingDotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "qc-dot-alpha",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TvPalette.Background),
        contentAlignment = Alignment.Center,
    ) {
        // Lightweight GPU-only ambient radial glow layers for depth without image decode cost.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x383E6CE8), Color.Transparent),
                        center = Offset(240f, 180f),
                        radius = 900f,
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x246C5CE7), Color.Transparent),
                        center = Offset(1680f, 920f),
                        radius = 820f,
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .padding(
                    horizontal = TvDimens.SafeHorizontal + 12.dp,
                    vertical = TvDimens.SafeVertical + 12.dp,
                )
                .fillMaxWidth()
                .widthIn(max = 880.dp),
            horizontalArrangement = Arrangement.spacedBy(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left brand & Quick Connect spotlight column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(TvPalette.Primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_play_arrow),
                            contentDescription = null,
                            tint = TvPalette.OnPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Text(
                        text = "Jellyfin TV",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TvPalette.OnSurface,
                    )
                }

                Text(
                    text = "Your media,\non the big screen.",
                    style = MaterialTheme.typography.displaySmall.copy(lineHeight = 44.sp),
                    color = Color.White,
                )

                Text(
                    text = "Connect to your local Jellyfin server with your account or pair instantly using Quick Connect.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TvPalette.OnSurfaceVariant,
                )

                val ticket = state.quickConnectTicket
                if (ticket != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TvPalette.SurfaceContainerHigh, RoundedCornerShape(16.dp))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .alpha(waitingDotAlpha)
                                    .background(TvPalette.Primary, CircleShape),
                            )
                            Text(
                                text = "QUICK CONNECT • WAITING FOR APPROVAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = TvPalette.Primary,
                            )
                        }
                        Text(
                            text = ticket.code,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 6.sp,
                            ),
                            color = Color.White,
                        )
                        Text(
                            text = "Approve in ${ticket.serverName.ifBlank { ticket.serverUrl }} → Settings → Quick Connect",
                            style = MaterialTheme.typography.bodySmall,
                            color = TvPalette.OnSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryActionPill(
                                label = "Cancel",
                                onClick = viewModel::cancelQuickConnect,
                            )
                            SecondaryActionPill(
                                label = "Retry",
                                iconRes = R.drawable.ic_refresh,
                                onClick = {
                                    viewModel.cancelQuickConnect()
                                    viewModel.startQuickConnect()
                                },
                            )
                        }
                    }
                }
            }

            // Right sign-in card
            Column(
                modifier = Modifier
                    .width(400.dp)
                    .background(TvPalette.SurfaceContainer, RoundedCornerShape(20.dp))
                    .padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Sign in to Server",
                    style = MaterialTheme.typography.titleLarge,
                    color = TvPalette.OnSurface,
                )

                TvTextField(
                    label = "Server URL",
                    placeholder = "http://192.168.1.100:8096",
                    value = state.serverUrl,
                    onValueChange = viewModel::onServerUrlChanged,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                )

                if (savedServerUrls.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(savedServerUrls, key = { "srv-$it" }) { url ->
                            AssistChip(
                                onClick = { viewModel.onServerUrlChanged(url) },
                                colors = AssistChipDefaults.colors(
                                    containerColor = Color(0x28FFFFFF),
                                    contentColor = TvPalette.OnSurfaceVariant,
                                    focusedContainerColor = TvPalette.FocusRing,
                                    focusedContentColor = Color(0xFF0C1018),
                                ),
                            ) {
                                Text(
                                    text = url.removePrefix("http://").removePrefix("https://"),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }

                TvTextField(
                    label = "Username",
                    placeholder = "Enter username",
                    value = state.username,
                    onValueChange = viewModel::onUsernameChanged,
                    imeAction = ImeAction.Next,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    TvTextField(
                        label = "Password",
                        placeholder = "Enter password",
                        value = state.password,
                        onValueChange = viewModel::onPasswordChanged,
                        isPassword = !passwordVisible,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        onImeAction = viewModel::loginWithPassword,
                        modifier = Modifier.weight(1f),
                    )
                    TvIconCircleButton(
                        iconRes = if (passwordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                        onClick = { passwordVisible = !passwordVisible },
                        size = 44.dp,
                        activeTint = if (passwordVisible) TvPalette.Primary else null,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    Text(
                        text = state.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = TvPalette.Error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TvPalette.ErrorContainer, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryActionPill(
                        label = if (state.isSubmitting) "Connecting..." else "Connect",
                        iconRes = R.drawable.ic_play_arrow,
                        onClick = viewModel::loginWithPassword,
                        enabled = !state.isSubmitting,
                    )

                    SecondaryActionPill(
                        label = "Quick Connect",
                        onClick = viewModel::startQuickConnect,
                        enabled = !state.isSubmitting && !state.isQuickConnectPolling,
                    )
                }
            }
        }
    }
}
