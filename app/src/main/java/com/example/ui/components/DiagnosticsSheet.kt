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
import androidx.compose.material.icons.rounded.Home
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
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsSheet(
    navState: NavigationUiState,
    gpsState: GpsTelemetryState,
    musicState: MediaUiState,
    youtubeState: MediaUiState,
    hasNotificationAccess: Boolean,
    isDefaultLauncher: Boolean,
    accentColor: Color,
    onRequestDefaultLauncher: () -> Unit,
    onSelectSession: (MediaSessionSummary) -> Unit,
    onDismiss: () -> Unit,
    onRebind: () -> Unit,
    onOpenAccessSettings: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Launcher & Native Diagnostics",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onSurface,
            )

            Surface(
                color = colors.surfaceContainerHigh,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    DiagnosticRow(
                        label = "Default Home Launcher",
                        value = if (isDefaultLauncher) "ACTIVE" else "NOT SET",
                        highlight = if (isDefaultLauncher) StatusOnline else accentColor,
                    )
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
                    )
                    DiagnosticRow(
                        label = "GPS Telemetry",
                        value = when {
                            gpsState.hasPermission && gpsState.hasFix -> "${gpsState.provider} FIX"
                            gpsState.hasPermission -> "WAITING FIX"
                            else -> "NO PERMISSION"
                        },
                    )
                    DiagnosticRow(
                        label = "Music Session",
                        value = if (musicState.hasActiveSession) "${musicState.appLabel} (${musicState.queueItems.size}q)" else "NONE",
                    )
                    DiagnosticRow(
                        label = "YouTube Session",
                        value = if (youtubeState.hasActiveSession) "${youtubeState.appLabel} (${youtubeState.queueItems.size}q)" else "NONE",
                    )
                }
            }

            if (!isDefaultLauncher) {
                Button(
                    onClick = {
                        onDismiss()
                        onRequestDefaultLauncher()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("diagnostics_set_home_launcher_button"),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Set E-Launcher as Default Home App")
                }
            }

            val allSessions = musicState.availableSessions + youtubeState.availableSessions
            if (allSessions.isNotEmpty()) {
                Text(
                    text = "ACTIVE MEDIA SESSIONS (${allSessions.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allSessions.forEach { session ->
                        Surface(
                            onClick = { onSelectSession(session) },
                            color = if (session.isSelected) colors.primaryContainer else colors.surfaceContainerHigh,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (session.isSelected) accentColor.copy(alpha = 0.6f) else colors.outline,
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
                                        color = if (session.isSelected) accentColor else colors.onSurfaceVariant,
                                    )
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = if (session.isPlaying) "PLAYING" else "PAUSED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (session.isPlaying) StatusOnline else colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onRebind,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("diagnostics_rebind_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Rebind", color = colors.onSurface)
                }
                Button(
                    onClick = onOpenAccessSettings,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White,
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
    highlight: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = highlight,
        )
    }
}
