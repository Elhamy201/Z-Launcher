package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.media.GpsTelemetryState
import com.example.media.MediaAccessHelper
import com.example.media.NavigationUiState
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.OledBlack
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Left 60% native Maps & Navigation card modeled after the MMB Max 5.0 reference dashboard.
 * Mirrors live turn-by-turn metadata from Google Maps/Waze notifications and real GPS speed
 * telemetry from Android's LocationManager.
 */
@Composable
fun MapsCard(
    navState: NavigationUiState,
    gpsState: GpsTelemetryState,
    hasNotificationAccess: Boolean,
    accentColor: Color,
    isDimMode: Boolean,
    onSearchMaps: () -> Unit,
    onVoiceSearchMaps: () -> Unit,
    onExpandMaps: () -> Unit,
    onLaunchWaze: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mapPlaceholder = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_maps_placeholder_1798231539368)
    } else {
        null
    }

    Surface(
        modifier = modifier
            .testTag("maps_card_container")
            .clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = CardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (navState.isActive) accentColor.copy(alpha = 0.45f) else CardBorder,
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Full-bleed dark OLED map artwork backdrop
            AsyncImage(
                model = R.drawable.img_maps_placeholder_1798231539368,
                contentDescription = "Navigation map view",
                placeholder = mapPlaceholder,
                error = mapPlaceholder,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            // Contrast scrim for crisp legibility on bright/dim OLED screens
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                OledBlack.copy(alpha = if (isDimMode) 0.58f else 0.36f),
                                Color.Transparent,
                                OledBlack.copy(alpha = if (isDimMode) 0.72f else 0.54f),
                            ),
                        ),
                    ),
            )

            // Top search bar ("Drive to…") + crimson Mic button + Expand button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onSearchMaps,
                    color = CardSurface.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("maps_search_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 14.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (navState.isActive && navState.etaSubText.isNotBlank()) {
                                "${navState.appLabel} • ${navState.etaSubText}"
                            } else {
                                "Drive to…"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (navState.isActive) TextPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentColor)
                                .clickable(onClick = onVoiceSearchMaps)
                                .testTag("maps_voice_search_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice search destination",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Expand / open native Maps fullscreen
                MapOverlaySquareButton(
                    icon = Icons.Rounded.OpenInFull,
                    contentDescription = "Open Maps fullscreen",
                    containerColor = CardSurface.copy(alpha = 0.90f),
                    iconTint = TextPrimary,
                    onClick = onExpandMaps,
                    testTag = "maps_expand_button",
                )
            }

            // Live turn-by-turn navigation notification banner (only shown when active!)
            if (navState.isActive) {
                ActiveTurnBanner(
                    navState = navState,
                    accentColor = accentColor,
                    onOpenNav = {
                        if (!MediaAccessHelper.sendPendingIntent(navState.contentIntent)) {
                            onExpandMaps()
                        }
                    },
                    onActionClick = { pendingIntent, label ->
                        if (!MediaAccessHelper.sendPendingIntent(pendingIntent)) {
                            onFeedback("Could not trigger $label.")
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 14.dp, end = 78.dp)
                        .fillMaxWidth(),
                )
            } else {
                // Clean native standby status chip over the map horizon (no fake route!)
                Surface(
                    color = CardSurface.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 14.dp, end = 78.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (hasNotificationAccess) StatusOnline else accentColor),
                            )
                            Text(
                                text = stringResource(R.string.maps_no_route),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                        }
                        Text(
                            text = if (hasNotificationAccess) {
                                stringResource(R.string.maps_start_hint)
                            } else {
                                "Enable Notification Access to mirror live Google Maps & Waze turns."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!hasNotificationAccess) {
                                Button(
                                    onClick = onRequestNotificationAccess,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentColor,
                                        contentColor = TextPrimary,
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("maps_grant_access_button"),
                                ) {
                                    Text(
                                        text = "Grant Access",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            } else {
                                Button(
                                    onClick = onExpandMaps,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentColor,
                                        contentColor = TextPrimary,
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("maps_launch_google_button"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.maps_open_google),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                                Surface(
                                    onClick = onLaunchWaze,
                                    color = CardSurfaceElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CardBorder),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("maps_launch_waze_button"),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.maps_open_waze),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right floating vertical control stack (matches reference image exactly!)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp, top = 54.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MapOverlayBadgeButton(
                    icon = Icons.Rounded.Navigation,
                    label = "3D",
                    containerColor = accentColor,
                    onClick = onExpandMaps,
                    testTag = "maps_3d_button",
                )
                MapOverlaySquareButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Zoom in in Maps",
                    containerColor = CardSurface.copy(alpha = 0.88f),
                    iconTint = TextPrimary,
                    onClick = onExpandMaps,
                    testTag = "maps_zoom_in_button",
                )
                MapOverlaySquareButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Zoom out in Maps",
                    containerColor = CardSurface.copy(alpha = 0.88f),
                    iconTint = TextPrimary,
                    onClick = onExpandMaps,
                    testTag = "maps_zoom_out_button",
                )
                MapOverlaySquareButton(
                    icon = Icons.Rounded.MyLocation,
                    contentDescription = "Recenter GPS location",
                    containerColor = accentColor,
                    iconTint = TextPrimary,
                    onClick = {
                        if (!gpsState.hasPermission) {
                            onRequestLocationPermission()
                        } else {
                            onExpandMaps()
                        }
                    },
                    testTag = "maps_recenter_button",
                )
                MapOverlaySquareButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = "Navigation diagnostics",
                    containerColor = accentColor,
                    iconTint = TextPrimary,
                    onClick = onOpenDiagnostics,
                    testTag = "maps_diagnostics_button",
                )
                MapOverlaySquareButton(
                    icon = Icons.Rounded.Layers,
                    contentDescription = "Switch to Waze",
                    containerColor = CardSurface.copy(alpha = 0.88f),
                    iconTint = TextPrimary,
                    onClick = onLaunchWaze,
                    testTag = "maps_layers_waze_button",
                )
            }

            // Bottom-left real GPS Speedometer Pill (matches reference image!)
            Surface(
                onClick = {
                    if (!gpsState.hasPermission) {
                        onRequestLocationPermission()
                    }
                },
                color = CardSurface.copy(alpha = 0.90f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
                    .testTag("maps_speed_pill"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (gpsState.hasPermission && gpsState.hasFix) {
                            "${gpsState.speedKmh.roundToInt()}"
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Text(
                        text = when {
                            gpsState.hasPermission && gpsState.hasBearing ->
                                "KM/H • ${gpsState.cardinalDirection}"
                            gpsState.hasPermission -> "KM/H"
                            else -> "TAP GPS"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveTurnBanner(
    navState: NavigationUiState,
    accentColor: Color,
    onOpenNav: () -> Unit,
    onActionClick: (android.app.PendingIntent?, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onOpenNav,
        color = CardSurface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.65f)),
        modifier = modifier.testTag("maps_active_turn_banner"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    val icon = navState.maneuverIcon
                    if (icon != null) {
                        Image(
                            bitmap = icon.asImageBitmap(),
                            contentDescription = "Turn maneuver",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(34.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = "Navigation active",
                            tint = accentColor,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = navState.appLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                    )
                    Text(
                        text = navState.instructionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (navState.detailText.isNotBlank()) {
                        Text(
                            text = navState.detailText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (navState.etaSubText.isNotBlank() || navState.actions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (navState.etaSubText.isNotBlank()) {
                        Surface(
                            color = accentColor.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = navState.etaSubText,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        navState.actions.take(2).forEach { action ->
                            TextButton(
                                onClick = { onActionClick(action.pendingIntent, action.title) },
                            ) {
                                Text(
                                    text = action.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accentColor,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapOverlaySquareButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (containerColor.alpha < 0.99f) CardBorder else Color.Transparent,
        ),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun MapOverlayBadgeButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = TextPrimary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
