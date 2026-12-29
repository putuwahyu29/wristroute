package com.awd.wristroute.wear.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class WatchGeoPoint(
    val latitude: Double,
    val longitude: Double
)

/**
 * Lightweight standalone GPS helper using built-in Android LocationManager
 * (zero Google Play Services location bloat) so Wear OS watches can display
 * real speed (km/h), heading, and remaining route distance without a phone.
 */
class StandaloneGpsTracker(
    private val context: Context,
    private val onLocationUpdate: (point: WatchGeoPoint, speedKmh: Int, bearingDeg: Float) -> Unit
) : LocationListener {

    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private var active = false
    private var lastPoint: WatchGeoPoint? = null
    private var lastBearingDeg: Float = 0f

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (active) return true
        return runCatching {
            val provider = when {
                locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                    LocationManager.GPS_PROVIDER
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                    LocationManager.NETWORK_PROVIDER
                else -> return false
            }
            locationManager.requestLocationUpdates(
                provider,
                2_000L,
                5f,
                this,
                Looper.getMainLooper()
            )
            active = true
            true
        }.getOrDefault(false)
    }

    fun stop() {
        if (!active) return
        runCatching { locationManager.removeUpdates(this) }
        active = false
    }

    override fun onLocationChanged(location: Location) {
        val current = WatchGeoPoint(location.latitude, location.longitude)
        val speedKmh = if (location.hasSpeed()) {
            (location.speed * 3.6f).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val prev = lastPoint
        if (location.hasBearing() && location.bearing != 0f) {
            lastBearingDeg = location.bearing
        } else if (prev != null && distanceMeters(prev, current) >= 8.0) {
            lastBearingDeg = bearingDegrees(prev, current)
        }
        lastPoint = current
        onLocationUpdate(current, speedKmh, lastBearingDeg)
    }

    companion object {
        fun distanceMeters(a: WatchGeoPoint, b: WatchGeoPoint): Double {
            val earthRadius = 6_371_000.0
            val dLat = Math.toRadians(b.latitude - a.latitude)
            val dLon = Math.toRadians(b.longitude - a.longitude)
            val lat1 = Math.toRadians(a.latitude)
            val lat2 = Math.toRadians(b.latitude)
            val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
            return 2 * earthRadius * atan2(sqrt(h), sqrt(1 - h))
        }

        fun bearingDegrees(from: WatchGeoPoint, to: WatchGeoPoint): Float {
            val lat1 = Math.toRadians(from.latitude)
            val lat2 = Math.toRadians(to.latitude)
            val dLon = Math.toRadians(to.longitude - from.longitude)
            val y = sin(dLon) * cos(lat2)
            val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
            return ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0).toFloat()
        }

        fun formatDistance(meters: Double): String {
            return if (meters >= 1000.0) {
                String.format(java.util.Locale.US, "%.1f km", meters / 1000.0)
            } else {
                "${meters.toInt()} m"
            }
        }
    }
}
