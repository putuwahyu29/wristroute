package com.awd.wristroute.gpx

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

class RouteService {

    companion object {
        private const val USER_AGENT = "WristRoute/1.0.0 (Android GPX Route Exporter)"
        private const val TIMEOUT_MS = 12_000
    }

    suspend fun resolveInput(raw: String): Result<Pair<GeoPoint, GeoPoint?>> =
        withContext(Dispatchers.IO) {
            runCatching {
                when (val parsed = GoogleMapsLinkParser.parse(raw)) {
                    is ParsedMapInput.Coordinates -> parsed.point to null
                    is ParsedMapInput.DirectionsPair -> parsed.origin to parsed.destination
                    is ParsedMapInput.ShortLink -> {
                        val expanded = expandShortUrl(parsed.url)
                        when (val afterExpand = GoogleMapsLinkParser.parseUrl(expanded)) {
                            is ParsedMapInput.DirectionsPair -> afterExpand.origin to afterExpand.destination
                            is ParsedMapInput.Coordinates -> afterExpand.point to null
                            is ParsedMapInput.QueryText -> geocode(afterExpand.query) to null
                            else -> error("Tidak menemukan koordinat dari tautan Google Maps tersebut.")
                        }
                    }
                    is ParsedMapInput.QueryText -> geocode(parsed.query) to null
                    ParsedMapInput.Empty -> error("Isi lokasi awal dan tujuan terlebih dahulu.")
                }
            }
        }

    suspend fun buildRoute(
        start: GeoPoint,
        end: GeoPoint,
        profile: RouteProfile,
        customName: String? = null
    ): Result<GpxRoute> = withContext(Dispatchers.IO) {
        runCatching {
            val coordsPath = String.format(
                Locale.US,
                "%.6f,%.6f;%.6f,%.6f",
                start.longitude,
                start.latitude,
                end.longitude,
                end.latitude
            )
            val endpoint =
                "${profile.baseUrl}/$coordsPath" +
                    "?overview=full&geometries=geojson&steps=true"

            val body = httpGet(endpoint)
            val parsed = com.awd.wristroute.nav.OsrmRouteParser.parseResponse(body)

            val startShort = shortLabel(start.label, "Awal")
            val endShort = shortLabel(end.label, "Tujuan")
            val routeName = customName?.trim()?.takeIf { it.isNotEmpty() }
                ?: "$startShort \u2192 $endShort"

            GpxRoute(
                name = routeName,
                profile = profile,
                start = start,
                end = end,
                trackPoints = parsed.trackPoints,
                distanceMeters = parsed.distanceMeters,
                durationSeconds = parsed.durationSeconds,
                turnSummaries = parsed.maneuvers.map { maneuverSummary(it) },
                maneuvers = parsed.maneuvers
            )
        }
    }

    private fun geocode(query: String): GeoPoint {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=1"
        val body = httpGet(url)
        val array = org.json.JSONArray(body)
        if (array.length() == 0) {
            error("Lokasi \"$query\" tidak ditemukan. Coba tambah nama kota atau tempel koordinat.")
        }
        val first = array.getJSONObject(0)
        val lat = first.getString("lat").toDouble()
        val lon = first.getString("lon").toDouble()
        val display = first.optString("display_name")
            .split(',')
            .take(2)
            .joinToString(",")
            .trim()
            .ifEmpty { query }
        return GeoPoint(latitude = lat, longitude = lon, label = display)
    }

    private fun expandShortUrl(shortUrl: String): String {
        var current = shortUrl
        repeat(5) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                val status = conn.responseCode
                val location = conn.getHeaderField("Location")
                if (status in 300..399 && !location.isNullOrBlank()) {
                    current = if (location.startsWith("http")) {
                        location
                    } else {
                        URL(URL(current), location).toString()
                    }
                    // Stop early as soon as URL carries coordinates
                    if (GoogleMapsLinkParser.parseUrl(current) is ParsedMapInput.DirectionsPair ||
                        GoogleMapsLinkParser.parseUrl(current) is ParsedMapInput.Coordinates
                    ) {
                        return current
                    }
                } else {
                    return current
                }
            } finally {
                conn.disconnect()
            }
        }
        return current
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                error("Gagal menghubungi server peta (HTTP $code).")
            }
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun maneuverSummary(maneuver: com.awd.wristroute.nav.RouteManeuver): String {
        val action = when {
            maneuver.isDepart -> "Mulai"
            maneuver.isArrive -> "Tiba"
            maneuver.direction == com.awd.wristroute.model.TurnDirection.ROUNDABOUT ->
                maneuver.roundaboutExit?.let { "Bundaran keluar $it" } ?: "Masuk bundaran"
            maneuver.direction == com.awd.wristroute.model.TurnDirection.MERGE -> "Gabung jalur"
            else -> maneuver.direction.label(com.awd.wristroute.model.LabelLanguage.INDONESIAN)
        }
        return buildString {
            append(action)
            if (maneuver.streetName.isNotEmpty()) append(" ke ").append(maneuver.streetName)
            if (maneuver.distanceMeters >= 10) {
                append(" (").append(formatDistance(maneuver.distanceMeters)).append(")")
            }
        }
    }

    private fun shortLabel(raw: String?, fallback: String): String {
        return raw?.substringBefore(',')?.trim()?.take(24)?.ifEmpty { fallback } ?: fallback
    }

    fun formatDistance(meters: Double): String {
        return if (meters >= 1000.0) {
            String.format(Locale.forLanguageTag("id-ID"), "%.1f km", meters / 1000.0)
        } else {
            "${meters.toInt()} m"
        }
    }

    fun formatDuration(seconds: Double): String {
        val minutes = (seconds / 60.0).toInt().coerceAtLeast(1)
        val hours = minutes / 60
        val remMin = minutes % 60
        return if (hours > 0) "${hours} jam ${remMin} mnt" else "$minutes mnt"
    }
}
