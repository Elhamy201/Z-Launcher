package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AccentCrimson
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class DrawerApp(
    val id: String,
    val label: String,
    val packageName: String?,
    val icon: ImageVector,
    val accent: Color,
)

private val DrawerApps = listOf(
    DrawerApp("maps", "Google Maps", "com.google.android.apps.maps", Icons.Rounded.Map, Color(0xFF4285F4)),
    DrawerApp("waze", "Waze", "com.waze", Icons.Rounded.Navigation, Color(0xFF33CCFF)),
    DrawerApp("spotify", "Spotify", "com.spotify.music", Icons.Rounded.MusicNote, Color(0xFF1DB954)),
    DrawerApp("yt_music", "YT Music", "com.google.android.apps.youtube.music", Icons.Rounded.LibraryMusic, AccentCrimson),
    DrawerApp("youtube", "YouTube", "com.google.android.youtube", Icons.Rounded.PlayCircle, Color(0xFFFF0033)),
    DrawerApp("podcasts", "Pocket Casts", "au.com.shiftyjelly.pocketcasts", Icons.Rounded.Headphones, Color(0xFFFF6B57)),
    DrawerApp("apple_music", "Apple Music", "com.apple.android.music", Icons.Rounded.Tune, Color(0xFFFC3C44)),
    DrawerApp("settings", "Settings", null, Icons.Rounded.Settings, TextSecondary),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsDrawerSheet(
    onLaunchPackage: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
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
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Car Apps",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )

            DrawerApps.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { app ->
                        Surface(
                            onClick = {
                                onDismiss()
                                val pkg = app.packageName
                                if (pkg != null) onLaunchPackage(pkg) else onOpenSettings()
                            },
                            color = CardSurfaceElevated,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .testTag("drawer_app_${app.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(app.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = app.icon,
                                        contentDescription = app.label,
                                        tint = app.accent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
