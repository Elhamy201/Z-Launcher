package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.media.MediaAccessHelper
import com.example.media.MediaControlBridge
import com.example.media.MediaUiState
import com.example.media.TransportResult
import com.example.ui.theme.AccentCrimson
import com.example.ui.theme.AccentCrimsonDim
import com.example.ui.theme.AccentCrimsonGlow
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * Production-ready dark OLED car media card designed for the 60% hero slot on
 * MMB Max 5.0 AI Box landscape screens and responsive compact portrait views.
 */
@Composable
fun MediaCard(
    state: MediaUiState,
    hasNotificationAccess: Boolean,
    isCompactLayout: Boolean,
    onRequestAccess: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    // Live position interpolation while playback is active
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

        fun computeNowPosition(): Long {
            val base = state.positionMs
            val interpolated = if (state.isPlaying && state.lastPositionUpdateTimeMs > 0L) {
                val deltaMs = (SystemClock.elapsedRealtime() - state.lastPositionUpdateTimeMs)
                    .coerceAtLeast(0L)
                base + (deltaMs * state.playbackSpeed.coerceAtLeast(0f)).toLong()
            } else {
                base
            }
            return if (state.durationMs > 0L) {
                interpolated.coerceIn(0L, state.durationMs)
            } else {
                interpolated.coerceAtLeast(0L)
            }
        }

        displayPositionMs = computeNowPosition()
        while (state.isPlaying) {
            delay(500L)
            displayPositionMs = computeNowPosition()
        }
    }

    val glowAlpha by animateColorAsState(
        targetValue = if (state.isPlaying && hasNotificationAccess) {
            AccentCrimsonGlow
        } else {
            AccentCrimsonDim.copy(alpha = 0.25f)
        },
        animationSpec = tween(durationMillis = 500),
        label = "media_glow",
    )

    Surface(
        modifier = modifier
            .testTag("media_card_container")
            .clip(RoundedCornerShape(28.dp))
            .drawBehind {
                drawRect(color = CardSurface)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(glowAlpha.copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.35f),
                        radius = size.maxDimension * 0.72f,
                    ),
                )
            },
        color = Color.Transparent,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (state.isPlaying && hasNotificationAccess) {
                AccentCrimson.copy(alpha = 0.32f)
            } else {
                CardBorder
            },
        ),
    ) {
        when {
            !hasNotificationAccess -> {
                PermissionRequiredContent(
                    onGrantClick = onRequestAccess,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp, vertical = 28.dp),
                )
            }

            else -> {
                ActiveMediaContent(
                    state = state,
                    displayPositionMs = displayPositionMs,
                    isUserSeeking = isUserSeeking,
                    seekFraction = seekFraction,
                    isCompactLayout = isCompactLayout,
                    onSeekValueChange = { fraction ->
                        isUserSeeking = true
                        seekFraction = fraction.coerceIn(0f, 1f)
                    },
                    onSeekFinished = {
                        val targetMs = (seekFraction * state.durationMs).toLong()
                        displayPositionMs = targetMs
                        isUserSeeking = false
                        val result = MediaControlBridge.seekTo(targetMs)
                        if (result is TransportResult.Unavailable) onFeedback(result.message)
                    },
                    onShuffleClick = {
                        val result = MediaControlBridge.toggleShuffle(state.shuffleCustomAction)
                        if (result is TransportResult.Unavailable) onFeedback(result.message)
                    },
                    onPreviousClick = {
                        val result = MediaControlBridge.skipPrevious()
                        if (result is TransportResult.Unavailable) onFeedback(result.message)
                    },
                    onPlayPauseClick = {
                        val result = MediaControlBridge.togglePlayPause()
                        if (result is TransportResult.Unavailable) onFeedback(result.message)
                    },
                    onNextClick = {
                        val result = MediaControlBridge.skipNext()
                        if (result is TransportResult.Unavailable) onFeedback(result.message)
                    },
                    onOpenPlayerClick = {
                        val opened = if (state.hasActiveSession) {
                            MediaControlBridge.openActiveApp(context)
                        } else {
                            false
                        }
                        if (!opened) {
                            onFeedback(
                                if (state.packageName.isNotBlank()) {
                                    "Could not open ${state.appLabel}."
                                } else {
                                    "Open Spotify or YouTube Music to start playback."
                                },
                            )
                        }
                    },
                    onLaunchShortcut = onLaunchApp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isCompactLayout) 20.dp else 24.dp),
                )
            }
        }
    }
}

@Composable
private fun PermissionRequiredContent(
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(AccentCrimsonDim)
                .border(1.dp, AccentCrimson.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = AccentCrimson,
                modifier = Modifier.size(34.dp),
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            text = stringResource(R.string.media_access_title),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.media_access_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        )

        Spacer(Modifier.height(22.dp))

        Button(
            onClick = onGrantClick,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentCrimson,
                contentColor = TextPrimary,
            ),
            modifier = Modifier
                .height(54.dp)
                .testTag("grant_notification_access_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.media_grant_access),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun ActiveMediaContent(
    state: MediaUiState,
    displayPositionMs: Long,
    isUserSeeking: Boolean,
    seekFraction: Float,
    isCompactLayout: Boolean,
    onSeekValueChange: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    onShuffleClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onOpenPlayerClick: () -> Unit,
    onLaunchShortcut: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top status pill row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                color = CardSurfaceElevated,
                shape = CircleShape,
                border = BorderStroke(1.dp, CardBorderSubtle),
                modifier = Modifier
                    .testTag("active_source_chip")
                    .clickable(enabled = state.hasActiveSession, onClick = onOpenPlayerClick),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.isPlaying) {
                        MiniEqualizerBars(color = AccentCrimson)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.hasActiveSession) StatusOnline
                                    else if (state.isServiceConnected) StatusWarning
                                    else TextMuted,
                                ),
                        )
                    }
                    Text(
                        text = when {
                            state.hasActiveSession && state.appLabel.isNotBlank() ->
                                state.appLabel.uppercase()
                            state.isServiceConnected -> "LISTENER READY"
                            else -> "BINDING SERVICE"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        maxLines = 1,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (state.hasActiveSession) state.playbackStateLabel() else "STANDBY",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.isPlaying) AccentCrimson else TextMuted,
                    modifier = Modifier.padding(end = 6.dp),
                )
                if (state.hasActiveSession) {
                    IconButton(
                        onClick = onOpenPlayerClick,
                        modifier = Modifier.testTag("open_active_player_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.media_open_app),
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Center hero: album art + track metadata
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompactLayout) 16.dp else 22.dp),
        ) {
            AlbumArtFrame(
                state = state,
                modifier = Modifier
                    .size(if (isCompactLayout) 108.dp else 148.dp)
                    .aspectRatio(1f),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = if (state.hasActiveSession) {
                        state.title.ifBlank { stringResource(R.string.media_unknown_title) }
                    } else {
                        stringResource(R.string.media_nothing_playing)
                    },
                    style = if (isCompactLayout) {
                        MaterialTheme.typography.headlineMedium
                    } else {
                        MaterialTheme.typography.headlineLarge
                    },
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier
                        .basicMarquee(iterations = Int.MAX_VALUE)
                        .testTag("media_track_title"),
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = when {
                        state.hasActiveSession && state.subtitle.isNotBlank() -> state.subtitle
                        state.hasActiveSession -> state.appLabel
                        else -> stringResource(R.string.media_tap_play_hint)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("media_track_subtitle"),
                )

                if (!state.hasActiveSession) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onLaunchShortcut("com.spotify.music") },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_open_spotify_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = AccentCrimson,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Spotify",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                        }
                        OutlinedButton(
                            onClick = { onLaunchShortcut("com.google.android.apps.youtube.music") },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_open_ytmusic_btn"),
                        ) {
                            Text(
                                text = "YT Music",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Progress bar + tabular timestamps
        val progress = when {
            isUserSeeking -> seekFraction
            state.durationMs > 0L -> (displayPositionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
        val shownCurrentMs = if (isUserSeeking && state.durationMs > 0L) {
            (seekFraction * state.durationMs).toLong()
        } else {
            displayPositionMs
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Slider(
                value = progress,
                onValueChange = onSeekValueChange,
                onValueChangeFinished = onSeekFinished,
                enabled = state.hasActiveSession && state.canSeek,
                colors = SliderDefaults.colors(
                    thumbColor = AccentCrimson,
                    activeTrackColor = AccentCrimson,
                    inactiveTrackColor = CardBorder,
                    disabledThumbColor = TextMuted.copy(alpha = 0.4f),
                    disabledActiveTrackColor = TextMuted.copy(alpha = 0.4f),
                    disabledInactiveTrackColor = CardBorderSubtle,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("media_seek_slider"),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDuration(shownCurrentMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.hasActiveSession) TextSecondary else TextMuted,
                )
                Text(
                    text = if (state.durationMs > 0L) formatDuration(state.durationMs) else "--:--",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Glove-friendly car transport controls (all >= 48dp touch targets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            IconButton(
                onClick = onShuffleClick,
                enabled = state.hasActiveSession,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("media_shuffle_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = stringResource(R.string.media_shuffle),
                    tint = when {
                        !state.hasActiveSession -> TextMuted.copy(alpha = 0.45f)
                        state.isShuffleEnabled -> AccentCrimson
                        else -> TextSecondary
                    },
                    modifier = Modifier.size(26.dp),
                )
            }

            IconButton(
                onClick = onPreviousClick,
                enabled = state.hasActiveSession && state.canSkipPrevious,
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(CardSurfaceElevated)
                    .testTag("media_previous_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.media_previous),
                    tint = if (state.hasActiveSession && state.canSkipPrevious) TextPrimary else TextMuted,
                    modifier = Modifier.size(34.dp),
                )
            }

            // Primary Crimson Play / Pause Hero Control
            Surface(
                onClick = onPlayPauseClick,
                enabled = state.hasActiveSession && state.canPlayPause,
                shape = CircleShape,
                color = if (state.hasActiveSession) AccentCrimson else CardSurfaceElevated,
                border = if (!state.hasActiveSession) BorderStroke(1.dp, CardBorder) else null,
                modifier = Modifier
                    .size(72.dp)
                    .testTag("media_play_pause_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (state.isBuffering) {
                        CircularProgressIndicator(
                            color = TextPrimary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(30.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.media_play_pause),
                            tint = if (state.hasActiveSession) TextPrimary else TextMuted,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
            }

            IconButton(
                onClick = onNextClick,
                enabled = state.hasActiveSession && state.canSkipNext,
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(CardSurfaceElevated)
                    .testTag("media_next_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.media_next),
                    tint = if (state.hasActiveSession && state.canSkipNext) TextPrimary else TextMuted,
                    modifier = Modifier.size(34.dp),
                )
            }

            IconButton(
                onClick = onOpenPlayerClick,
                enabled = state.hasActiveSession,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("media_launch_source_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = stringResource(R.string.media_open_app),
                    tint = if (state.hasActiveSession) TextSecondary else TextMuted.copy(alpha = 0.45f),
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
private fun AlbumArtFrame(
    state: MediaUiState,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_album_placeholder_1798231029674)
    } else {
        null
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(CardSurfaceElevated)
            .border(
                width = 1.dp,
                color = if (state.isPlaying) AccentCrimson.copy(alpha = 0.45f) else CardBorder,
                shape = RoundedCornerShape(22.dp),
            ),
        contentAlignment = Alignment.Center,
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
}

@Composable
private fun MiniEqualizerBars(color: Color) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(510, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3",
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(12.dp),
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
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

private fun formatDuration(durationMs: Long): String {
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
