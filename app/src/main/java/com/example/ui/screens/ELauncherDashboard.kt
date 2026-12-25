package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.media.GpsTelemetryTracker
import com.example.media.MediaAccessHelper
import com.example.media.MediaListenerService
import com.example.ui.components.AppsDrawerSheet
import com.example.ui.components.DashboardBottomDock
import com.example.ui.components.DiagnosticsSheet
import com.example.ui.components.MapsCard
import com.example.ui.components.MusicPlayerCard
import com.example.ui.components.YouTubeCard
import com.example.ui.theme.AccentCrimson
import com.example.ui.theme.OledBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val AmbientAccents = listOf(
    AccentCrimson,          // #FF3B5C Signature E-Launcher Crimson
    Color(0xFF3B82F6),      // Cobalt Blue
    Color(0xFF10B981),      // Emerald
    Color(0xFFFF9F0A),      // Amber Cockpit
)

/**
 * E-Launcher main dashboard implementing the exact reference split layout:
 *  - Left 60% width: Native Maps / Turn-by-Turn Navigation + live GPS Speedometer
 *  - Right 40% width:
 *      - Upper 30% height: Native Music Player (Spotify, YT Music, Apple Music, Podcasts)
 *      - Lower 70% height: Native YouTube Video Player
 *  - Bottom slim dock: Clock, Date, Day/Night, Home, Apps, Voice, Maps shortcut, Ambient, Settings
 */
@Composable
fun ELauncherDashboard() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val musicState by MediaListenerService.musicState.collectAsStateWithLifecycle()
    val youtubeState by MediaListenerService.youtubeState.collectAsStateWithLifecycle()
    val navState by MediaListenerService.navigationState.collectAsStateWithLifecycle()

    val gpsTracker = remember(context) { GpsTelemetryTracker(context) }
    val gpsState by gpsTracker.state.collectAsStateWithLifecycle()

    var hasNotificationAccess by remember {
        mutableStateOf(MediaAccessHelper.isNotificationAccessEnabled(context))
    }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showAppsDrawer by remember { mutableStateOf(false) }
    var isDimMode by remember { mutableStateOf(false) }
    var accentIndex by remember { mutableIntStateOf(0) }
    val accentColor = AmbientAccents[accentIndex % AmbientAccents.size]

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            gpsTracker.refreshPermissionAndStart()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Location permission needed for live GPS speed.")
            }
        }
    }

    // Re-sync Notification Access, MediaSession binding, and foreground GPS on lifecycle changes
    DisposableEffect(lifecycleOwner, context, gpsTracker) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val granted = MediaAccessHelper.isNotificationAccessEnabled(context)
                    hasNotificationAccess = granted
                    if (granted) {
                        MediaListenerService.refreshSessions(context)
                    }
                    gpsTracker.refreshPermissionAndStart()
                }
                Lifecycle.Event.ON_STOP -> gpsTracker.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            gpsTracker.stop()
        }
    }

    // Live digital clock matching reference ("9:17 PM" / "Fri, Dec 25")
    var clockText by remember { mutableStateOf("--:--") }
    var ampmText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("h:mm", Locale.getDefault())
        val ampmFmt = SimpleDateFormat("a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        while (true) {
            val now = Date()
            clockText = timeFmt.format(now)
            ampmText = ampmFmt.format(now).uppercase(Locale.getDefault())
            dateText = dateFmt.format(now)
            delay(15_000L)
        }
    }

    val openAccessSettings: () -> Unit = {
        if (!MediaAccessHelper.openNotificationAccessSettings(context)) {
            scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.media_settings_open_error))
            }
        }
    }

    val launchApp: (String) -> Unit = { pkg ->
        if (!MediaAccessHelper.launchPackage(context, pkg)) {
            val label = MediaAccessHelper.resolveAppLabel(context, pkg)
            scope.launch {
                snackbarHostState.showSnackbar("$label is not installed on this device.")
            }
        }
    }

    val openGoogleMapsSearch: () -> Unit = {
        val geoUri = if (gpsState.hasFix) {
            Uri.parse("geo:${gpsState.latitude},${gpsState.longitude}?q=")
        } else {
            Uri.parse("geo:0,0?q=")
        }
        val intent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val started = runCatching { context.startActivity(intent); true }.getOrDefault(false)
        if (!started) launchApp("com.google.android.apps.maps")
    }

    val triggerVoiceAssistant: () -> Unit = {
        val voiceIntents = listOf(
            Intent(RecognizerIntent.ACTION_VOICE_SEARCH_HANDS_FREE),
            Intent(Intent.ACTION_VOICE_COMMAND),
            Intent(RecognizerIntent.ACTION_WEB_SEARCH),
        )
        val launched = voiceIntents.any { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent); true }.getOrDefault(false)
        }
        if (!launched) {
            scope.launch {
                snackbarHostState.showSnackbar("Voice assistant is unavailable on this device.")
            }
        }
    }

    val requestLocation: () -> Unit = {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        )
    }

    Scaffold(
        containerColor = OledBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OledBlack)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                val isLandscapeSplit = maxWidth >= 680.dp || maxWidth > maxHeight

                if (isLandscapeSplit) {
                    // Exact 60% Left Maps / 40% Right (30% Upper Music + 70% Lower YouTube)
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MapsCard(
                            navState = navState,
                            gpsState = gpsState,
                            hasNotificationAccess = hasNotificationAccess,
                            accentColor = accentColor,
                            isDimMode = isDimMode,
                            onSearchMaps = openGoogleMapsSearch,
                            onVoiceSearchMaps = triggerVoiceAssistant,
                            onExpandMaps = { launchApp("com.google.android.apps.maps") },
                            onLaunchWaze = { launchApp("com.waze") },
                            onRequestLocationPermission = requestLocation,
                            onRequestNotificationAccess = openAccessSettings,
                            onOpenDiagnostics = { showDiagnostics = true },
                            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            modifier = Modifier
                                .weight(0.60f)
                                .fillMaxHeight(),
                        )

                        Column(
                            modifier = Modifier
                                .weight(0.40f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MusicPlayerCard(
                                state = musicState,
                                hasNotificationAccess = hasNotificationAccess,
                                accentColor = accentColor,
                                onRequestAccess = openAccessSettings,
                                onOpenQueueSheet = { showDiagnostics = true },
                                onLaunchDefaultMusic = {
                                    if (!MediaAccessHelper.launchPackage(context, "com.spotify.music")) {
                                        launchApp("com.google.android.apps.youtube.music")
                                    }
                                },
                                onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.30f),
                            )

                            YouTubeCard(
                                state = youtubeState,
                                hasNotificationAccess = hasNotificationAccess,
                                accentColor = accentColor,
                                isDimMode = isDimMode,
                                onRequestAccess = openAccessSettings,
                                onOpenYouTubeApp = {
                                    if (!MediaAccessHelper.launchPackage(context, "com.google.android.youtube")) {
                                        launchApp("app.revanced.android.youtube")
                                    }
                                },
                                onOpenQueueSheet = { showDiagnostics = true },
                                onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.70f),
                            )
                        }
                    }
                } else {
                    // Responsive portrait stack keeping Maps / Music / YouTube proportions clean
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MapsCard(
                            navState = navState,
                            gpsState = gpsState,
                            hasNotificationAccess = hasNotificationAccess,
                            accentColor = accentColor,
                            isDimMode = isDimMode,
                            onSearchMaps = openGoogleMapsSearch,
                            onVoiceSearchMaps = triggerVoiceAssistant,
                            onExpandMaps = { launchApp("com.google.android.apps.maps") },
                            onLaunchWaze = { launchApp("com.waze") },
                            onRequestLocationPermission = requestLocation,
                            onRequestNotificationAccess = openAccessSettings,
                            onOpenDiagnostics = { showDiagnostics = true },
                            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp),
                        )

                        MusicPlayerCard(
                            state = musicState,
                            hasNotificationAccess = hasNotificationAccess,
                            accentColor = accentColor,
                            onRequestAccess = openAccessSettings,
                            onOpenQueueSheet = { showDiagnostics = true },
                            onLaunchDefaultMusic = {
                                if (!MediaAccessHelper.launchPackage(context, "com.spotify.music")) {
                                    launchApp("com.google.android.apps.youtube.music")
                                }
                            },
                            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(166.dp),
                        )

                        YouTubeCard(
                            state = youtubeState,
                            hasNotificationAccess = hasNotificationAccess,
                            accentColor = accentColor,
                            isDimMode = isDimMode,
                            onRequestAccess = openAccessSettings,
                            onOpenYouTubeApp = {
                                if (!MediaAccessHelper.launchPackage(context, "com.google.android.youtube")) {
                                    launchApp("app.revanced.android.youtube")
                                }
                            },
                            onOpenQueueSheet = { showDiagnostics = true },
                            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp),
                        )
                    }
                }
            }

            // Slim bottom dock bar matching reference layout
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                DashboardBottomDock(
                    clockText = clockText,
                    ampmText = ampmText,
                    dateText = dateText,
                    isDimMode = isDimMode,
                    accentColor = accentColor,
                    isCompactLayout = maxWidth < 680.dp,
                    onToggleDayNight = { isDimMode = !isDimMode },
                    onHomeClick = {
                        showDiagnostics = false
                        showAppsDrawer = false
                        MediaListenerService.refreshSessions(context)
                    },
                    onAppsClick = { showAppsDrawer = true },
                    onVoiceClick = triggerVoiceAssistant,
                    onMapsShortcutClick = { launchApp("com.google.android.apps.maps") },
                    onQuickAddClick = { showAppsDrawer = true },
                    onAmbientClick = { accentIndex = (accentIndex + 1) % AmbientAccents.size },
                    onSettingsClick = { showDiagnostics = true },
                )
            }
        }
    }

    if (showDiagnostics) {
        DiagnosticsSheet(
            navState = navState,
            gpsState = gpsState,
            musicState = musicState,
            youtubeState = youtubeState,
            hasNotificationAccess = hasNotificationAccess,
            accentColor = accentColor,
            onSelectSession = { session -> MediaListenerService.selectSession(session.token) },
            onDismiss = { showDiagnostics = false },
            onRebind = {
                MediaListenerService.refreshSessions(context)
                hasNotificationAccess = MediaAccessHelper.isNotificationAccessEnabled(context)
                gpsTracker.refreshPermissionAndStart()
                scope.launch { snackbarHostState.showSnackbar("Native listeners refreshed.") }
            },
            onOpenAccessSettings = {
                showDiagnostics = false
                openAccessSettings()
            },
        )
    }

    if (showAppsDrawer) {
        AppsDrawerSheet(
            onLaunchPackage = launchApp,
            onOpenSettings = {
                if (!MediaAccessHelper.openSystemSettings(context)) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Unable to open system settings.")
                    }
                }
            },
            onDismiss = { showAppsDrawer = false },
        )
    }
}
