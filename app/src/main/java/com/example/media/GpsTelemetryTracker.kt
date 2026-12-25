package com.example.media

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight foreground-only GPS telemetry reader powered by Android's LocationManager.
 * Exposes live vehicle speed, compass heading, and coordinates for the 60% Maps card.
 */
class GpsTelemetryTracker(context: Context) {

    private val appContext = context.applicationContext
    private val locationManager =
        appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val _state = MutableStateFlow(
        GpsTelemetryState(hasPermission = MediaAccessHelper.hasLocationPermission(appContext)),
    )
    val state: StateFlow<GpsTelemetryState> = _state.asStateFlow()

    private var isListening = false

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            publishLocation(location)
        }

        override fun onProviderEnabled(provider: String) {
            refreshPermissionAndStart()
        }

        override fun onProviderDisabled(provider: String) {
            // Keep tracking from remaining enabled providers.
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
            // Required for API 24-28 compatibility.
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshPermissionAndStart() {
        val granted = MediaAccessHelper.hasLocationPermission(appContext)
        if (!granted) {
            stop()
            _state.value = GpsTelemetryState(hasPermission = false)
            return
        }
        val lm = locationManager ?: run {
            _state.value = GpsTelemetryState(hasPermission = true, hasFix = false)
            return
        }

        if (_state.value.hasPermission != true) {
            _state.value = _state.value.copy(hasPermission = true)
        }

        // Seed from last known fix immediately so speed/coords aren't blank on cold resume.
        if (!_state.value.hasFix) {
            val bestLast = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .mapNotNull { provider ->
                    try {
                        lm.getLastKnownLocation(provider)
                    } catch (_: Throwable) {
                        null
                    }
                }
                .maxByOrNull { it.time }
            if (bestLast != null) publishLocation(bestLast)
        }

        if (isListening) return
        try {
            val providers = listOfNotNull(
                LocationManager.GPS_PROVIDER.takeIf { isProviderSafeEnabled(lm, it) },
                LocationManager.NETWORK_PROVIDER.takeIf { isProviderSafeEnabled(lm, it) },
            )
            providers.forEach { provider ->
                lm.requestLocationUpdates(
                    provider,
                    1_000L,
                    1f,
                    listener,
                    Looper.getMainLooper(),
                )
            }
            isListening = providers.isNotEmpty()
        } catch (se: SecurityException) {
            Log.w(TAG, "Location permission missing while starting updates", se)
            isListening = false
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to start GPS location updates", t)
            isListening = false
        }
    }

    fun stop() {
        if (!isListening) return
        try {
            locationManager?.removeUpdates(listener)
        } catch (_: Throwable) {
        }
        isListening = false
    }

    private fun isProviderSafeEnabled(lm: LocationManager, provider: String): Boolean = try {
        lm.isProviderEnabled(provider)
    } catch (_: Throwable) {
        false
    }

    private fun publishLocation(location: Location) {
        val speedMs = if (location.hasSpeed()) location.speed.coerceAtLeast(0f) else 0f
        // Convert m/s to km/h and clamp sub-1.2 km/h GPS drift to 0
        val kmh = (speedMs * 3.6f).let { if (it < 1.2f) 0f else it }
        val hasBearing = location.hasBearing() && (
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                location.hasBearingAccuracy() || kmh >= 3f
            } else {
                kmh >= 3f
            }
            )
        _state.value = GpsTelemetryState(
            hasPermission = true,
            hasFix = true,
            speedKmh = kmh,
            bearingDeg = if (location.hasBearing()) location.bearing else 0f,
            hasBearing = hasBearing,
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyM = if (location.hasAccuracy()) location.accuracy else 0f,
            provider = location.provider.orEmpty().uppercase(),
        )
    }

    companion object {
        private const val TAG = "GpsTelemetryTracker"
    }
}
