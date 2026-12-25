package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.media.GpsTelemetryState
import com.example.media.MediaSessionSummary
import com.example.media.MediaUiState
import com.example.media.NavigationUiState
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsSheet(
    navState: NavigationUiState,
    gpsState: GpsTelemetryState,
    musicState: MediaUiState,
    youtubeState: MediaUiState,
    hasNotificationAccess: Boolean,
    accentColor: Color,
    onSelectSession: (MediaSessionSummary) -> Unit,
    onDismiss: () -> Unit,
    onRebind: () -> Unit,
    onOpenAccessSettings: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Native Feed Diagnostics & Queue",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
            Text(
                text = "Live status of Maps, GPS, Music, and YouTube bindings.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )

            Surface(
                color = CardSurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    DiagnosticRow(
                        label = "Notification Access",
                        value = if (hasNotificationAccess) "GRANTED" else "REQUIRED",
                        highlight = if (hasNotificationAccess) StatusOnline else accentColor,
                    )
                    DiagnosticRow(
                        label = "Listener Binding",
                        value = if (musicState.isServiceConnected || youtubeState.isServiceConnected) {
                            "CONNECTED"
                        } else {
                            "DISCONNECTED"
                        },
                        highlight = if (musicState.isServiceConnected || youtubeState.isServiceConnected) {
                            StatusOnline
                        } else {
                            StatusWarning
                        },
                    )
                    DiagnosticRow(
                        label = "Maps Navigation",
                        value = if (navState.isActive) navState.appLabel.uppercase() else "IDLE",
                        highlight = if (navState.isActive) StatusOnline else TextMuted,
                    )
                    DiagnosticRow(
                        label = "GPS Telemetry",
                        value = when {
                            gpsState.hasPermission && gpsState.hasFix -> "${gpsState.provider} FIX"
                            gpsState.hasPermission -> "WAITING FIX"
                            else -> "NO PERMISSION"
                        },
                        highlight = if (gpsState.hasFix) StatusOnline else TextSecondary,
                    )
                    DiagnosticRow(
                        label = "Music Session (30%)",
                        value = if (musicState.hasActiveSession) {
                            "${musicState.appLabel} • ${musicState.playbackStateLabel()}"
                        } else {
                            "NONE"
                        },
                    )
                    DiagnosticRow(
                        label = "YouTube Session (70%)",
                        value = if (youtubeState.hasActiveSession) {
                            "${youtubeState.appLabel} • ${youtubeState.playbackStateLabel()}"
                        } else {
                            "NONE"
                        },
                    )
                }
            }

            // Combined session switcher for active Music & YouTube sources
            val allSessions = (musicState.availableSessions + youtubeState.availableSessions)
            if (allSessions.isNotEmpty()) {
                Text(
                    text = "ACTIVE MEDIA SESSIONS (${allSessions.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allSessions.forEach { session ->
                        Surface(
                            onClick = { onSelectSession(session) },
                            color = if (session.isSelected) accentColor.copy(alpha = 0.16f) else CardSurfaceElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (session.isSelected) accentColor.copy(alpha = 0.55f) else CardBorder,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${session.appLabel} • ${session.channel.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (session.isSelected) accentColor else TextSecondary,
                                    )
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = if (session.isPlaying) "PLAYING" else "PAUSED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (session.isPlaying) StatusOnline else TextMuted,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onRebind,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("diagnostics_rebind_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Rebind", color = TextPrimary)
                }
                Button(
                    onClick = onOpenAccessSettings,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("diagnostics_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Access Settings")
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    highlight: Color = TextPrimary,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = highlight,
        )
    }
}
