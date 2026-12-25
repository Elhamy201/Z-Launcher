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
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Slim bottom automotive dock bar modeled after the reference E-Launcher screenshot.
 * Provides live clock/date, Day/Night toggle, Home, Apps drawer, Voice assistant trigger,
 * quick Maps/app shortcut slots, Ambient accent switcher, and Settings/Diagnostics.
 */
@Composable
fun DashboardBottomDock(
    clockText: String,
    ampmText: String,
    dateText: String,
    isDimMode: Boolean,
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
    Surface(
        color = OledBlack,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("dashboard_bottom_dock"),
    ) {
        if (isCompactLayout) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DockPillButton(
                    icon = Icons.Rounded.GridView,
                    label = "Home",
                    onClick = onHomeClick,
                    testTag = "dock_home_button",
                )
                DockPillButton(
                    icon = Icons.Rounded.Apps,
                    label = "Apps",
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
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Voice",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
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
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Left: Live Clock & Date + Day/Night toggle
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
                                color = TextPrimary,
                            )
                            if (ampmText.isNotBlank()) {
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = ampmText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(bottom = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }

                    Surface(
                        onClick = onToggleDayNight,
                        color = CardSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorder),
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
                                imageVector = if (isDimMode) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny,
                                contentDescription = "Toggle Day or Night dimming",
                                tint = if (isDimMode) accentColor else Color(0xFFFFC83D),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (isDimMode) "Night" else "Day",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                        }
                    }
                }

                // Center: Home | Apps | Voice | Divider | Maps Shortcut + Slots
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DockPillButton(
                        icon = Icons.Rounded.GridView,
                        label = "Home",
                        onClick = onHomeClick,
                        testTag = "dock_home_button",
                    )
                    DockPillButton(
                        icon = Icons.Rounded.Apps,
                        label = "Apps",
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
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Voice",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(26.dp)
                            .background(CardBorderSubtle),
                    )

                    // Blue Maps pin shortcut matching reference image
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
                                contentDescription = "Launch Maps",
                                tint = TextPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    // Compact quick-add slots opening app drawer
                    repeat(2) { idx ->
                        DockSquareIconButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Open quick launch apps",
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
                        color = CardSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorder),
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
                                color = TextPrimary,
                            )
                        }
                    }
                    DockSquareIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Open diagnostics and settings",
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
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        color = CardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CardBorder),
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
                tint = TextPrimary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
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
) {
    Surface(
        onClick = onClick,
        color = CardSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = TextSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
