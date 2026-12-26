package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.media.MediaChannel
import com.example.media.MediaQueueItemState
import com.example.media.MediaSessionSummary
import com.example.media.MediaUiState
import java.net.URLEncoder

private val YouTubeDrivingHubs = listOf(
    "Music Mix" to "driving music mix",
    "Live Radio" to "live lofi radio",
    "Podcasts" to "car podcast",
    "News Live" to "live news",
    "Car Reviews" to "car reviews",
    "Synthwave" to "synthwave drive mix",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaQueueSheet(
    channel: MediaChannel,
    mediaState: MediaUiState,
    allSessions: List<MediaSessionSummary>,
    onSelectQueueItem: (MediaQueueItemState) -> Unit,
    onSelectSession: (MediaSessionSummary) -> Unit,
    onLoadYouTubeUrl: (String) -> Unit,
    onOpenNativeApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isYouTube = channel == MediaChannel.YOUTUBE
    var ytQuery by remember { mutableStateOf("") }

    fun submitYouTubeSearch(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        onLoadYouTubeUrl("https://m.youtube.com/results?search_query=$encoded")
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (isYouTube) "YouTube Queue & Search" else "Music Queue & Sources",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onSurface,
            )

            if (isYouTube) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = ytQuery,
                        onValueChange = { ytQuery = it },
                        placeholder = { Text("Search YouTube videos…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submitYouTubeSearch(ytQuery) }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("queue_youtube_search_input"),
                    )
                    Button(
                        onClick = { submitYouTubeSearch(ytQuery) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("queue_youtube_search_button"),
                    ) {
                        Text("Play")
                    }
                }

                // Live YouTube topic search chips (real results loaded directly in card!)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(YouTubeDrivingHubs) { (label, query) ->
                        Surface(
                            onClick = { submitYouTubeSearch(query) },
                            color = colors.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onSurface,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            onLoadYouTubeUrl("https://m.youtube.com")
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("queue_open_in_card_youtube"),
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("YouTube Home")
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenNativeApp()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("queue_open_native_youtube"),
                    ) {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Native App", color = colors.onSurface)
                    }
                }
            }

            if (mediaState.queueItems.isNotEmpty()) {
                Text(
                    text = "LIVE METADATA QUEUE (${mediaState.queueItems.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(mediaState.queueItems, key = { it.queueId }) { item ->
                        Surface(
                            onClick = {
                                onSelectQueueItem(item)
                                onDismiss()
                            },
                            color = if (item.isActive) colors.primaryContainer else colors.surfaceContainerHigh,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (item.isActive) colors.primary.copy(alpha = 0.6f) else colors.outlineVariant,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (item.icon != null) {
                                        Image(
                                            bitmap = item.icon.asImageBitmap(),
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.matchParentSize(),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isYouTube) Icons.Rounded.PlayArrow else Icons.Rounded.QueueMusic,
                                            contentDescription = null,
                                            tint = colors.primary,
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.subtitle.isNotBlank()) {
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (item.isActive) {
                                    Text(
                                        text = "NOW",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (allSessions.isNotEmpty()) {
                Text(
                    text = "ACTIVE ANDROID MEDIA SESSIONS (${allSessions.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allSessions.forEach { session ->
                        Surface(
                            onClick = {
                                onSelectSession(session)
                                onDismiss()
                            },
                            color = if (session.isSelected) colors.primaryContainer else colors.surfaceContainerHigh,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (session.isSelected) colors.primary.copy(alpha = 0.6f) else colors.outlineVariant,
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
                                        color = if (session.isSelected) colors.primary else colors.onSurfaceVariant,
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
                                    color = if (session.isPlaying) colors.primary else colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
