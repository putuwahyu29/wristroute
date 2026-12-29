package com.awd.wristroute.nav

import com.awd.wristroute.gpx.GeoPoint
import com.awd.wristroute.model.TurnDirection

/**
 * One structured turn instruction rescued from an OSRM step.
 *
 * [distanceMeters]/[durationSeconds] describe the step that *starts* at this
 * maneuver (OSRM semantics), while [distanceAlongRouteMeters] is the
 * cumulative distance from route start to the maneuver point, computed by
 * [OsrmRouteParser]. The live engine keys off the latter.
 */
data class RouteManeuver(
    val type: String,
    val modifier: String,
    val direction: TurnDirection,
    val streetName: String,
    val location: GeoPoint,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val distanceAlongRouteMeters: Double,
    val bearingBefore: Int? = null,
    val bearingAfter: Int? = null,
    val roundaboutExit: Int? = null
) {
    val isDepart: Boolean get() = type == "depart"
    val isArrive: Boolean get() = type == "arrive"
}

/** Maps an OSRM maneuver type+modifier pair to the watch turn vocabulary. */
fun osrmDirection(type: String, modifier: String): TurnDirection {
    val mod = modifier.lowercase()
    return when (type.lowercase()) {
        "arrive" -> TurnDirection.ARRIVE
        "roundabout", "rotary", "roundabout turn", "exit roundabout", "exit rotary" ->
            TurnDirection.ROUNDABOUT
        "merge", "on ramp", "off ramp" -> when {
            mod.contains("slight left") -> TurnDirection.SLIGHT_LEFT
            mod.contains("slight right") -> TurnDirection.SLIGHT_RIGHT
            else -> TurnDirection.MERGE
        }
        "fork" -> when {
            mod.contains("left") -> TurnDirection.KEEP_LEFT
            mod.contains("right") -> TurnDirection.KEEP_RIGHT
            else -> TurnDirection.STRAIGHT
        }
        else -> when {
            mod.contains("uturn") -> TurnDirection.U_TURN_LEFT
            mod.contains("sharp left") -> TurnDirection.SHARP_LEFT
            mod.contains("sharp right") -> TurnDirection.SHARP_RIGHT
            mod.contains("slight left") -> TurnDirection.SLIGHT_LEFT
            mod.contains("slight right") -> TurnDirection.SLIGHT_RIGHT
            mod == "left" || mod.endsWith(" left") -> TurnDirection.LEFT
            mod == "right" || mod.endsWith(" right") -> TurnDirection.RIGHT
            else -> TurnDirection.STRAIGHT
        }
    }
}
