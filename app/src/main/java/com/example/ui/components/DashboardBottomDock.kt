package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Slim bottom automotive dock bar adapted dynamically to Day (Light) and Night (OLED Dark) modes.
 */
@Composable
fun DashboardBottomDock(
    clockText: String,
    ampmText: String,
    dateText: String,
    isDarkMode: Boolean,
    isHomeActive: Boolean,
    accentColor: Color,
    isCompactLayout: Boolean,
    onToggleDayNight: () -> Unit,
    onHomeClick: () -> Unit,
    onAppsClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onMapsShortcutClick: () -> Unit,
    onQuickAddClick: () -> Unit,
    onAmbientClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        color = colors.background,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("dashboard_bottom_dock"),
    ) {
        if (isCompactLayout) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DockSquareIconButton(
                    icon = if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny,
                    contentDescription = "Toggle Day or Night theme",
                    iconTint = if (isDarkMode) accentColor else Color(0xFFD97706),
                    onClick = onToggleDayNight,
                    testTag = "dock_day_night_button",
                )
                DockPillButton(
                    icon = Icons.Rounded.GridView,
                    label = "Home",
                    isActive = isHomeActive,
                    accentColor = accentColor,
                    onClick = onHomeClick,
                    testTag = "dock_home_button",
                )
                DockPillButton(
                    icon = Icons.Rounded.Apps,
                    label = "Apps",
                    isActive = false,
                    accentColor = accentColor,
                    onClick = onAppsClick,
                    testTag = "dock_apps_button",
                )
                Surface(
                    onClick = onVoiceClick,
                    color = accentColor,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dock_voice_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice Assistant",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Voice",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }
                DockSquareIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings and Diagnostics",
                    onClick = onSettingsClick,
                    testTag = "dock_settings_button",
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Left: Live Clock & Date + Day/Night Light/Dark Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = clockText,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onBackground,
                            )
                            if (ampmText.isNotBlank()) {
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = ampmText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }

                    Surface(
                        onClick = onToggleDayNight,
                        color = colors.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dock_day_night_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny,
                                contentDescription = "Toggle Day or Night light/dark mode",
                                tint = if (isDarkMode) accentColor else Color(0xFFD97706),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (isDarkMode) "Night" else "Day",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface,
                            )
                        }
                    }
                }

                // Center: Home | Apps | Voice | Divider | Maps Pin + Quick Slots
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DockPillButton(
                        icon = Icons.Rounded.GridView,
                        label = "Home",
                        isActive = isHomeActive,
                        accentColor = accentColor,
                        onClick = onHomeClick,
                        testTag = "dock_home_button",
                    )
                    DockPillButton(
                        icon = Icons.Rounded.Apps,
                        label = "Apps",
                        isActive = false,
                        accentColor = accentColor,
                        onClick = onAppsClick,
                        testTag = "dock_apps_button",
                    )
                    Surface(
                        onClick = onVoiceClick,
                        color = accentColor,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dock_voice_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice Assistant",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Voice",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(colors.outlineVariant),
                    )

                    Surface(
                        onClick = onMapsShortcutClick,
                        color = Color(0xFF14A8F0),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dock_maps_shortcut"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "Launch Google Maps",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    repeat(2) { idx ->
                        DockSquareIconButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Open all apps",
                            onClick = onQuickAddClick,
                            testTag = "dock_quick_slot_$idx",
                        )
                    }
                }

                // Right: Ambient Accent Cycle + Settings Gear
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onAmbientClick,
                        color = colors.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dock_ambient_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Cycle ambient accent",
                                tint = accentColor,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Ambient",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface,
                            )
                        }
                    }
                    DockSquareIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Open diagnostics and launcher settings",
                        onClick = onSettingsClick,
                        testTag = "dock_settings_button",
                    )
                }
            }
        }
    }
}

@Composable
private fun DockPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        color = if (isActive) accentColor.copy(alpha = 0.14f) else colors.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) accentColor.copy(alpha = 0.65f) else colors.outline,
        ),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) accentColor else colors.onSurface,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (isActive) accentColor else colors.onSurface,
            )
        }
    }
}

@Composable
private fun DockSquareIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        color = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
