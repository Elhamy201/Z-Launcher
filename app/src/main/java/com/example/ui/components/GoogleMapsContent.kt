package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.media.DrivingRouteResult
import com.example.media.GpsTelemetryState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.JointType
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.RoundCap
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

/**
 * Controller callbacks exposed by the native Google Maps SDK surface to MapsCard overlays.
 */
class GoogleMapActions(
    val zoomIn: () -> Unit,
    val zoomOut: () -> Unit,
    val recenter: () -> Unit,
    val applyHeadingMode: (Boolean) -> Unit,
)

/**
 * Authentic Android Auto style native Google Maps SDK composable using maps-compose.
 * Features dark/night JSON vector styling, live traffic, 3D buildings, driving tilt,
 * satellite hybrid toggle, GPS MyLocation dot, destination pin, and OSRM route polyline.
 */
@Composable
fun GoogleMapsContent(
    gpsState: GpsTelemetryState,
    isDarkMode: Boolean,
    isSatellite: Boolean,
    is3DHeading: Boolean,
    accentColor: Color,
    targetDestination: MapSearchResult?,
    activeRoute: DrivingRouteResult?,
    recenterNonce: Int,
    onActionsReady: (GoogleMapActions) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initialTarget = remember {
        if (gpsState.hasFix) LatLng(gpsState.latitude, gpsState.longitude)
        else LatLng(30.0444, 31.2357)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.Builder()
            .target(initialTarget)
            .zoom(if (gpsState.hasFix) 15.5f else 12f)
            .tilt(if (is3DHeading) 50f else 0f)
            .build()
    }

    var hasAutoCentered by remember { mutableStateOf(false) }

    val darkMapStyle = remember(context) {
        runCatching {
            MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style_android_auto_dark)
        }.getOrNull()
    }

    val mapProperties = remember(isDarkMode, isSatellite, gpsState.hasPermission, darkMapStyle) {
        MapProperties(
            mapType = if (isSatellite) MapType.HYBRID else MapType.NORMAL,
            mapStyleOptions = if (isDarkMode && !isSatellite) darkMapStyle else null,
            isTrafficEnabled = true,
            isBuildingEnabled = true,
            isMyLocationEnabled = gpsState.hasPermission,
            minZoomPreference = 3f,
            maxZoomPreference = 20f,
        )
    }

    val uiSettings = remember {
        MapUiSettings(
            compassEnabled = false,
            myLocationButtonEnabled = false,
            zoomControlsEnabled = false,
            mapToolbarEnabled = false,
            tiltGesturesEnabled = true,
            rotationGesturesEnabled = true,
            zoomGesturesEnabled = true,
            scrollGesturesEnabled = true,
        )
    }

    LaunchedEffect(cameraPositionState, gpsState.hasFix, gpsState.latitude, gpsState.longitude, gpsState.bearingDeg) {
        onActionsReady(
            GoogleMapActions(
                zoomIn = {
                    scope.launch {
                        cameraPositionState.animate(CameraUpdateFactory.zoomIn(), 260)
                    }
                },
                zoomOut = {
                    scope.launch {
                        cameraPositionState.animate(CameraUpdateFactory.zoomOut(), 260)
                    }
                },
                recenter = {
                    scope.launch {
                        val target = if (gpsState.hasFix) {
                            LatLng(gpsState.latitude, gpsState.longitude)
                        } else {
                            LatLng(30.0444, 31.2357)
                        }
                        val pos = CameraPosition.Builder()
                            .target(target)
                            .zoom(if (gpsState.hasFix) 16f else 12f)
                            .tilt(if (is3DHeading) 52f else 0f)
                            .bearing(if (is3DHeading && gpsState.hasBearing) gpsState.bearingDeg else 0f)
                            .build()
                        cameraPositionState.animate(CameraUpdateFactory.newCameraPosition(pos), 500)
                    }
                },
                applyHeadingMode = { enabled ->
                    scope.launch {
                        val target = cameraPositionState.position.target
                        val pos = CameraPosition.Builder()
                            .target(target)
                            .zoom(if (enabled) cameraPositionState.position.zoom.coerceAtLeast(15.5f) else cameraPositionState.position.zoom)
                            .tilt(if (enabled) 52f else 0f)
                            .bearing(if (enabled && gpsState.hasBearing) gpsState.bearingDeg else 0f)
                            .build()
                        cameraPositionState.animate(CameraUpdateFactory.newCameraPosition(pos), 450)
                    }
                },
            ),
        )
    }

    // Auto-center once on first GPS fix
    LaunchedEffect(gpsState.hasFix, gpsState.latitude, gpsState.longitude) {
        if (!gpsState.hasFix || hasAutoCentered || targetDestination != null) return@LaunchedEffect
        hasAutoCentered = true
        cameraPositionState.animate(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(LatLng(gpsState.latitude, gpsState.longitude))
                    .zoom(15.5f)
                    .tilt(if (is3DHeading) 52f else 0f)
                    .build(),
            ),
            600,
        )
    }

    // Frame active driving route smoothly when searched
    LaunchedEffect(activeRoute, targetDestination) {
        val route = activeRoute
        val dest = targetDestination
        if (route != null && route.points.size >= 2) {
            runCatching {
                val builder = LatLngBounds.Builder()
                route.points.forEach { pt -> builder.include(LatLng(pt.latitude, pt.longitude)) }
                cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(builder.build(), 110), 650)
            }
        } else if (dest != null) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(LatLng(dest.latitude, dest.longitude), 15.5f),
                600,
            )
        }
    }

    // Recenter when Home button triggers
    LaunchedEffect(recenterNonce) {
        if (recenterNonce == 0) return@LaunchedEffect
        val target = if (gpsState.hasFix) LatLng(gpsState.latitude, gpsState.longitude) else LatLng(30.0444, 31.2357)
        cameraPositionState.animate(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(target)
                    .zoom(if (gpsState.hasFix) 15.5f else 12f)
                    .tilt(0f)
                    .bearing(0f)
                    .build(),
            ),
            500,
        )
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        properties = mapProperties,
        uiSettings = uiSettings,
    ) {
        val route = activeRoute
        if (route != null && route.points.size >= 2) {
            val latLngPoints = remember(route) {
                route.points.map { LatLng(it.latitude, it.longitude) }
            }
            Polyline(
                points = latLngPoints,
                color = accentColor,
                width = 14f,
                geodesic = true,
                startCap = RoundCap(),
                endCap = RoundCap(),
                jointType = JointType.ROUND,
            )
        }

        if (targetDestination != null) {
            val markerState = remember(targetDestination.latitude, targetDestination.longitude) {
                MarkerState(position = LatLng(targetDestination.latitude, targetDestination.longitude))
            }
            Marker(
                state = markerState,
                title = targetDestination.displayName.substringBefore(","),
                snippet = targetDestination.displayName,
            )
        }
    }
}
