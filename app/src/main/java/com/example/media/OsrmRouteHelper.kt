package com.example.media

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.net.HttpURLConnection
import java.net.URL

data class DrivingRouteResult(
    val points: List<GeoPoint>,
    val distanceKm: Double,
    val durationMin: Int,
)

/**
 * Fetches a real street-following driving route using the free, key-less OSRM public API
 * so the native Android Auto style MapsCard draws an actual route polyline with ETA & distance.
 */
object OsrmRouteHelper {

    suspend fun fetchRoute(
        startLat: Double,
        startLon: Double,
        endLat: Double,
        endLon: Double,
    ): DrivingRouteResult? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val urlStr =
                "https://router.project-osrm.org/route/v1/driving/" +
                    "$startLon,$startLat;$endLon,$endLat?overview=full&geometries=geojson"
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("User-Agent", "ELauncherCarApp/1.0")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val routes = json.optJSONArray("routes") ?: return@withContext null
            if (routes.length() == 0) return@withContext null

            val best = routes.getJSONObject(0)
            val distanceM = best.optDouble("distance", 0.0)
            val durationS = best.optDouble("duration", 0.0)
            val coords = best.getJSONObject("geometry").getJSONArray("coordinates")
            val pts = ArrayList<GeoPoint>(coords.length())
            for (i in 0 until coords.length()) {
                val pair = coords.getJSONArray(i)
                val lon = pair.getDouble(0)
                val lat = pair.getDouble(1)
                pts.add(GeoPoint(lat, lon))
            }
            if (pts.size < 2) return@withContext null
            DrivingRouteResult(
                points = pts,
                distanceKm = distanceM / 1000.0,
                durationMin = (durationS / 60.0).toInt().coerceAtLeast(1),
            )
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
