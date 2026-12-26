package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.media.GpsTelemetryTracker
import com.example.media.InstalledAppsLoader
import com.example.media.LauncherRoleHelper
import com.example.media.MediaAccessHelper
import com.example.media.MediaChannel
import com.example.media.MediaControlBridge
import com.example.media.MediaListenerService
import com.example.media.TransportResult
import com.example.ui.components.AppsDrawerSheet
import com.example.ui.components.DashboardBottomDock
import com.example.ui.components.DiagnosticsSheet
import com.example.ui.components.MapSearchResult
import com.example.ui.components.MapSearchSheet
import com.example.ui.components.MapsCard
import com.example.ui.components.MediaQueueSheet
import com.example.ui.components.MusicPlayerCard
import com.example.ui.components.YouTubeCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * E-Launcher main dashboard:
 *  - Left 60% width: Live Interactive Leaflet Map (dark/light tiles) + GPS Speed + live nav banner
 *  - Right 40% width:
 *      - Upper 30% height: Native Music Player (Spotify, YT Music, Apple Music, Podcasts)
 *      - Lower 70% height: Native YouTube Card (metadata mirror + playable embedded YouTube player)
 *  - Bottom dock: Clock, Day/Night full theme toggle, Home, All Apps, Voice, Maps pin, Ambient, Settings
 */
@Composable
fun ELauncherDashboard(
    isDarkMode: Boolean,
    accentColor: Color,
    homeTriggerNonce: Int,
    onToggleDayNight: () -> Unit,
    onCycleAccent: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = MaterialTheme.colorScheme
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
    var isDefaultLauncher by remember {
        mutableStateOf(LauncherRoleHelper.isDefaultLauncher(context))
    }
    var homePromptDismissed by remember { mutableStateOf(false) }

    var showDiagnostics by remember { mutableStateOf(false) }
    var showAppsDrawer by remember { mutableStateOf(false) }
    var showMapSearch by remember { mutableStateOf(false) }
    var activeQueueChannel by remember { mutableStateOf<MediaChannel?>(null) }
    var isEmbeddedYouTubeOpen by remember { mutableStateOf(false) }
    var embeddedYouTubeUrl by remember { mutableStateOf("https://m.youtube.com") }
    var selectedDestination by remember { mutableStateOf<MapSearchResult?>(null) }
    var recenterNonce by remember { mutableIntStateOf(0) }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        isDefaultLauncher = LauncherRoleHelper.isDefaultLauncher(context)
        if (isDefaultLauncher) {
            scope.launch { snackbarHostState.showSnackbar("E-Launcher is now your default Home app.") }
        }
    }

    val requestDefaultLauncher: () -> Unit = {
        val intent = LauncherRoleHelper.buildRequestHomeIntent(context)
        if (intent != null) {
            val ok = runCatching { homeRoleLauncher.launch(intent); true }.getOrDefault(false)
            if (!ok) LauncherRoleHelper.openHomeSettingsFallback(context)
        } else {
            LauncherRoleHelper.openHomeSettingsFallback(context)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            gpsTracker.refreshPermissionAndStart()
            recenterNonce++
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Location permission needed for live GPS position & speed.")
            }
        }
    }

    val resetToHome: () -> Unit = {
        showDiagnostics = false
        showAppsDrawer = false
        showMapSearch = false
        activeQueueChannel = null
        isEmbeddedYouTubeOpen = false
        recenterNonce++
        MediaListenerService.refreshSessions(context)
    }

    // Respond to hardware/system HOME button delivered via MainActivity.onNewIntent
    LaunchedEffect(homeTriggerNonce) {
        if (homeTriggerNonce > 0) resetToHome()
    }

    DisposableEffect(lifecycleOwner, context, gpsTracker) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val granted = MediaAccessHelper.isNotificationAccessEnabled(context)
                    hasNotificationAccess = granted
                    isDefaultLauncher = LauncherRoleHelper.isDefaultLauncher(context)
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

    // Live clock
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

    val navigateExternalQuery: (String) -> Unit = { q ->
        val navIntent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${Uri.encode(q)}")).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val started = runCatching { context.startActivity(navIntent); true }.getOrDefault(false)
        if (!started) {
            val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(q)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (!runCatching { context.startActivity(geoIntent); true }.getOrDefault(false)) {
                launchApp("com.google.android.apps.maps")
            }
        }
    }

    val triggerVoiceAssistant: () -> Unit = {
        val voiceIntents = listOf(
            Intent(RecognizerIntent.ACTION_VOICE_SEARCH_HANDS_FREE),
            Intent(Intent.ACTION_VOICE_COMMAND),
            Intent(Intent.ACTION_WEB_SEARCH),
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

    val isHomeActive = !showDiagnostics && !showAppsDrawer && !showMapSearch &&
        activeQueueChannel == null && !isEmbeddedYouTubeOpen

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Non-blocking prompt asking to replace the current Android Home Launcher
            AnimatedVisibility(visible = !isDefaultLauncher && !homePromptDismissed) {
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("set_default_launcher_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Set E-Launcher as your default Home launcher?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = requestDefaultLauncher,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("banner_set_home_button"),
                            ) {
                                Text("Set Default")
                            }
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = { homePromptDismissed = true },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss prompt",
                                    tint = colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                val isLandscapeSplit = maxWidth >= 680.dp || maxWidth > maxHeight

                if (isLandscapeSplit) {
                    // 60% Left Maps / 40% Right (30% Music + 70% YouTube)
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MapsCard(
                            navState = navState,
                            gpsState = gpsState,
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            targetDestination = selectedDestination,
                            recenterNonce = recenterNonce,
                            onSearchMaps = { showMapSearch = true },
                            onVoiceSearchMaps = triggerVoiceAssistant,
                            onClearDestination = { selectedDestination = null },
                            onStartExternalNav = navigateExternalQuery,
                            onExpandMaps = { launchApp("com.google.android.apps.maps") },
                            onRequestLocationPermission = requestLocation,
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
                                onOpenQueueSheet = { activeQueueChannel = MediaChannel.MUSIC },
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
                                isEmbeddedPlayerOpen = isEmbeddedYouTubeOpen,
                                embeddedTargetUrl = embeddedYouTubeUrl,
                                onEmbeddedPlayerOpenChange = { isEmbeddedYouTubeOpen = it },
                                onEmbeddedUrlChange = { embeddedYouTubeUrl = it },
                                onRequestAccess = openAccessSettings,
                                onOpenYouTubeApp = {
                                    if (!MediaAccessHelper.launchPackage(context, "com.google.android.youtube")) {
                                        if (!MediaAccessHelper.launchPackage(context, "app.revanced.android.youtube")) {
                                            embeddedYouTubeUrl = "https://m.youtube.com"
                                            isEmbeddedYouTubeOpen = true
                                        }
                                    }
                                },
                                onOpenQueueSheet = { activeQueueChannel = MediaChannel.YOUTUBE },
                                onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.70f),
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MapsCard(
                            navState = navState,
                            gpsState = gpsState,
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            targetDestination = selectedDestination,
                            recenterNonce = recenterNonce,
                            onSearchMaps = { showMapSearch = true },
                            onVoiceSearchMaps = triggerVoiceAssistant,
                            onClearDestination = { selectedDestination = null },
                            onStartExternalNav = navigateExternalQuery,
                            onExpandMaps = { launchApp("com.google.android.apps.maps") },
                            onRequestLocationPermission = requestLocation,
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
                            onOpenQueueSheet = { activeQueueChannel = MediaChannel.MUSIC },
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
                            isEmbeddedPlayerOpen = isEmbeddedYouTubeOpen,
                            embeddedTargetUrl = embeddedYouTubeUrl,
                            onEmbeddedPlayerOpenChange = { isEmbeddedYouTubeOpen = it },
                            onEmbeddedUrlChange = { embeddedYouTubeUrl = it },
                            onRequestAccess = openAccessSettings,
                            onOpenYouTubeApp = {
                                if (!MediaAccessHelper.launchPackage(context, "com.google.android.youtube")) {
                                    if (!MediaAccessHelper.launchPackage(context, "app.revanced.android.youtube")) {
                                        embeddedYouTubeUrl = "https://m.youtube.com"
                                        isEmbeddedYouTubeOpen = true
                                    }
                                }
                            },
                            onOpenQueueSheet = { activeQueueChannel = MediaChannel.YOUTUBE },
                            onFeedback = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp),
                        )
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                DashboardBottomDock(
                    clockText = clockText,
                    ampmText = ampmText,
                    dateText = dateText,
                    isDarkMode = isDarkMode,
                    isHomeActive = isHomeActive,
                    accentColor = accentColor,
                    isCompactLayout = maxWidth < 680.dp,
                    onToggleDayNight = onToggleDayNight,
                    onHomeClick = {
                        resetToHome()
                        scope.launch { snackbarHostState.showSnackbar("Home view reset & refreshed.") }
                    },
                    onAppsClick = { showAppsDrawer = true },
                    onVoiceClick = triggerVoiceAssistant,
                    onMapsShortcutClick = { launchApp("com.google.android.apps.maps") },
                    onQuickAddClick = { showAppsDrawer = true },
                    onAmbientClick = onCycleAccent,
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
            isDefaultLauncher = isDefaultLauncher,
            accentColor = accentColor,
            onRequestDefaultLauncher = requestDefaultLauncher,
            onSelectSession = { session -> MediaListenerService.selectSession(session.token) },
            onDismiss = { showDiagnostics = false },
            onRebind = {
                MediaListenerService.refreshSessions(context)
                hasNotificationAccess = MediaAccessHelper.isNotificationAccessEnabled(context)
                isDefaultLauncher = LauncherRoleHelper.isDefaultLauncher(context)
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
            isDefaultLauncher = isDefaultLauncher,
            onRequestDefaultLauncher = requestDefaultLauncher,
            onLaunchApp = { app ->
                if (!InstalledAppsLoader.launchInstalledApp(context, app)) {
                    scope.launch { snackbarHostState.showSnackbar("Could not open ${app.label}.") }
                }
            },
            onDismiss = { showAppsDrawer = false },
        )
    }

    if (showMapSearch) {
        MapSearchSheet(
            onSelectDestination = { result ->
                selectedDestination = result
                scope.launch {
                    snackbarHostState.showSnackbar("Pinned ${result.displayName.substringBefore(",")}")
                }
            },
            onNavigateExternal = navigateExternalQuery,
            onDismiss = { showMapSearch = false },
        )
    }

    val queueChannel = activeQueueChannel
    if (queueChannel != null) {
        val stateForChannel = if (queueChannel == MediaChannel.YOUTUBE) youtubeState else musicState
        MediaQueueSheet(
            channel = queueChannel,
            mediaState = stateForChannel,
            allSessions = musicState.availableSessions + youtubeState.availableSessions,
            onSelectQueueItem = { item ->
                val res = MediaControlBridge.skipToQueueItem(item.queueId, queueChannel)
                if (res is TransportResult.Unavailable) {
                    scope.launch { snackbarHostState.showSnackbar(res.message) }
                }
            },
            onSelectSession = { session ->
                MediaListenerService.selectSession(session.token)
            },
            onLoadYouTubeUrl = { url ->
                embeddedYouTubeUrl = url
                isEmbeddedYouTubeOpen = true
            },
            onOpenNativeApp = {
                if (queueChannel == MediaChannel.YOUTUBE) {
                    if (!MediaAccessHelper.launchPackage(context, "com.google.android.youtube")) {
                        isEmbeddedYouTubeOpen = true
                    }
                } else {
                    launchApp("com.spotify.music")
                }
            },
            onDismiss = { activeQueueChannel = null },
        )
    }
}
