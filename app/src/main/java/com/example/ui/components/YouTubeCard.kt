package com.example.ui.components

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.media.MediaChannel
import com.example.media.MediaControlBridge
import com.example.media.MediaUiState
import com.example.media.TransportResult
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * Right lower 70% native YouTube Video card matching the reference dashboard aesthetic.
 * Mirrors live YouTube / ReVanced MediaSession metadata, video thumbnail, playback progress,
 * and sends real transport controls directly to YouTube.
 */
@Composable
fun YouTubeCard(
    state: MediaUiState,
    hasNotificationAccess: Boolean,
    accentColor: Color,
    isDimMode: Boolean,
    onRequestAccess: () -> Unit,
    onOpenYouTubeApp: () -> Unit,
    onOpenQueueSheet: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var displayPositionMs by remember(state.positionMs, state.lastPositionUpdateTimeMs, state.isPlaying) {
        mutableLongStateOf(state.positionMs.coerceIn(0L, state.durationMs.coerceAtLeast(0L)))
    }
    LaunchedEffect(
        state.isPlaying,
        state.positionMs,
        state.lastPositionUpdateTimeMs,
        state.playbackSpeed,
        state.durationMs,
    ) {
        if (!state.hasActiveSession) return@LaunchedEffect
        fun nowPos(): Long {
            val raw = if (state.isPlaying && state.lastPositionUpdateTimeMs > 0L) {
                val delta = (SystemClock.elapsedRealtime() - state.lastPositionUpdateTimeMs).coerceAtLeast(0L)
                state.positionMs + (delta * state.playbackSpeed.coerceAtLeast(0f)).toLong()
            } else {
                state.positionMs
            }
            return if (state.durationMs > 0L) raw.coerceIn(0L, state.durationMs) else raw.coerceAtLeast(0L)
        }
        displayPositionMs = nowPos()
        while (state.isPlaying) {
            delay(500L)
            displayPositionMs = nowPos()
        }
    }

    val placeholderPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_dashboard_backdrop_1798231030674)
    } else {
        null
    }

    Surface(
        modifier = modifier
            .testTag("youtube_card_container")
            .clip(RoundedCornerShape(24.dp)),
        color = CardSurface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            color = accentColor.copy(alpha = if (state.isPlaying) 0.50f else 0.24f),
        ),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Upper hero thumbnail / video stage (occupies majority of the 70% card)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable {
                        if (state.hasActiveSession) {
                            if (!MediaControlBridge.openActiveApp(context, MediaChannel.YOUTUBE)) {
                                onOpenYouTubeApp()
                            }
                        } else {
                            onOpenYouTubeApp()
                        }
                    },
            ) {
                val thumb = state.albumArt
                if (thumb != null) {
                    Image(
                        bitmap = thumb.asImageBitmap(),
                        contentDescription = "YouTube video thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AsyncImage(
                        model = R.drawable.img_dashboard_backdrop_1798231030674,
                        contentDescription = "YouTube backdrop",
                        placeholder = placeholderPainter,
                        error = placeholderPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Cinematic dark bottom gradient for crisp text contrast
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    OledBlack.copy(alpha = 0.25f),
                                    OledBlack.copy(alpha = if (isDimMode) 0.45f else 0.18f),
                                    OledBlack.copy(alpha = 0.90f),
                                ),
                            ),
                        ),
                )

                // Top-right Park-Safe badge + Expand icon (matches reference!)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = CardSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (state.isPlaying) {
                                CompactEqBars(color = accentColor)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = if (state.isPlaying) "LIVE" else "Park-Safe",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (state.hasActiveSession) {
                                if (!MediaControlBridge.openActiveApp(context, MediaChannel.YOUTUBE)) {
                                    onOpenYouTubeApp()
                                }
                            } else {
                                onOpenYouTubeApp()
                            }
                        },
                        color = CardSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("youtube_expand_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = stringResource(R.string.youtube_open_app),
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // Centered Hero Play / Pause button (matches reference!)
                Surface(
                    onClick = {
                        when {
                            !hasNotificationAccess -> onRequestAccess()
                            !state.hasActiveSession -> onOpenYouTubeApp()
                            else -> {
                                val res = MediaControlBridge.togglePlayPause(MediaChannel.YOUTUBE)
                                if (res is TransportResult.Unavailable) onFeedback(res.message)
                            }
                        }
                    },
                    shape = CircleShape,
                    color = accentColor,
                    modifier = Modifier
                        .size(72.dp)
                        .align(Alignment.Center)
                        .testTag("youtube_hero_play_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or pause YouTube",
                            tint = TextPrimary,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }

                // Bottom-left real metadata over dark scrim
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val metaLine = when {
                        !hasNotificationAccess -> "YouTube • Notification Access Needed"
                        state.hasActiveSession -> buildList {
                            add(state.appLabel.ifBlank { "YouTube" })
                            if (state.artist.isNotBlank()) add(state.artist)
                            if (state.durationMs > 0L) {
                                add("${formatMediaTime(displayPositionMs)} / ${formatMediaTime(state.durationMs)}")
                            } else {
                                add(state.playbackStateLabel())
                            }
                        }.joinToString(" • ")
                        else -> "YouTube • Standby"
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            !hasNotificationAccess -> "Enable Notification Access"
                            state.hasActiveSession -> state.title.ifBlank { "YouTube Video" }
                            else -> stringResource(R.string.youtube_no_video)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier
                            .basicMarquee(iterations = Int.MAX_VALUE)
                            .testTag("youtube_video_title"),
                    )
                }

                // Subtle bottom crimson progress track when video has known duration
                if (state.hasActiveSession && state.durationMs > 0L) {
                    val fraction = (displayPositionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = accentColor,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter),
                    )
                }
            }

            // Bottom transport control strip (matches reference: Prev | Watch | Next | Queue)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardSurface)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = {
                            val res = MediaControlBridge.skipPrevious(MediaChannel.YOUTUBE)
                            if (res is TransportResult.Unavailable) onFeedback(res.message)
                        },
                        enabled = state.hasActiveSession && state.canSkipPrevious,
                        color = CardSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorderSubtle),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("youtube_previous_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous video",
                                tint = if (state.hasActiveSession && state.canSkipPrevious) TextPrimary else TextMuted,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            when {
                                !hasNotificationAccess -> onRequestAccess()
                                !state.hasActiveSession -> onOpenYouTubeApp()
                                else -> {
                                    val res = MediaControlBridge.togglePlayPause(MediaChannel.YOUTUBE)
                                    if (res is TransportResult.Unavailable) onFeedback(res.message)
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = TextPrimary,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("youtube_watch_button"),
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                !hasNotificationAccess -> "Enable"
                                state.isPlaying -> "Pause"
                                else -> "Watch"
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    Surface(
                        onClick = {
                            val res = MediaControlBridge.skipNext(MediaChannel.YOUTUBE)
                            if (res is TransportResult.Unavailable) onFeedback(res.message)
                        },
                        enabled = state.hasActiveSession && state.canSkipNext,
                        color = CardSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorderSubtle),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("youtube_next_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next video",
                                tint = if (state.hasActiveSession && state.canSkipNext) TextPrimary else TextMuted,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenQueueSheet,
                    color = CardSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CardBorderSubtle),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("youtube_queue_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "Session queue",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Queue",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                        )
                    }
                }
            }
        }
    }
}
