package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.media.DrivingRouteResult
import com.example.media.GpsTelemetryState
import com.example.media.MediaAccessHelper
import com.example.media.NavigationUiState
import com.example.media.OsrmRouteHelper
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File
import kotlin.math.roundToInt

private val CartoDarkSource: OnlineTileSourceBase = XYTileSource(
    "CartoDarkMatter",
    1,
    19,
    256,
    ".png",
    arrayOf(
        "https://a.basemaps.cartocdn.com/dark_all/",
        "https://b.basemaps.cartocdn.com/dark_all/",
        "https://c.basemaps.cartocdn.com/dark_all/",
        "https://d.basemaps.cartocdn.com/dark_all/",
    ),
    "© OpenStreetMap © CARTO",
)

private val CartoLightSource: OnlineTileSourceBase = XYTileSource(
    "CartoVoyager",
    1,
    19,
    256,
    ".png",
    arrayOf(
        "https://a.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://b.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://c.basemaps.cartocdn.com/rastertiles/voyager/",
        "https://d.basemaps.cartocdn.com/rastertiles/voyager/",
    ),
    "© OpenStreetMap © CARTO",
)

private val EsriSatelliteSource: OnlineTileSourceBase = object : OnlineTileSourceBase(
    "EsriWorldImagery",
    1,
    19,
    256,
    ".jpg",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"),
    "© Esri",
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val zoom = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$zoom/$y/$x"
    }
}

private fun ensureOsmdroidConfigured(context: Context) {
    val cfg = Configuration.getInstance()
    cfg.userAgentValue = "ELauncherCarApp/1.0 (${context.packageName})"
    val base = File(context.cacheDir, "osmdroid")
    val tiles = File(base, "tiles")
    if (!tiles.exists()) tiles.mkdirs()
    cfg.osmdroidBasePath = base
    cfg.osmdroidTileCache = tiles
}

private fun buildPuckDrawable(context: Context, fillColor: Int, sizeDp: Int = 22): Drawable {
    val density = context.resources.displayMetrics.density
    val px = (sizeDp * density).toInt().coerceAtLeast(32)
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val center = px / 2f
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        alpha = 72
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
    }
    canvas.drawCircle(center, center, center * 0.96f, haloPaint)
    canvas.drawCircle(center, center, center * 0.56f, borderPaint)
    canvas.drawCircle(center, center, center * 0.40f, corePaint)
    return BitmapDrawable(context.resources, bmp)
}

/**
 * Left 60% 100% NATIVE Android Auto style Maps card powered by osmdroid MapView.
 * Never suffers from WebView CDN black screens! Supports Day/Night CARTO tiles,
 * Esri satellite layer, real pinch/pan/zoom/heading, live GPS marker & speedometer,
 * OSRM street-following driving route polylines with ETA/distance, and live Google Maps/Waze
 * turn-by-turn notification banners.
 */
@Composable
fun MapsCard(
    navState: NavigationUiState,
    gpsState: GpsTelemetryState,
    isDarkMode: Boolean,
    accentColor: Color,
    targetDestination: MapSearchResult?,
    recenterNonce: Int,
    onSearchMaps: () -> Unit,
    onVoiceSearchMaps: () -> Unit,
    onClearDestination: () -> Unit,
    onStartExternalNav: (String) -> Unit,
    onExpandMaps: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = MaterialTheme.colorScheme
    val isPreview = LocalInspectionMode.current

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var googleMapActions by remember { mutableStateOf<GoogleMapActions?>(null) }
    var userMarkerRef by remember { mutableStateOf<Marker?>(null) }
    var destMarkerRef by remember { mutableStateOf<Marker?>(null) }
    var routeLineRef by remember { mutableStateOf<Polyline?>(null) }
    var hasAutoCentered by remember { mutableStateOf(false) }

    val useGoogleMaps = remember {
        val key = BuildConfig.MAPS_API_KEY.trim()
        key.isNotEmpty() && key != "MY_MAPS_API_KEY" && !key.startsWith("MY_")
    }

    var isSatellite by remember { mutableStateOf(false) }
    var is3DHeading by remember { mutableStateOf(false) }
    var activeRoute by remember { mutableStateOf<DrivingRouteResult?>(null) }

    // Fetch real street-following driving route when a destination is selected
    LaunchedEffect(targetDestination, gpsState.hasFix) {
        val dest = targetDestination
        if (dest == null) {
            activeRoute = null
            mapViewRef?.let { map ->
                destMarkerRef?.let { map.overlays.remove(it) }
                routeLineRef?.let { map.overlays.remove(it) }
                destMarkerRef = null
                routeLineRef = null
                map.invalidate()
            }
            return@LaunchedEffect
        }

        val startLat = if (gpsState.hasFix) gpsState.latitude else 30.0444
        val startLon = if (gpsState.hasFix) gpsState.longitude else 31.2357
        val route = OsrmRouteHelper.fetchRoute(startLat, startLon, dest.latitude, dest.longitude)
        activeRoute = route

        mapViewRef?.let { map ->
            val destPoint = GeoPoint(dest.latitude, dest.longitude)
            val dm = destMarkerRef ?: Marker(map).also {
                it.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                it.icon = buildPuckDrawable(context, 0xFF14A8F0.toInt(), 24)
                map.overlays.add(it)
                destMarkerRef = it
            }
            dm.position = destPoint
            dm.title = dest.displayName.substringBefore(",")

            routeLineRef?.let { map.overlays.remove(it) }
            if (route != null && route.points.size >= 2) {
                val poly = Polyline(map).apply {
                    setPoints(route.points)
                    outlinePaint.color = accentColor.toArgb()
                    outlinePaint.strokeWidth = 14f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                }
                map.overlays.add(0, poly)
                routeLineRef = poly
                runCatching {
                    val bbox = BoundingBox.fromGeoPointsSafe(route.points)
                    map.zoomToBoundingBox(bbox, true, 96)
                }
            } else {
                map.controller.animateTo(destPoint, 15.0, 600L)
            }
            map.invalidate()
        }
    }

    // Update tile source & loading canvas colors immediately on Day/Night or Satellite toggle
    LaunchedEffect(mapViewRef, isDarkMode, isSatellite) {
        val map = mapViewRef ?: return@LaunchedEffect
        val source = when {
            isSatellite -> EsriSatelliteSource
            isDarkMode -> CartoDarkSource
            else -> CartoLightSource
        }
        map.setTileSource(source)
        map.overlayManager.tilesOverlay.loadingBackgroundColor = if (isDarkMode || isSatellite) {
            0xFF111318.toInt()
        } else {
            0xFFE5E9F0.toInt()
        }
        map.overlayManager.tilesOverlay.loadingLineColor = if (isDarkMode || isSatellite) {
            0xFF1E222D.toInt()
        } else {
            0xFFCBD4E1.toInt()
        }
        map.invalidate()
    }

    // Sync real GPS marker + auto-center once on first fix
    LaunchedEffect(mapViewRef, gpsState.hasFix, gpsState.latitude, gpsState.longitude, accentColor) {
        val map = mapViewRef ?: return@LaunchedEffect
        if (!gpsState.hasFix) return@LaunchedEffect
        val point = GeoPoint(gpsState.latitude, gpsState.longitude)
        val um = userMarkerRef ?: Marker(map).also {
            it.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            it.setInfoWindow(null)
            map.overlays.add(it)
            userMarkerRef = it
        }
        um.icon = buildPuckDrawable(context, accentColor.toArgb(), 24)
        um.position = point
        if (!hasAutoCentered && targetDestination == null) {
            hasAutoCentered = true
            map.controller.setZoom(15.5)
            map.controller.animateTo(point)
        }
        if (is3DHeading && gpsState.hasBearing) {
            map.mapOrientation = -gpsState.bearingDeg
        }
        map.invalidate()
    }

    // Handle recenter from Home button or Recenter button
    LaunchedEffect(mapViewRef, recenterNonce) {
        if (recenterNonce == 0) return@LaunchedEffect
        val map = mapViewRef ?: return@LaunchedEffect
        val target = if (gpsState.hasFix) {
            GeoPoint(gpsState.latitude, gpsState.longitude)
        } else {
            GeoPoint(30.0444, 31.2357)
        }
        map.mapOrientation = 0f
        map.controller.animateTo(target, if (gpsState.hasFix) 15.5 else 12.0, 500L)
    }

    // Update orientation when 3D/North-Up toggles
    LaunchedEffect(mapViewRef, is3DHeading) {
        val map = mapViewRef ?: return@LaunchedEffect
        map.mapOrientation = if (is3DHeading && gpsState.hasBearing) -gpsState.bearingDeg else 0f
        map.invalidate()
    }

    // Proper osmdroid lifecycle management
    DisposableEffect(lifecycleOwner, mapViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Surface(
        modifier = modifier
            .testTag("maps_card_container")
            .clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = if (isDarkMode) Color(0xFF111318) else Color(0xFFE5E9F0),
        border = BorderStroke(
            width = 1.dp,
            color = if (navState.isActive || activeRoute != null) accentColor.copy(alpha = 0.55f) else colors.outline,
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isPreview) {
                Image(
                    painter = painterResource(R.drawable.img_maps_placeholder_1798231539368),
                    contentDescription = "Maps preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (useGoogleMaps) {
                GoogleMapsContent(
                    gpsState = gpsState,
                    isDarkMode = isDarkMode,
                    isSatellite = isSatellite,
                    is3DHeading = is3DHeading,
                    accentColor = accentColor,
                    targetDestination = targetDestination,
                    activeRoute = activeRoute,
                    recenterNonce = recenterNonce,
                    onActionsReady = { googleMapActions = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("maps_native_google_view"),
                )
            } else {
                AndroidView(
                    factory = { ctx ->
                        ensureOsmdroidConfigured(ctx)
                        MapView(ctx).apply {
                            setTileSource(if (isDarkMode) CartoDarkSource else CartoLightSource)
                            setMultiTouchControls(true)
                            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                            isTilesScaledToDpi = true
                            minZoomLevel = 3.0
                            maxZoomLevel = 19.0
                            overlayManager.tilesOverlay.loadingBackgroundColor = if (isDarkMode) {
                                0xFF111318.toInt()
                            } else {
                                0xFFE5E9F0.toInt()
                            }
                            overlayManager.tilesOverlay.loadingLineColor = if (isDarkMode) {
                                0xFF1E222D.toInt()
                            } else {
                                0xFFCBD4E1.toInt()
                            }
                            val initPoint = if (gpsState.hasFix) {
                                GeoPoint(gpsState.latitude, gpsState.longitude)
                            } else {
                                GeoPoint(30.0444, 31.2357)
                            }
                            controller.setZoom(if (gpsState.hasFix) 15.5 else 12.0)
                            controller.setCenter(initPoint)
                            onResume()
                            mapViewRef = this
                        }
                    },
                    onRelease = { map ->
                        map.onPause()
                        map.onDetach()
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("maps_native_osmdroid_view"),
                )
            }

            // Top floating Android Auto Search bar ("Drive to…") + Voice Mic + Expand
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onSearchMaps,
                    color = colors.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("maps_search_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 14.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = when {
                                navState.isActive && navState.etaSubText.isNotBlank() ->
                                    "${navState.appLabel} • ${navState.etaSubText}"
                                targetDestination != null ->
                                    targetDestination.displayName.substringBefore(",")
                                else -> "Drive to…"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (navState.isActive || targetDestination != null) {
                                colors.onSurface
                            } else {
                                colors.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentColor)
                                .clickable(onClick = onVoiceSearchMaps)
                                .testTag("maps_voice_search_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice search destination",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                MapOverlaySquareButton(
                    icon = Icons.Rounded.OpenInFull,
                    contentDescription = "Open Google Maps fullscreen",
                    containerColor = colors.surface.copy(alpha = 0.94f),
                    iconTint = colors.onSurface,
                    onClick = onExpandMaps,
                    testTag = "maps_expand_button",
                )
            }

            // Live turn-by-turn banner from Google Maps / Waze OR OSRM route ETA card
            when {
                navState.isActive -> {
                    ActiveTurnBanner(
                        navState = navState,
                        accentColor = accentColor,
                        onOpenNav = {
                            if (!MediaAccessHelper.sendPendingIntent(navState.contentIntent)) {
                                onExpandMaps()
                            }
                        },
                        onActionClick = { pi, label ->
                            if (!MediaAccessHelper.sendPendingIntent(pi)) {
                                onFeedback("Could not trigger $label.")
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 12.dp, top = 70.dp, end = 74.dp)
                            .fillMaxWidth(),
                    )
                }

                targetDestination != null -> {
                    Surface(
                        color = colors.surface.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = 94.dp, end = 74.dp, bottom = 12.dp)
                            .fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val r = activeRoute
                                Text(
                                    text = if (r != null) {
                                        "${r.durationMin} min • ${"%.1f".format(r.distanceKm)} km"
                                    } else {
                                        targetDestination.displayName.substringBefore(",")
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = targetDestination.displayName.substringBefore(","),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = { onStartExternalNav(targetDestination.displayName) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentColor,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Go")
                                }
                                IconButton(
                                    onClick = onClearDestination,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear route", tint = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Right floating vertical Android Auto map control stack
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp, top = 56.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MapOverlayBadgeButton(
                    icon = Icons.Rounded.Navigation,
                    label = if (is3DHeading) "3D" else "N↑",
                    containerColor = accentColor,
                    onClick = {
                        is3DHeading = !is3DHeading
                        if (useGoogleMaps) googleMapActions?.applyHeadingMode(is3DHeading)
                    },
                    testTag = "maps_heading_button",
                )
                MapOverlaySquareButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Zoom in map",
                    containerColor = colors.surface.copy(alpha = 0.94f),
                    iconTint = colors.onSurface,
                    onClick = {
                        if (useGoogleMaps) googleMapActions?.zoomIn()
                        else mapViewRef?.controller?.zoomIn()
                    },
                    testTag = "maps_zoom_in_button",
                )
                MapOverlaySquareButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Zoom out map",
                    containerColor = colors.surface.copy(alpha = 0.94f),
                    iconTint = colors.onSurface,
                    onClick = {
                        if (useGoogleMaps) googleMapActions?.zoomOut()
                        else mapViewRef?.controller?.zoomOut()
                    },
                    testTag = "maps_zoom_out_button",
                )
                MapOverlaySquareButton(
                    icon = Icons.Rounded.MyLocation,
                    contentDescription = "Center on GPS location",
                    containerColor = accentColor,
                    iconTint = Color.White,
                    onClick = {
                        if (!gpsState.hasPermission) {
                            onRequestLocationPermission()
                        } else if (useGoogleMaps) {
                            googleMapActions?.recenter()
                        } else if (gpsState.hasFix) {
                            mapViewRef?.controller?.animateTo(
                                GeoPoint(gpsState.latitude, gpsState.longitude),
                                16.0,
                                500L,
                            )
                        } else {
                            onFeedback("Waiting for GPS signal…")
                        }
                    },
                    testTag = "maps_recenter_button",
                )
                MapOverlaySquareButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = "Navigation diagnostics",
                    containerColor = accentColor,
                    iconTint = Color.White,
                    onClick = onOpenDiagnostics,
                    testTag = "maps_diagnostics_button",
                )
                MapOverlaySquareButton(
                    icon = Icons.Rounded.Layers,
                    contentDescription = "Toggle satellite map layer",
                    containerColor = if (isSatellite) accentColor else colors.surface.copy(alpha = 0.94f),
                    iconTint = if (isSatellite) Color.White else colors.onSurface,
                    onClick = { isSatellite = !isSatellite },
                    testTag = "maps_layers_button",
                )
            }

            // Bottom-left real GPS speedometer pill
            Surface(
                onClick = {
                    if (!gpsState.hasPermission) onRequestLocationPermission()
                },
                color = colors.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .testTag("maps_speed_pill"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (gpsState.hasPermission && gpsState.hasFix) {
                            "${gpsState.speedKmh.roundToInt()}"
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = when {
                            gpsState.hasPermission && gpsState.hasBearing ->
                                "KM/H • ${gpsState.cardinalDirection}"
                            gpsState.hasPermission -> "KM/H"
                            else -> "TAP GPS"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveTurnBanner(
    navState: NavigationUiState,
    accentColor: Color,
    onOpenNav: () -> Unit,
    onActionClick: (android.app.PendingIntent?, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onOpenNav,
        color = colors.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.72f)),
        modifier = modifier.testTag("maps_active_turn_banner"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    val icon = navState.maneuverIcon
                    if (icon != null) {
                        Image(
                            bitmap = icon.asImageBitmap(),
                            contentDescription = "Turn maneuver",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(30.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = "Navigation active",
                            tint = accentColor,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = navState.appLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                    )
                    Text(
                        text = navState.instructionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (navState.detailText.isNotBlank()) {
                        Text(
                            text = navState.detailText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (navState.etaSubText.isNotBlank() || navState.actions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (navState.etaSubText.isNotBlank()) {
                        Surface(
                            color = accentColor.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = navState.etaSubText,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        navState.actions.take(2).forEach { action ->
                            TextButton(onClick = { onActionClick(action.pendingIntent, action.title) }) {
                                Text(action.title, color = accentColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapOverlaySquareButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun MapOverlayBadgeButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
