package com.awd.wristroute.gpx

enum class RouteProfile(
    val displayName: String,
    val baseUrl: String
) {
    CYCLING("Sepeda", "https://routing.openstreetmap.de/routed-bike/route/v1/driving"),
    WALKING("Jalan / Lari", "https://routing.openstreetmap.de/routed-foot/route/v1/driving"),
    DRIVING("Motor / Mobil", "https://router.project-osrm.org/route/v1/driving")
}

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val label: String? = null
)

data class GpxRoute(
    val name: String,
    val profile: RouteProfile,
    val start: GeoPoint,
    val end: GeoPoint,
    val trackPoints: List<GeoPoint>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val turnSummaries: List<String>,
    val maneuvers: List<com.awd.wristroute.nav.RouteManeuver> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis()
)

sealed class ParsedMapInput {
    data class Coordinates(val point: GeoPoint) : ParsedMapInput()
    data class DirectionsPair(val origin: GeoPoint, val destination: GeoPoint) : ParsedMapInput()
    data class QueryText(val query: String) : ParsedMapInput()
    data class ShortLink(val url: String) : ParsedMapInput()
    data object Empty : ParsedMapInput()
}
