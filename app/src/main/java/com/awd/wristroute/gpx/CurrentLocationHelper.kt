package com.awd.wristroute.gpx

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Lightweight single-fix GPS helper using Android's built-in LocationManager
 * (no Play Services location dependency). Falls back cleanly to last known
 * location when a fresh fix times out.
 */
object CurrentLocationHelper {

    private const val MAX_FRESH_AGE_MS = 5 * 60 * 1000L
    private const val FIX_TIMEOUT_MS = 10_000L

    @SuppressLint("MissingPermission")
    suspend fun getCurrentPoint(context: Context): Result<GeoPoint> {
        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

            val bestLast = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            ).mapNotNull { provider ->
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            }.minByOrNull { loc ->
                System.currentTimeMillis() - loc.time
            }

            if (bestLast != null && (System.currentTimeMillis() - bestLast.time) < MAX_FRESH_AGE_MS) {
                return@runCatching GeoPoint(bestLast.latitude, bestLast.longitude)
            }

            val activeProvider = when {
                runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                    LocationManager.GPS_PROVIDER
                runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                    LocationManager.NETWORK_PROVIDER
                else -> {
                    if (bestLast != null) {
                        return@runCatching GeoPoint(bestLast.latitude, bestLast.longitude)
                    }
                    error("GPS mati. Aktifkan Lokasi di HP lalu coba lagi.")
                }
            }

            val fresh = withTimeoutOrNull(FIX_TIMEOUT_MS) {
                requestSingleFix(lm, activeProvider)
            }

            val chosen = fresh ?: bestLast
                ?: error("Belum mendapat sinyal lokasi. Coba di luar ruangan atau ketuk peta.")
            GeoPoint(chosen.latitude, chosen.longitude)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        lm: LocationManager,
        provider: String
    ): Location? = suspendCancellableCoroutine { cont ->
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                runCatching { lm.removeUpdates(this) }
                if (cont.isActive) cont.resume(location)
            }
        }
        val registered = runCatching {
            lm.requestLocationUpdates(
                provider,
                0L,
                0f,
                listener,
                Looper.getMainLooper()
            )
            true
        }.getOrDefault(false)

        if (!registered && cont.isActive) {
            cont.resume(null)
            return@suspendCancellableCoroutine
        }
        cont.invokeOnCancellation {
            runCatching { lm.removeUpdates(listener) }
        }
    }
}
