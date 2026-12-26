package com.example.media

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/**
 * Production NotificationListenerService powering all three native E-Launcher cards:
 *  - Left 60% Maps card: live Google Maps / Waze / CATEGORY_NAVIGATION notification metadata
 *  - Right 30% Music card: Spotify, YouTube Music, Apple Music, Podcasts, etc. MediaSessions
 *  - Right 70% YouTube card: YouTube / ReVanced MediaSession + rich notification artwork
 */
class MediaListenerService : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private var componentName: ComponentName? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private var musicController: MediaController? = null
    private var youtubeController: MediaController? = null
    private var pinnedMusicToken: MediaSession.Token? = null
    private var pinnedYouTubeToken: MediaSession.Token? = null
    private var currentSessions: List<MediaController> = emptyList()
    private var latestYouTubeThumb: Bitmap? = null
    private var activeNavKey: String? = null
    private var isConnected: Boolean = false

    private val musicCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publishMusicState()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publishMusicState()
        override fun onQueueChanged(queue: MutableList<MediaSession.QueueItem>?) = publishMusicState()
        override fun onQueueTitleChanged(title: CharSequence?) = publishMusicState()
        override fun onExtrasChanged(extras: Bundle?) = publishMusicState()
        override fun onSessionDestroyed() {
            pinnedMusicToken = null
            detachController(MediaChannel.MUSIC)
            refreshActiveSessions()
        }
    }

    private val youtubeCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publishYouTubeState()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publishYouTubeState()
        override fun onQueueChanged(queue: MutableList<MediaSession.QueueItem>?) = publishYouTubeState()
        override fun onQueueTitleChanged(title: CharSequence?) = publishYouTubeState()
        override fun onExtrasChanged(extras: Bundle?) = publishYouTubeState()
        override fun onSessionDestroyed() {
            pinnedYouTubeToken = null
            detachController(MediaChannel.YOUTUBE)
            refreshActiveSessions()
        }
    }

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            handleSessionsUpdated(controllers.orEmpty())
        }

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.d(TAG, "MediaListenerService connected")
        isConnected = true
        activeInstance = WeakReference(this)

        val comp = ComponentName(this, MediaListenerService::class.java)
        val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        componentName = comp
        sessionManager = manager

        // Parse any already-active navigation/YouTube notifications immediately on connect.
        scanActiveNotifications()

        if (manager == null) {
            _musicState.value = MediaUiState(
                isServiceConnected = true,
                lastError = "MediaSessionManager unavailable on this device.",
            )
            _youtubeState.value = MediaUiState(isServiceConnected = true)
            return
        }

        try {
            manager.removeOnActiveSessionsChangedListener(sessionsListener)
            manager.addOnActiveSessionsChangedListener(sessionsListener, comp, mainHandler)
            handleSessionsUpdated(manager.getActiveSessions(comp))
        } catch (se: SecurityException) {
            Log.w(TAG, "Notification listener permission revoked", se)
            _musicState.value = MediaUiState(
                isServiceConnected = false,
                lastError = "Notification Access is required to inspect media sessions.",
            )
            _youtubeState.value = MediaUiState(isServiceConnected = false)
            _navigationState.value = NavigationUiState(isServiceConnected = false)
        } catch (t: Throwable) {
            Log.e(TAG, "Error attaching MediaSessionManager listener", t)
            _musicState.value = MediaUiState(
                isServiceConnected = true,
                lastError = "Unable to monitor active media sessions.",
            )
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        Log.d(TAG, "MediaListenerService disconnected")
        cleanup()
        _musicState.value = MediaUiState(isServiceConnected = false)
        _youtubeState.value = MediaUiState(isServiceConnected = false)
        _navigationState.value = NavigationUiState(isServiceConnected = false)
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (!isConnected || sbn == null) return
        val pkg = sbn.packageName.orEmpty()

        // 1. Live turn-by-turn navigation notification (Maps / Waze / CATEGORY_NAVIGATION)
        if (isNavigationNotification(sbn)) {
            activeNavKey = sbn.key
            publishNavigationFromNotification(sbn)
        }

        // 2. Fallback artwork extraction for YouTube notifications
        if (MediaAccessHelper.isYouTubeVideoPackage(pkg)) {
            extractNotificationArtwork(sbn)?.let { bmp ->
                latestYouTubeThumb = bmp
                publishYouTubeState()
            }
            if (youtubeController == null) {
                refreshActiveSessions()
            }
        } else if (musicController == null) {
            refreshActiveSessions()
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (!isConnected || sbn == null) return
        if (sbn.key == activeNavKey || isNavigationNotification(sbn)) {
            activeNavKey = null
            // Re-scan in case another nav app (e.g., Waze behind Maps) is still navigating.
            if (!scanActiveNotifications()) {
                _navigationState.value = NavigationUiState(isServiceConnected = isConnected)
            }
        }
        if (MediaAccessHelper.isYouTubeVideoPackage(sbn.packageName.orEmpty())) {
            if (youtubeController == null) {
                latestYouTubeThumb = null
                publishYouTubeState()
            }
        }
    }

    fun refreshAll() {
        refreshActiveSessions()
        scanActiveNotifications()
    }

    fun refreshActiveSessions() {
        val manager = sessionManager ?: return
        val comp = componentName ?: return
        try {
            handleSessionsUpdated(manager.getActiveSessions(comp))
        } catch (se: SecurityException) {
            Log.w(TAG, "SecurityException refreshing active sessions", se)
            detachController(MediaChannel.MUSIC)
            detachController(MediaChannel.YOUTUBE)
            currentSessions = emptyList()
            _musicState.value = MediaUiState(isServiceConnected = false)
            _youtubeState.value = MediaUiState(isServiceConnected = false)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed refreshing active sessions", t)
        }
    }

    fun selectSession(token: MediaSession.Token) {
        val target = currentSessions.firstOrNull { it.sessionToken == token }
        if (target == null) {
            refreshActiveSessions()
            return
        }
        val channel = classifyChannel(target.packageName.orEmpty())
        if (channel == MediaChannel.YOUTUBE) {
            pinnedYouTubeToken = token
            attachController(MediaChannel.YOUTUBE, target)
        } else {
            pinnedMusicToken = token
            attachController(MediaChannel.MUSIC, target)
        }
    }

    private fun scanActiveNotifications(): Boolean {
        return try {
            val notifications = activeNotifications ?: return false
            var foundNav: StatusBarNotification? = null
            var foundYtThumb: Bitmap? = null

            for (sbn in notifications) {
                if (foundNav == null && isNavigationNotification(sbn)) {
                    foundNav = sbn
                }
                if (foundYtThumb == null && MediaAccessHelper.isYouTubeVideoPackage(sbn.packageName.orEmpty())) {
                    foundYtThumb = extractNotificationArtwork(sbn)
                }
            }

            if (foundYtThumb != null) {
                latestYouTubeThumb = foundYtThumb
                publishYouTubeState()
            }

            if (foundNav != null) {
                activeNavKey = foundNav.key
                publishNavigationFromNotification(foundNav)
                true
            } else {
                _navigationState.value = NavigationUiState(isServiceConnected = isConnected)
                false
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed scanning active notifications", t)
            false
        }
    }

    private fun isNavigationNotification(sbn: StatusBarNotification): Boolean {
        val notification = sbn.notification ?: return false
        val pkg = sbn.packageName.orEmpty()
        val isCategoryNav = notification.category == Notification.CATEGORY_NAVIGATION
        val isKnownNavOngoing = MediaAccessHelper.isNavigationPackage(pkg) && sbn.isOngoing
        return isCategoryNav || isKnownNavOngoing
    }

    private fun publishNavigationFromNotification(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: Bundle.EMPTY
        val pkg = sbn.packageName.orEmpty()
        val appLabel = MediaAccessHelper.resolveAppLabel(this, pkg)

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val infoText = extras.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString()?.trim().orEmpty()
        val summaryText = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()?.trim().orEmpty()

        val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)

        val maneuverIcon = extractNavigationIcon(notification)
        val navActions = notification.actions.orEmpty()
            .take(3)
            .mapNotNull { action ->
                val label = action.title?.toString()?.trim().orEmpty()
                if (label.isBlank()) null else NavActionItem(label, action.actionIntent)
            }

        val resolvedDetail = when {
            bigText.isNotBlank() && bigText != title -> bigText
            text.isNotBlank() && text != title -> text
            else -> ""
        }
        val resolvedEta = subText.ifBlank { infoText }

        _navigationState.value = NavigationUiState(
            isActive = title.isNotBlank() || resolvedDetail.isNotBlank() || resolvedEta.isNotBlank(),
            isServiceConnected = isConnected,
            packageName = pkg,
            appLabel = appLabel,
            instructionTitle = title.ifBlank { appLabel },
            detailText = resolvedDetail,
            etaSubText = resolvedEta,
            summaryText = summaryText,
            progress = progress,
            progressMax = progressMax,
            maneuverIcon = maneuverIcon,
            contentIntent = notification.contentIntent,
            actions = navActions,
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    private fun extractNavigationIcon(notification: Notification): Bitmap? {
        return try {
            val largeIcon = notification.getLargeIcon()?.loadDrawable(this)
            val largeBmp = MediaAccessHelper.drawableToBitmap(largeIcon, 192)
            if (largeBmp != null) return largeBmp

            val smallIcon = notification.smallIcon?.loadDrawable(this)
            MediaAccessHelper.drawableToBitmap(smallIcon, 128)
        } catch (_: Throwable) {
            null
        }
    }

    private fun extractNotificationArtwork(sbn: StatusBarNotification): Bitmap? {
        return try {
            val notification = sbn.notification ?: return null
            val extras = notification.extras
            @Suppress("DEPRECATION")
            val picture = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras?.getParcelable(Notification.EXTRA_PICTURE, Bitmap::class.java)
            } else {
                extras?.getParcelable(Notification.EXTRA_PICTURE) as? Bitmap
            }
            if (picture != null) return picture
            val largeDrawable = notification.getLargeIcon()?.loadDrawable(this)
            MediaAccessHelper.drawableToBitmap(largeDrawable, 512)
        } catch (_: Throwable) {
            null
        }
    }

    private fun classifyChannel(packageName: String): MediaChannel =
        if (MediaAccessHelper.isYouTubeVideoPackage(packageName)) MediaChannel.YOUTUBE else MediaChannel.MUSIC

    private fun handleSessionsUpdated(controllers: List<MediaController>) {
        currentSessions = controllers
        val musicCandidates = controllers.filter { classifyChannel(it.packageName.orEmpty()) == MediaChannel.MUSIC }
        val youtubeCandidates = controllers.filter { classifyChannel(it.packageName.orEmpty()) == MediaChannel.YOUTUBE }

        attachController(
            channel = MediaChannel.MUSIC,
            controller = pickPreferredController(musicCandidates, pinnedMusicToken),
        )
        attachController(
            channel = MediaChannel.YOUTUBE,
            controller = pickPreferredController(youtubeCandidates, pinnedYouTubeToken),
        )
    }

    private fun pickPreferredController(
        controllers: List<MediaController>,
        pinnedToken: MediaSession.Token?,
    ): MediaController? {
        if (controllers.isEmpty()) return null
        val pinned = pinnedToken?.let { token -> controllers.firstOrNull { it.sessionToken == token } }
        if (pinned != null) return pinned

        return controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull {
            val state = it.playbackState?.state
            state == PlaybackState.STATE_BUFFERING ||
                state == PlaybackState.STATE_CONNECTING ||
                state == PlaybackState.STATE_PAUSED
        } ?: controllers.firstOrNull()
    }

    private fun attachController(channel: MediaChannel, controller: MediaController?) {
        val current = if (channel == MediaChannel.YOUTUBE) youtubeController else musicController
        val callback = if (channel == MediaChannel.YOUTUBE) youtubeCallback else musicCallback

        if (controller?.sessionToken != current?.sessionToken) {
            current?.let { prev ->
                try {
                    prev.unregisterCallback(callback)
                } catch (_: Throwable) {
                }
            }
            if (channel == MediaChannel.YOUTUBE) {
                youtubeController = controller
            } else {
                musicController = controller
            }
            controller?.let { next ->
                try {
                    next.registerCallback(callback, mainHandler)
                } catch (t: Throwable) {
                    Log.w(TAG, "Failed registering $channel controller callback", t)
                }
            }
        }
        MediaControlBridge.setController(channel, controller)
        if (channel == MediaChannel.YOUTUBE) publishYouTubeState() else publishMusicState()
    }

    private fun detachController(channel: MediaChannel) {
        val current = if (channel == MediaChannel.YOUTUBE) youtubeController else musicController
        val callback = if (channel == MediaChannel.YOUTUBE) youtubeCallback else musicCallback
        current?.let { prev ->
            try {
                prev.unregisterCallback(callback)
            } catch (_: Throwable) {
            }
        }
        if (channel == MediaChannel.YOUTUBE) {
            youtubeController = null
        } else {
            musicController = null
        }
        MediaControlBridge.clearController(channel)
    }

    private fun cleanup() {
        isConnected = false
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        detachController(MediaChannel.MUSIC)
        detachController(MediaChannel.YOUTUBE)
        currentSessions = emptyList()
        latestYouTubeThumb = null
        activeNavKey = null
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Throwable) {
        }
        sessionManager = null
        componentName = null
    }

    private fun publishMusicState() {
        _musicState.value = buildMediaUiState(
            channel = MediaChannel.MUSIC,
            controller = musicController,
            fallbackArt = null,
        )
    }

    private fun publishYouTubeState() {
        _youtubeState.value = buildMediaUiState(
            channel = MediaChannel.YOUTUBE,
            controller = youtubeController,
            fallbackArt = latestYouTubeThumb,
        )
    }

    private fun buildMediaUiState(
        channel: MediaChannel,
        controller: MediaController?,
        fallbackArt: Bitmap?,
    ): MediaUiState {
        val channelSummaries = currentSessions
            .filter { classifyChannel(it.packageName.orEmpty()) == channel }
            .map { session ->
                val meta = session.metadata
                val pkg = session.packageName.orEmpty()
                MediaSessionSummary(
                    token = session.sessionToken,
                    packageName = pkg,
                    appLabel = MediaAccessHelper.resolveAppLabel(this, pkg),
                    title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                        ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                        ?: "Active Session",
                    isPlaying = session.playbackState?.state == PlaybackState.STATE_PLAYING,
                    isSelected = session.sessionToken == controller?.sessionToken,
                    channel = channel,
                )
            }

        if (controller == null) {
            return MediaUiState(
                isServiceConnected = isConnected,
                availableSessions = channelSummaries,
            )
        }

        val metadata = controller.metadata
        val playback = controller.playbackState
        val pkg = controller.packageName.orEmpty()
        val appLabel = MediaAccessHelper.resolveAppLabel(this, pkg)

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?.takeIf { it.isNotBlank() }
            ?: "Unknown Title"

        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
                ?.orEmpty()
                .orEmpty()

        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION)
                ?.orEmpty()
                .orEmpty()

        val albumArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: fallbackArt

        val stateCode = playback?.state ?: PlaybackState.STATE_NONE
        val isPlaying = stateCode == PlaybackState.STATE_PLAYING
        val isBuffering = stateCode == PlaybackState.STATE_BUFFERING ||
            stateCode == PlaybackState.STATE_CONNECTING

        val durationMs = (metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L)
            .coerceAtLeast(0L)
        val positionMs = (playback?.position ?: 0L).coerceAtLeast(0L)
        val speed = playback?.playbackSpeed ?: if (isPlaying) 1f else 0f
        val lastUpdateTime = playback?.lastPositionUpdateTime ?: 0L

        val actions = playback?.actions ?: 0L
        val hasActionMask = actions != 0L
        val canPlayPause = !hasActionMask ||
            (actions and (PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE)) != 0L
        val canSkipNext = !hasActionMask || (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L
        val canSkipPrev = !hasActionMask || (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L
        val canSeek = durationMs > 0L &&
            (!hasActionMask || (actions and PlaybackState.ACTION_SEEK_TO) != 0L)

        val shuffleAction = playback?.customActions?.firstOrNull { action ->
            val key = action.action.lowercase()
            val name = action.name?.toString()?.lowercase().orEmpty()
            key.contains("shuffle") || name.contains("shuffle")
        }
        val shuffleFromExtras = readShuffleStateFromExtras(controller.extras, playback?.extras)
        val shuffleFromActionName = shuffleAction?.let { action ->
            val text = "${action.action} ${action.name}".lowercase()
            text.contains("on") || text.contains("active") || text.contains("enabled") ||
                text.contains("disable") || text.contains("turn_off")
        } ?: false

        val activeQueueItemId = playback?.activeQueueItemId ?: MediaSession.QueueItem.UNKNOWN_ID.toLong()
        val parsedQueue = runCatching {
            controller.queue.orEmpty().take(30).mapNotNull { item ->
                val desc = item.description
                val itemTitle = desc.title?.toString()?.trim().orEmpty()
                if (itemTitle.isBlank()) return@mapNotNull null
                val itemSub = listOfNotNull(
                    desc.subtitle?.toString()?.trim()?.takeIf { it.isNotBlank() },
                    desc.description?.toString()?.trim()?.takeIf { it.isNotBlank() },
                ).joinToString(" • ")
                MediaQueueItemState(
                    queueId = item.queueId,
                    title = itemTitle,
                    subtitle = itemSub,
                    icon = desc.iconBitmap,
                    isActive = item.queueId == activeQueueItemId,
                )
            }
        }.getOrDefault(emptyList())
        val queueTitle = runCatching { controller.queueTitle?.toString().orEmpty() }.getOrDefault("")

        return MediaUiState(
            title = title,
            artist = artist,
            album = album,
            albumArt = albumArt,
            packageName = pkg,
            appLabel = appLabel,
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            playbackState = stateCode,
            durationMs = durationMs,
            positionMs = positionMs,
            playbackSpeed = speed,
            lastPositionUpdateTimeMs = lastUpdateTime,
            isShuffleEnabled = shuffleFromExtras ?: shuffleFromActionName,
            shuffleCustomAction = shuffleAction?.action,
            canPlayPause = canPlayPause,
            canSkipNext = canSkipNext,
            canSkipPrevious = canSkipPrev,
            canSeek = canSeek,
            hasActiveSession = true,
            isServiceConnected = isConnected,
            activeSessionToken = controller.sessionToken,
            availableSessions = channelSummaries,
            queueItems = parsedQueue,
            queueTitle = queueTitle,
            lastError = null,
        )
    }

    private fun readShuffleStateFromExtras(
        controllerExtras: Bundle?,
        playbackExtras: Bundle?,
    ): Boolean? {
        val candidateBundles = listOfNotNull(playbackExtras, controllerExtras)
        val booleanKeys = listOf(
            "shuffle",
            "shuffle_mode",
            "is_shuffle",
            "com.spotify.music.extra.SHUFFLE",
            "android.media.playback.SHUFFLE",
        )
        for (bundle in candidateBundles) {
            for (key in booleanKeys) {
                if (!bundle.containsKey(key)) continue
                @Suppress("DEPRECATION")
                val raw = bundle.get(key)
                when (raw) {
                    is Boolean -> return raw
                    is Int -> return raw > 0
                }
            }
            val compatKey = "android.support.v4.media.session.EXTRA_SHUFFLE_MODE"
            if (bundle.containsKey(compatKey)) {
                return bundle.getInt(compatKey, 0) > 0
            }
        }
        return null
    }

    companion object {
        private const val TAG = "MediaListenerService"

        private val _musicState = MutableStateFlow(MediaUiState())
        val musicState: StateFlow<MediaUiState> = _musicState.asStateFlow()

        private val _youtubeState = MutableStateFlow(MediaUiState())
        val youtubeState: StateFlow<MediaUiState> = _youtubeState.asStateFlow()

        private val _navigationState = MutableStateFlow(NavigationUiState())
        val navigationState: StateFlow<NavigationUiState> = _navigationState.asStateFlow()

        /** Alias kept for compatibility with single-stream callers. */
        val mediaState: StateFlow<MediaUiState> = musicState

        @Volatile
        private var activeInstance: WeakReference<MediaListenerService>? = null

        fun isPermissionGranted(context: Context): Boolean =
            MediaAccessHelper.isNotificationAccessEnabled(context)

        fun refreshSessions(context: Context) {
            val instance = activeInstance?.get()
            if (instance != null && instance.isConnected) {
                instance.refreshAll()
            } else {
                MediaAccessHelper.requestListenerRebind(context)
            }
        }

        fun selectSession(token: MediaSession.Token) {
            activeInstance?.get()?.selectSession(token)
        }
    }
}

/**
 * Leak-safe transport control facade supporting independent Music and YouTube MediaControllers.
 */
object MediaControlBridge {

    @Volatile
    private var musicControllerRef: WeakReference<MediaController>? = null

    @Volatile
    private var youtubeControllerRef: WeakReference<MediaController>? = null

    internal fun setController(channel: MediaChannel, controller: MediaController?) {
        val ref = controller?.let { WeakReference(it) }
        if (channel == MediaChannel.YOUTUBE) {
            youtubeControllerRef = ref
        } else {
            musicControllerRef = ref
        }
    }

    internal fun clearController(channel: MediaChannel) {
        if (channel == MediaChannel.YOUTUBE) {
            youtubeControllerRef = null
        } else {
            musicControllerRef = null
        }
    }

    fun activeController(channel: MediaChannel = MediaChannel.MUSIC): MediaController? =
        if (channel == MediaChannel.YOUTUBE) youtubeControllerRef?.get() else musicControllerRef?.get()

    fun togglePlayPause(channel: MediaChannel = MediaChannel.MUSIC): TransportResult {
        val controller = activeController(channel)
            ?: return TransportResult.Unavailable("No active ${channel.name.lowercase()} session.")
        return try {
            val state = controller.playbackState?.state
            if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
            TransportResult.Dispatched
        } catch (_: Throwable) {
            TransportResult.Unavailable("Playback toggle failed.")
        }
    }

    fun skipNext(channel: MediaChannel = MediaChannel.MUSIC): TransportResult {
        val controller = activeController(channel)
            ?: return TransportResult.Unavailable("No active ${channel.name.lowercase()} session.")
        return try {
            controller.transportControls.skipToNext()
            TransportResult.Dispatched
        } catch (_: Throwable) {
            TransportResult.Unavailable("Skip next unavailable.")
        }
    }

    fun skipPrevious(channel: MediaChannel = MediaChannel.MUSIC): TransportResult {
        val controller = activeController(channel)
            ?: return TransportResult.Unavailable("No active ${channel.name.lowercase()} session.")
        return try {
            controller.transportControls.skipToPrevious()
            TransportResult.Dispatched
        } catch (_: Throwable) {
            TransportResult.Unavailable("Skip previous unavailable.")
        }
    }

    fun seekTo(positionMs: Long, channel: MediaChannel = MediaChannel.MUSIC): TransportResult {
        val controller = activeController(channel)
            ?: return TransportResult.Unavailable("No active ${channel.name.lowercase()} session.")
        return try {
            controller.transportControls.seekTo(positionMs.coerceAtLeast(0L))
            TransportResult.Dispatched
        } catch (_: Throwable) {
            TransportResult.Unavailable("Seeking is not supported by this player.")
        }
    }

    fun seekBy(deltaMs: Long, currentPositionMs: Long, durationMs: Long, channel: MediaChannel): TransportResult {
        val target = (currentPositionMs + deltaMs).let {
            if (durationMs > 0L) it.coerceIn(0L, durationMs) else it.coerceAtLeast(0L)
        }
        return seekTo(target, channel)
    }

    fun toggleShuffle(
        shuffleCustomAction: String?,
        channel: MediaChannel = MediaChannel.MUSIC,
    ): TransportResult {
        val controller = activeController(channel)
            ?: return TransportResult.Unavailable("No active media session.")
        val action = shuffleCustomAction
            ?: controller.playbackState?.customActions?.firstOrNull {
                val key = it.action.lowercase()
                val label = it.name?.toString()?.lowercase().orEmpty()
                key.contains("shuffle") || label.contains("shuffle")
            }?.action

        return if (action != null) {
            try {
                controller.transportControls.sendCustomAction(action, Bundle.EMPTY)
                TransportResult.Dispatched
            } catch (_: Throwable) {
                TransportResult.Unavailable("Shuffle command was rejected by this player.")
            }
        } else {
            TransportResult.Unavailable("This player does not expose shuffle over MediaSession.")
        }
    }

    fun skipToQueueItem(queueId: Long, channel: MediaChannel = MediaChannel.MUSIC): TransportResult {
        val controller = activeController(channel)
            ?: return TransportResult.Unavailable("No active ${channel.name.lowercase()} session.")
        return try {
            controller.transportControls.skipToQueueItem(queueId)
            TransportResult.Dispatched
        } catch (_: Throwable) {
            TransportResult.Unavailable("Queue item selection is not supported by this player.")
        }
    }

    fun openActiveApp(context: Context, channel: MediaChannel = MediaChannel.MUSIC): Boolean =
        MediaAccessHelper.openActiveMediaApp(context, activeController(channel))
}
