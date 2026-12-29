package com.awd.wristroute.nav

import com.awd.wristroute.gpx.GeoPoint

data class ParsedOsrmRoute(
    val trackPoints: List<GeoPoint>,
    val maneuvers: List<RouteManeuver>,
    val distanceMeters: Double,
    val durationSeconds: Double
)

/**
 * Parses a full OSRM route response (`overview=full&geometries=geojson&steps=true`)
 * into geometry plus structured maneuvers. Pure Kotlin: no Android, no
 * org.json, so it runs in plain JVM unit tests.
 */
object OsrmRouteParser {

    fun parseResponse(body: String): ParsedOsrmRoute {
        val root = JsonMini.parse(body).asObject()
        val code = root["code"].asString()
        require(code == "Ok") { "Rute tidak ditemukan oleh server OSRM ($code)." }
        val routes = root["routes"].asArray()
        require(routes.isNotEmpty()) { "Server OSRM tidak mengembalikan rute." }
        return parseRoute(routes[0].asObject())
    }

    fun parseRoute(route: Map<String, Any?>): ParsedOsrmRoute {
        val distance = route["distance"].asDouble()
        val duration = route["duration"].asDouble()

        val coordinates = route["geometry"].asObject()["coordinates"].asArray()
        val trackPoints = coordinates.mapNotNull { pair ->
            val values = pair.asArray()
            if (values.size < 2) null
            else GeoPoint(latitude = values[1].asDouble(), longitude = values[0].asDouble())
        }
        require(trackPoints.size >= 2) { "Titik rute terlalu sedikit untuk membuat file GPX." }

        val maneuvers = mutableListOf<RouteManeuver>()
        var along = 0.0
        for (legValue in route["legs"].asArray()) {
            val leg = legValue.asObject()
            for (stepValue in leg["steps"].asArray()) {
                val step = stepValue.asObject()
                val maneuver = step["maneuver"].asObject()
                if (maneuver.isEmpty()) {
                    along += step["distance"].asDouble()
                    continue
                }
                val type = maneuver["type"].asString()
                val modifier = maneuver["modifier"].asString()
                val locationValues = maneuver["location"].asArray()
                val location = if (locationValues.size >= 2) {
                    GeoPoint(
                        latitude = locationValues[1].asDouble(),
                        longitude = locationValues[0].asDouble()
                    )
                } else {
                    trackPoints.first()
                }
                val stepDistance = step["distance"].asDouble()
                maneuvers.add(
                    RouteManeuver(
                        type = type,
                        modifier = modifier,
                        direction = osrmDirection(type, modifier),
                        streetName = step["name"].asString().trim(),
                        location = location,
                        distanceMeters = stepDistance,
                        durationSeconds = step["duration"].asDouble(),
                        distanceAlongRouteMeters = along,
                        bearingBefore = maneuver["bearing_before"].asIntOrNull(),
                        bearingAfter = maneuver["bearing_after"].asIntOrNull(),
                        roundaboutExit = maneuver["exit"].asIntOrNull()
                    )
                )
                along += stepDistance
            }
        }

        return ParsedOsrmRoute(
            trackPoints = trackPoints,
            maneuvers = maneuvers,
            distanceMeters = distance,
            durationSeconds = duration
        )
    }
}
