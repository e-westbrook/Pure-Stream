package com.personal.jellyfintv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.RadioButton
import androidx.tv.material3.RadioButtonDefaults
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import com.personal.jellyfintv.data.auth.SessionData
import com.personal.jellyfintv.data.model.StreamQuality
import com.personal.jellyfintv.data.settings.AppSettings
import com.personal.jellyfintv.data.settings.SubtitleBgOption
import com.personal.jellyfintv.data.settings.SubtitleSizeOption
import com.personal.jellyfintv.ui.theme.TvPalette
import kotlinx.coroutines.delay

/**
 * Right-side Profile, Multi-Account Switcher & App Settings drawer.
 */
@Composable
fun ProfileSettingsOverlay(
    username: String,
    serverLabel: String,
    serverUrl: String,
    savedProfiles: List<SessionData>,
    settings: AppSettings,
    onSetDefaultQuality: (StreamQuality) -> Unit,
    onSetAutoPlayNext: (Boolean) -> Unit,
    onSetAutoSkipIntro: (Boolean) -> Unit,
    onSetMatchFrameRate: (Boolean) -> Unit,
    onSetAmbientModeEnabled: (Boolean) -> Unit,
    onSetSubtitleSize: (SubtitleSizeOption) -> Unit,
    onSetSubtitleBg: (SubtitleBgOption) -> Unit,
    onStartAmbientMode: () -> Unit,
    onSwitchProfile: (SessionData) -> Unit,
    onAddAccount: () -> Unit,
    onRefreshHome: () -> Unit,
    onSignOut: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(50)
        runCatching { firstFocusRequester.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xA605060A)),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(420.dp)
                .fillMaxHeight()
                .background(TvPalette.DrawerContainer)
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(TvPalette.Primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = username.take(1).uppercase().ifEmpty { "U" },
                        style = MaterialTheme.typography.titleLarge,
                        color = TvPalette.OnPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = username.ifBlank { "Jellyfin User" },
                        style = MaterialTheme.typography.titleLarge,
                        color = TvPalette.OnSurface,
                    )
                    Text(
                        text = "$serverLabel • $serverUrl",
                        style = MaterialTheme.typography.bodySmall,
                        color = TvPalette.OnSurfaceVariant,
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (savedProfiles.size > 1) {
                    item(key = "profiles-header") {
                        SettingsSectionHeader("SWITCH PROFILE")
                    }
                    items(
                        items = savedProfiles.filterNot {
                            it.username == username && it.serverUrl == serverUrl
                        },
                        key = { "profile-${it.serverUrl}-${it.userId}" },
                    ) { profile ->
                        ListItem(
                            selected = false,
                            onClick = {
                                onClose()
                                onSwitchProfile(profile)
                            },
                            shape = ListItemDefaults.shape(shape = RoundedCornerShape(10.dp)),
                            colors = settingsListColors(),
                            headlineContent = { Text(profile.username.ifBlank { "User" }) },
                            supportingContent = {
                                Text(profile.serverName.ifBlank { profile.serverUrl })
                            },
                        )
                    }
                }

                item(key = "playback-header") {
                    SettingsSectionHeader("PLAYBACK")
                }

                item(key = "toggle-autoplay") {
                    ToggleSettingRow(
                        title = "Auto-play Next Episode",
                        subtitle = "Shows Up Next countdown near end of episodes",
                        checked = settings.autoPlayNext,
                        onClick = { onSetAutoPlayNext(!settings.autoPlayNext) },
                        modifier = Modifier.focusRequester(firstFocusRequester),
                    )
                }

                item(key = "toggle-autoskip") {
                    ToggleSettingRow(
                        title = "Auto-skip Intros",
                        subtitle = "Automatically skips Intro segments when available",
                        checked = settings.autoSkipIntro,
                        onClick = { onSetAutoSkipIntro(!settings.autoSkipIntro) },
                    )
                }

                item(key = "toggle-match-fps") {
                    ToggleSettingRow(
                        title = "Match Content Frame Rate",
                        subtitle = "Smooth 24p playback on compatible displays",
                        checked = settings.matchFrameRate,
                        onClick = { onSetMatchFrameRate(!settings.matchFrameRate) },
                    )
                }

                item(key = "toggle-ambient") {
                    ToggleSettingRow(
                        title = "Ambient Screensaver",
                        subtitle = "Show fanart & clock after idle timeout on Home",
                        checked = settings.ambientModeEnabled,
                        onClick = { onSetAmbientModeEnabled(!settings.ambientModeEnabled) },
                    )
                }

                item(key = "quality-header") {
                    SettingsSectionHeader("DEFAULT STREAM QUALITY")
                }
                items(
                    items = StreamQuality.entries,
                    key = { "def-q-${it.id}" },
                ) { quality ->
                    ListItem(
                        selected = quality == settings.defaultQuality,
                        onClick = { onSetDefaultQuality(quality) },
                        shape = ListItemDefaults.shape(shape = RoundedCornerShape(10.dp)),
                        colors = settingsListColors(),
                        border = ListItemDefaults.border(
                            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(10.dp)),
                        ),
                        leadingContent = {
                            RadioButton(
                                selected = quality == settings.defaultQuality,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = TvPalette.Primary,
                                    unselectedColor = TvPalette.OnSurfaceVariant,
                                ),
                            )
                        },
                        headlineContent = { Text(quality.label) },
                        supportingContent = { Text(quality.description) },
                    )
                }

                item(key = "sub-size-header") {
                    SettingsSectionHeader("SUBTITLE SIZE")
                }
                items(
                    items = SubtitleSizeOption.entries,
                    key = { "sub-size-${it.name}" },
                ) { size ->
                    ListItem(
                        selected = size == settings.subtitleSize,
                        onClick = { onSetSubtitleSize(size) },
                        shape = ListItemDefaults.shape(shape = RoundedCornerShape(10.dp)),
                        colors = settingsListColors(),
                        border = ListItemDefaults.border(
                            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(10.dp)),
                        ),
                        leadingContent = {
                            RadioButton(
                                selected = size == settings.subtitleSize,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = TvPalette.Primary,
                                    unselectedColor = TvPalette.OnSurfaceVariant,
                                ),
                            )
                        },
                        headlineContent = { Text(size.label) },
                    )
                }

                item(key = "sub-bg-header") {
                    SettingsSectionHeader("SUBTITLE BACKGROUND")
                }
                items(
                    items = SubtitleBgOption.entries,
                    key = { "sub-bg-${it.name}" },
                ) { bg ->
                    ListItem(
                        selected = bg == settings.subtitleBg,
                        onClick = { onSetSubtitleBg(bg) },
                        shape = ListItemDefaults.shape(shape = RoundedCornerShape(10.dp)),
                        colors = settingsListColors(),
                        border = ListItemDefaults.border(
                            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(10.dp)),
                        ),
                        leadingContent = {
                            RadioButton(
                                selected = bg == settings.subtitleBg,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = TvPalette.Primary,
                                    unselectedColor = TvPalette.OnSurfaceVariant,
                                ),
                            )
                        },
                        headlineContent = { Text(bg.label) },
                    )
                }

                item(key = "actions-header") {
                    SettingsSectionHeader("ACCOUNT & LIBRARY")
                }
                item(key = "action-ambient") {
                    ListItem(
                        selected = false,
                        onClick = {
                            onClose()
                            onStartAmbientMode()
                        },
                        shape = ListItemDefaults.shape(shape = RoundedCornerShape(10.dp)),
                        colors = settingsListColors(),
                        headlineContent = { Text("Start Ambient Mode") },
                        supportingContent = { Text("Full-screen backdrop slideshow with clock") },
                    )
                }
                item(key = "action-refresh") {
                    ListItem(
                        selected = false,
                        onClick = {
                            onRefreshHome()
                            onClose()
                        },
                        shape = ListItemDefaults.shape(shape = RoundedCornerShape(10.dp)),
                        colors = settingsListColors(),
                        headlineContent = { Text("Refresh Libraries") },
                        supportingContent = { Text("Reload Home shelves and Continue Watching") },
                    )
                }
                item(key = "action-add-account") {
                    ListItem(
                        selected = false,
                        onClick = {
                            onClose()
                            onAddAccount()
                        },
                        shape = ListItemDefaults.shape(shape = RoundedCornerShape(10.dp)),
                        colors = settingsListColors(),
                        headlineContent = { Text("Add / Switch Account") },
                        supportingContent = { Text("Keep this profile saved while signing in") },
                    )
                }
                item(key = "action-signout") {
                    ListItem(
                        selected = false,
                        onClick = onSignOut,
                        shape = ListItemDefaults.shape(shape = RoundedCornerShape(10.dp)),
                        colors = ListItemDefaults.colors(
                            containerColor = TvPalette.ErrorContainer.copy(alpha = 0.55f),
                            contentColor = TvPalette.Error,
                            focusedContainerColor = TvPalette.Error,
                            focusedContentColor = TvPalette.OnError,
                        ),
                        headlineContent = { Text("Sign Out") },
                        supportingContent = { Text("Disconnect from $serverLabel") },
                    )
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
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListItem(
        selected = checked,
        onClick = onClick,
        shape = ListItemDefaults.shape(shape = RoundedCornerShape(10.dp)),
        colors = settingsListColors(),
        border = ListItemDefaults.border(
            focusedBorder = Border(BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(10.dp)),
        ),
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = null)
        },
        modifier = modifier,
    )
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = TvPalette.Primary,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
    )
}

@Composable
private fun settingsListColors() = ListItemDefaults.colors(
    containerColor = TvPalette.SurfaceContainer,
    contentColor = TvPalette.OnSurface,
    selectedContainerColor = TvPalette.PrimaryContainer.copy(alpha = 0.6f),
    selectedContentColor = TvPalette.Primary,
    focusedContainerColor = TvPalette.FocusRing,
    focusedContentColor = Color(0xFF0C1018),
    focusedSelectedContainerColor = TvPalette.FocusRing,
    focusedSelectedContentColor = Color(0xFF0C1018),
)
