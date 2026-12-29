package com.awd.wristroute.wear.data

import android.graphics.Bitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

data class WearNavState(
    val source: String = "gmaps",
    val mode: String = "hud",
    val direction: String = "LEFT",
    val distanceText: String = "200 m",
    val streetName: String = "Jl. Jend. Sudirman",
    val etaText: String = "12 mnt · 4,8 km",
    val speedKmh: Int = 0,
    val hasMapImage: Boolean = false,
    val doubleVibrate: Boolean = false,
    val isLive: Boolean = false
) {
    fun distanceMetersApprox(): Int {
        val raw = distanceText.lowercase().replace(',', '.').trim()
        val num = Regex("""\d+(?:\.\d+)?""").find(raw)?.value?.toFloatOrNull() ?: 200f
        return if (raw.contains("km")) (num * 1000f).toInt() else num.toInt()
    }

    fun shortDirLabel(): String = when (direction) {
        "STRAIGHT" -> "LURUS"
        "LEFT" -> "KIRI"
        "RIGHT" -> "KANAN"
        "SLIGHT_LEFT" -> "S. KIRI"
        "SLIGHT_RIGHT" -> "S. KANAN"
        "SHARP_LEFT" -> "T. KIRI"
        "SHARP_RIGHT" -> "T. KANAN"
        "KEEP_LEFT" -> "J. KIRI"
        "KEEP_RIGHT" -> "J. KANAN"
        "U_TURN_LEFT", "U_TURN_RIGHT" -> "P. BALIK"
        "ROUNDABOUT" -> "BUNDARAN"
        "MERGE" -> "GABUNG"
        "ARRIVE" -> "TIBA"
        else -> direction
    }

    companion object {
        /**
         * Accepts both wire shapes: legacy flat `nav_state` and the
         * versioned telemetry envelope `{v,type:"telemetry",seq,ts,
         * session,payload}`. Envelope states never request vibration;
         * the legacy message sent alongside drives the buzz, so the
         * watch does not vibrate twice for one update.
         */
        fun fromJson(json: String): Pair<WearNavState, Boolean>? {
            return runCatching {
                val obj = JSONObject(json)
                if (obj.optString("type") == "telemetry") {
                    val payload = obj.optJSONObject("payload") ?: return null
                    val distM = payload.optInt("distToTurnM", -1)
                    val etaMin = payload.optInt("etaMin", 0)
                    val remainKm = payload.optInt("remainM", 0) / 1000.0
                    val state = WearNavState(
                        source = "wristroute",
                        direction = payload.optString("maneuver", "STRAIGHT"),
                        distanceText = when {
                            distM < 0 -> ""
                            distM >= 1000 ->
                                String.format(java.util.Locale.US, "%.1f km", distM / 1000.0)
                            else -> "$distM m"
                        },
                        streetName = payload.optString("street", ""),
                        etaText = "$etaMin mnt \u00b7 " +
                            String.format(java.util.Locale.US, "%.1f km", remainKm),
                        speedKmh = payload.optInt("speedKmh", 0),
                        isLive = true
                    )
                    return state to false
                }
                if (obj.optString("type") != "nav_state") return null
                val state = WearNavState(
                    source = obj.optString("source", "gmaps"),
                    mode = obj.optString("mode", "hud"),
                    direction = obj.optString("dir", "STRAIGHT"),
                    distanceText = obj.optString("dist", ""),
                    streetName = obj.optString("street", ""),
                    etaText = obj.optString("eta", ""),
                    speedKmh = obj.optInt("speed", 0),
                    hasMapImage = obj.optBoolean("hasMap", false),
                    doubleVibrate = obj.optBoolean("doubleVib", false),
                    isLive = true
                )
                val shouldVibrate = obj.optBoolean("vib", false)
                state to shouldVibrate
            }.getOrNull()
        }
    }
}

object WearDataStore {
    private val _state = MutableStateFlow(WearNavState())
    val state: StateFlow<WearNavState> = _state.asStateFlow()

    private val _mapBitmap = MutableStateFlow<Bitmap?>(null)
    val mapBitmap: StateFlow<Bitmap?> = _mapBitmap.asStateFlow()

    /** When the newest heading-up frame arrived; 0 = never. */
    private val _mapFrameAtMillis = MutableStateFlow(0L)
    val mapFrameAtMillis: StateFlow<Long> = _mapFrameAtMillis.asStateFlow()

    private val _routePoints = MutableStateFlow<List<WatchGeoPoint>>(emptyList())
    val routePoints: StateFlow<List<WatchGeoPoint>> = _routePoints.asStateFlow()

    /** Structured turn cues from offline_route v2; empty for v1 packages. */
    private val _routeManeuvers = MutableStateFlow<List<WearRouteManeuver>>(emptyList())
    val routeManeuvers: StateFlow<List<WearRouteManeuver>> = _routeManeuvers.asStateFlow()

    fun updateState(newState: WearNavState) {
        _state.value = newState
    }

    fun updateMode(mode: String) {
        _state.value = _state.value.copy(mode = mode)
    }

    fun updateMap(bitmap: Bitmap) {
        _mapBitmap.value = bitmap
        _mapFrameAtMillis.value = System.currentTimeMillis()
        _state.value = _state.value.copy(hasMapImage = true)
    }

    fun updateRouteFromJson(json: String): Boolean {
        return runCatching {
            val obj = JSONObject(json)
            if (obj.optString("type") != "offline_route") return false
            val arr = obj.optJSONArray("waypoints") ?: return false
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val wp = arr.optJSONObject(i) ?: continue
                    add(WatchGeoPoint(wp.getDouble("lat"), wp.getDouble("lon")))
                }
            }
            if (parsed.size >= 2) {
                _routePoints.value = parsed
                _routeManeuvers.value = parseManeuvers(obj)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }
}


data class WearRouteManeuver(
    val point: WatchGeoPoint,
    val direction: String,
    val streetName: String,
    val distanceAlongMeters: Int,
    val roundaboutExit: Int?
)

private fun parseManeuvers(obj: JSONObject): List<WearRouteManeuver> {
    val arr = obj.optJSONArray("maneuvers") ?: return emptyList()
    return buildList {
        for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            add(
                WearRouteManeuver(
                    point = WatchGeoPoint(m.optDouble("lat"), m.optDouble("lon")),
                    direction = m.optString("dir", "STRAIGHT"),
                    streetName = m.optString("street", ""),
                    distanceAlongMeters = m.optInt("along", 0),
                    roundaboutExit = if (m.has("exit")) m.optInt("exit") else null
                )
            )
        }
    }
}
