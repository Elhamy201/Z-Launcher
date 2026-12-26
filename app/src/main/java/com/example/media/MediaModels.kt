package com.example.media

import android.app.PendingIntent
import android.graphics.Bitmap
import android.media.session.MediaSession
import android.media.session.PlaybackState

/**
 * Separates live MediaSession streams between the 30% Music Player card and the 70% YouTube card.
 */
enum class MediaChannel {
    MUSIC,
    YOUTUBE,
}

/**
 * Immutable snapshot of an active media session (Music or YouTube) presented to Compose UI.
 */
data class MediaUiState(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArt: Bitmap? = null,
    val packageName: String = "",
    val appLabel: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val playbackState: Int = PlaybackState.STATE_NONE,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val lastPositionUpdateTimeMs: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val shuffleCustomAction: String? = null,
    val canPlayPause: Boolean = false,
    val canSkipNext: Boolean = false,
    val canSkipPrevious: Boolean = false,
    val canSeek: Boolean = false,
    val hasActiveSession: Boolean = false,
    val isServiceConnected: Boolean = false,
    val activeSessionToken: MediaSession.Token? = null,
    val availableSessions: List<MediaSessionSummary> = emptyList(),
    val queueItems: List<MediaQueueItemState> = emptyList(),
    val queueTitle: String = "",
    val lastError: String? = null,
) {
    val hasDuration: Boolean
        get() = durationMs > 0L

    val subtitle: String
        get() = listOf(artist, album)
            .filter { it.isNotBlank() }
            .joinToString(" • ")

    fun playbackStateLabel(): String = when (playbackState) {
        PlaybackState.STATE_PLAYING -> "PLAYING"
        PlaybackState.STATE_PAUSED -> "PAUSED"
        PlaybackState.STATE_BUFFERING -> "BUFFERING"
        PlaybackState.STATE_CONNECTING -> "CONNECTING"
        PlaybackState.STATE_SKIPPING_TO_NEXT -> "NEXT"
        PlaybackState.STATE_SKIPPING_TO_PREVIOUS -> "PREVIOUS"
        PlaybackState.STATE_FAST_FORWARDING -> "SEEKING FWD"
        PlaybackState.STATE_REWINDING -> "SEEKING REV"
        PlaybackState.STATE_STOPPED -> "STOPPED"
        PlaybackState.STATE_ERROR -> "ERROR"
        else -> "IDLE"
    }
}

/**
 * Lightweight summary of an active MediaController session so drivers can switch
 * between multiple audio players directly inside the compact Music card.
 */
data class MediaSessionSummary(
    val token: MediaSession.Token,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val isPlaying: Boolean,
    val isSelected: Boolean,
    val channel: MediaChannel,
)

/**
 * Selectable item parsed directly from a MediaController's live queue metadata.
 */
data class MediaQueueItemState(
    val queueId: Long,
    val title: String,
    val subtitle: String,
    val icon: Bitmap? = null,
    val isActive: Boolean = false,
)

/**
 * Native action button parsed from a navigation app's live StatusBarNotification.
 */
data class NavActionItem(
    val title: String,
    val pendingIntent: PendingIntent?,
)

/**
 * Immutable snapshot of live turn-by-turn navigation metadata parsed from Google Maps,
 * Waze, or any app emitting a CATEGORY_NAVIGATION notification.
 */
data class NavigationUiState(
    val isActive: Boolean = false,
    val isServiceConnected: Boolean = false,
    val packageName: String = "",
    val appLabel: String = "",
    val instructionTitle: String = "",
    val detailText: String = "",
    val etaSubText: String = "",
    val summaryText: String = "",
    val progress: Int = 0,
    val progressMax: Int = 0,
    val maneuverIcon: Bitmap? = null,
    val contentIntent: PendingIntent? = null,
    val actions: List<NavActionItem> = emptyList(),
    val updatedAtMs: Long = 0L,
) {
    val hasProgress: Boolean
        get() = progressMax > 0 && progress in 0..progressMax
}

/**
 * Live hardware GPS telemetry read directly from Android's LocationManager when granted.
 */
data class GpsTelemetryState(
    val hasPermission: Boolean = false,
    val hasFix: Boolean = false,
    val speedKmh: Float = 0f,
    val bearingDeg: Float = 0f,
    val hasBearing: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracyM: Float = 0f,
    val provider: String = "",
) {
    val cardinalDirection: String
        get() {
            if (!hasBearing) return "--"
            val normalized = ((bearingDeg % 360f) + 360f) % 360f
            val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
            val index = (((normalized + 22.5f) / 45f).toInt()) % 8
            return dirs[index]
        }
}

/**
 * Result of dispatching a transport action through MediaControlBridge.
 */
sealed interface TransportResult {
    data object Dispatched : TransportResult
    data class Unavailable(val message: String) : TransportResult
}
