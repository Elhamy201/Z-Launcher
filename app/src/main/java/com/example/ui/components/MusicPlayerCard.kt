package com.example.ui.components

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * Right upper 30% compact native Music Player card (Spotify, YT Music, Apple Music, Podcasts).
 * Strictly reads live Android MediaSession metadata and sends native transport controls.
 */
@Composable
fun MusicPlayerCard(
    state: MediaUiState,
    hasNotificationAccess: Boolean,
    accentColor: Color,
    onRequestAccess: () -> Unit,
    onOpenQueueSheet: () -> Unit,
    onLaunchDefaultMusic: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var displayPositionMs by remember(state.positionMs, state.lastPositionUpdateTimeMs, state.isPlaying) {
        mutableLongStateOf(state.positionMs.coerceIn(0L, state.durationMs.coerceAtLeast(0L)))
    }
    var isUserSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(
        state.isPlaying,
        state.positionMs,
        state.lastPositionUpdateTimeMs,
        state.playbackSpeed,
        state.durationMs,
        isUserSeeking,
    ) {
        if (!state.hasActiveSession || isUserSeeking) return@LaunchedEffect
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

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_album_placeholder_1798231029674)
    } else {
        null
    }

    Surface(
        modifier = modifier
            .testTag("music_player_card")
            .clip(RoundedCornerShape(24.dp))
            .drawBehind {
                drawRect(color = CardSurface)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = if (state.isPlaying) 0.20f else 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.25f),
                        radius = size.maxDimension * 0.68f,
                    ),
                )
            },
        color = Color.Transparent,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (state.isPlaying) 0.45f else 0.24f)),
    ) {
        if (!hasNotificationAccess) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Music Player",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Grant access for Spotify & YT Music",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = onRequestAccess,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("music_grant_access_button"),
                ) {
                    Text("Enable", style = MaterialTheme.typography.labelLarge)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Row 1: Album Art + Marquee Title/Subtitle + Queue & Expand icons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardSurfaceElevated)
                            .border(1.dp, CardBorder, RoundedCornerShape(12.dp)),
                    ) {
                        val art = state.albumArt
                        if (art != null) {
                            Image(
                                bitmap = art.asImageBitmap(),
                                contentDescription = stringResource(R.string.media_album_art),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            AsyncImage(
                                model = R.drawable.img_album_placeholder_1798231029674,
                                contentDescription = stringResource(R.string.media_album_art),
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (state.hasActiveSession) {
                                    state.title.ifBlank { stringResource(R.string.media_unknown_title) }
                                } else {
                                    stringResource(R.string.music_no_playback)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .basicMarquee(iterations = Int.MAX_VALUE)
                                    .testTag("music_track_title"),
                            )
                            if (state.isPlaying) {
                                CompactEqBars(color = accentColor)
                            }
                        }
                        Text(
                            text = when {
                                state.hasActiveSession && state.subtitle.isNotBlank() -> state.subtitle
                                state.hasActiveSession -> state.appLabel
                                else -> stringResource(R.string.media_tap_play_hint)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("music_track_subtitle"),
                        )
                    }

                    // Queue / Sessions button
                    CompactSquareIconButton(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Active music sessions",
                        onClick = onOpenQueueSheet,
                        testTag = "music_queue_button",
                    )

                    // Expand / Open active music app
                    CompactSquareIconButton(
                        icon = Icons.Rounded.OpenInFull,
                        contentDescription = stringResource(R.string.media_open_app),
                        onClick = {
                            val opened = if (state.hasActiveSession) {
                                MediaControlBridge.openActiveApp(context, MediaChannel.MUSIC)
                            } else {
                                false
                            }
                            if (!opened) onLaunchDefaultMusic()
                        },
                        testTag = "music_expand_button",
                    )
                }

                // Row 2: Compact Seek Slider + Timestamps
                val progress = when {
                    isUserSeeking -> seekFraction
                    state.durationMs > 0L -> (displayPositionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                    else -> 0f
                }
                val currentMs = if (isUserSeeking && state.durationMs > 0L) {
                    (seekFraction * state.durationMs).toLong()
                } else {
                    displayPositionMs
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = formatMediaTime(currentMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.hasActiveSession) TextSecondary else TextMuted,
                    )
                    Slider(
                        value = progress,
                        onValueChange = {
                            isUserSeeking = true
                            seekFraction = it.coerceIn(0f, 1f)
                        },
                        onValueChangeFinished = {
                            val target = (seekFraction * state.durationMs).toLong()
                            displayPositionMs = target
                            isUserSeeking = false
                            val result = MediaControlBridge.seekTo(target, MediaChannel.MUSIC)
                            if (result is TransportResult.Unavailable) onFeedback(result.message)
                        },
                        enabled = state.hasActiveSession && state.canSeek,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = CardBorder,
                            disabledThumbColor = TextMuted.copy(alpha = 0.4f),
                            disabledActiveTrackColor = TextMuted.copy(alpha = 0.4f),
                            disabledInactiveTrackColor = CardBorderSubtle,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .testTag("music_seek_slider"),
                    )
                    Text(
                        text = if (state.durationMs > 0L) formatMediaTime(state.durationMs) else "--:--",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }

                // Row 3: Shuffle | Prev / Play-Pause / Next | Volume panel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CompactSquareIconButton(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = stringResource(R.string.media_shuffle),
                        iconTint = if (state.isShuffleEnabled) accentColor else TextSecondary,
                        enabled = state.hasActiveSession,
                        onClick = {
                            val res = MediaControlBridge.toggleShuffle(
                                state.shuffleCustomAction,
                                MediaChannel.MUSIC,
                            )
                            if (res is TransportResult.Unavailable) onFeedback(res.message)
                        },
                        testTag = "music_shuffle_button",
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CompactSquareIconButton(
                            icon = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.media_previous),
                            enabled = state.hasActiveSession && state.canSkipPrevious,
                            onClick = {
                                val res = MediaControlBridge.skipPrevious(MediaChannel.MUSIC)
                                if (res is TransportResult.Unavailable) onFeedback(res.message)
                            },
                            testTag = "music_previous_button",
                        )

                        Surface(
                            onClick = {
                                if (!state.hasActiveSession) {
                                    onLaunchDefaultMusic()
                                } else {
                                    val res = MediaControlBridge.togglePlayPause(MediaChannel.MUSIC)
                                    if (res is TransportResult.Unavailable) onFeedback(res.message)
                                }
                            },
                            shape = CircleShape,
                            color = accentColor,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("music_play_pause_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.media_play_pause),
                                    tint = TextPrimary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }

                        CompactSquareIconButton(
                            icon = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.media_next),
                            enabled = state.hasActiveSession && state.canSkipNext,
                            onClick = {
                                val res = MediaControlBridge.skipNext(MediaChannel.MUSIC)
                                if (res is TransportResult.Unavailable) onFeedback(res.message)
                            },
                            testTag = "music_next_button",
                        )
                    }

                    CompactSquareIconButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Adjust media volume",
                        onClick = {
                            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                            audio?.adjustStreamVolume(
                                AudioManager.STREAM_MUSIC,
                                AudioManager.ADJUST_SAME,
                                AudioManager.FLAG_SHOW_UI,
                            )
                        },
                        testTag = "music_volume_button",
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactSquareIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    iconTint: Color = TextPrimary,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = CardSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CardBorderSubtle),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) iconTint else TextMuted.copy(alpha = 0.45f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
internal fun CompactEqBars(color: Color) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val a by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq_a",
    )
    val b by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq_b",
    )
    val c by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq_c",
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(12.dp),
    ) {
        listOf(a, b, c).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((12f * fraction).dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

internal fun formatMediaTime(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
