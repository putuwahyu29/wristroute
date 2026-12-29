package com.awd.wristroute.watch

import com.awd.wristroute.model.TurnDirection

enum class WatchPreviewDevice {
    BAND_NOTIF,
    WATCH_GT_APP
}

enum class WatchNavSource(val wireValue: String) {
    GOOGLE_MAPS("gmaps"),
    WRISTROUTE_MAP("wristroute")
}

enum class WatchAppMode(val wireValue: String) {
    TEXT("text"),
    HUD("hud"),
    MAP("map")
}

/**
 * Compact JSON protocol shared identically with the HarmonyOS Lite Wearable
 * companion app (`watch-harmonyos/entry/src/main/js/MainAbility/pages/index/index.js`).
 */
data class WatchNavPayload(
    val source: WatchNavSource,
    val mode: WatchAppMode,
    val direction: TurnDirection,
    val distanceText: String,
    val streetName: String,
    val etaText: String,
    val speedKmh: Int = 0,
    val shouldVibrate: Boolean = false,
    val doubleVibrate: Boolean = false,
    val hasMapImage: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
) {
    fun toJson(): String {
        return buildString {
            append('{')
            append("\"type\":\"nav_state\",")
            append("\"source\":\"").append(escapeJson(source.wireValue)).append("\",")
            append("\"mode\":\"").append(escapeJson(mode.wireValue)).append("\",")
            append("\"dir\":\"").append(escapeJson(direction.name)).append("\",")
            append("\"dist\":\"").append(escapeJson(distanceText)).append("\",")
            append("\"street\":\"").append(escapeJson(streetName)).append("\",")
            append("\"eta\":\"").append(escapeJson(etaText)).append("\",")
            append("\"speed\":").append(speedKmh).append(',')
            append("\"vib\":").append(shouldVibrate).append(',')
            append("\"doubleVib\":").append(doubleVibrate).append(',')
            append("\"hasMap\":").append(hasMapImage).append(',')
            append("\"ts\":").append(timestampMillis)
            append('}')
        }
    }

    private fun escapeJson(value: String): String {
        return buildString(value.length) {
            for (ch in value) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }
    }
}

/**
 * Serializes a route into the `offline_route` JSON protocol shared by
 * `:wear` and `watch-harmonyos/` for standalone GPS route following.
 *
 * Version 2 separates geometry from guidance: `waypoints` is pure sampled
 * geometry (lat/lon only, no fake STRAIGHT maneuvers), while `maneuvers`
 * carries the real structured turns rescued from OSRM steps. Readers that
 * only know v1 still find `type`/`waypoints` and keep drawing the route;
 * updated readers prefer `maneuvers` for turn cues.
 */
object OfflineRouteSerializer {
    const val FORMAT_VERSION = 2

    fun toJson(
        route: com.awd.wristroute.gpx.GpxRoute,
        hasOfflineMap: Boolean = true,
        maxPoints: Int = 120
    ): String {
        val raw = route.trackPoints
        val sampled = if (raw.size > maxPoints && maxPoints >= 2) {
            val step = (raw.size - 1).toDouble() / (maxPoints - 1)
            List(maxPoints) { idx -> raw[(idx * step).toInt().coerceIn(0, raw.lastIndex)] }
        } else {
            raw
        }

        return buildString {
            append('{')
            append("\"type\":\"offline_route\",")
            append("\"v\":").append(FORMAT_VERSION).append(',')
            append("\"name\":").append(com.awd.wristroute.nav.NavEnvelope.jsonString(route.name)).append(',')
            append("\"distanceM\":").append(route.distanceMeters.toInt()).append(',')
            append("\"durationS\":").append(route.durationSeconds.toInt()).append(',')
            append("\"hasOfflineMap\":").append(hasOfflineMap).append(',')
            append("\"waypoints\":[")
            sampled.forEachIndexed { idx, pt ->
                if (idx > 0) append(',')
                append('{')
                append("\"lat\":").append(coord(pt.latitude)).append(',')
                append("\"lon\":").append(coord(pt.longitude))
                append('}')
            }
            append("],\"maneuvers\":[")
            route.maneuvers.forEachIndexed { idx, m ->
                if (idx > 0) append(',')
                append('{')
                append("\"lat\":").append(coord(m.location.latitude)).append(',')
                append("\"lon\":").append(coord(m.location.longitude)).append(',')
                append("\"dir\":").append(com.awd.wristroute.nav.NavEnvelope.jsonString(m.direction.name)).append(',')
                append("\"kind\":").append(com.awd.wristroute.nav.NavEnvelope.jsonString(m.type)).append(',')
                append("\"modifier\":").append(com.awd.wristroute.nav.NavEnvelope.jsonString(m.modifier)).append(',')
                append("\"street\":").append(com.awd.wristroute.nav.NavEnvelope.jsonString(m.streetName)).append(',')
                append("\"dist\":").append(m.distanceMeters.toInt()).append(',')
                append("\"dur\":").append(m.durationSeconds.toInt()).append(',')
                append("\"along\":").append(m.distanceAlongRouteMeters.toInt())
                m.roundaboutExit?.let { append(",\"exit\":").append(it) }
                m.bearingAfter?.let { append(",\"bearing\":").append(it) }
                append('}')
            }
            append("]}")
        }
    }

    private fun coord(value: Double): String =
        String.format(java.util.Locale.US, "%.6f", value)
}
