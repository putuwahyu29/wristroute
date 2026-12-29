package com.awd.wristroute

import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.watch.WatchAppMode
import com.awd.wristroute.watch.WatchNavPayload
import com.awd.wristroute.watch.WatchNavSource
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchNavPayloadTest {

    @Test
    fun serializesExpectedWearEngineJsonProtocol() {
        val payload = WatchNavPayload(
            source = WatchNavSource.WRISTROUTE_MAP,
            mode = WatchAppMode.HUD,
            direction = TurnDirection.LEFT,
            distanceText = "200 m",
            streetName = "Jl. Jend. Sudirman",
            etaText = "12 mnt · 4,8 km",
            speedKmh = 42,
            shouldVibrate = true,
            doubleVibrate = true,
            hasMapImage = true,
            timestampMillis = 1_700_000_000_000L
        )

        val json = payload.toJson()
        assertTrue(json.contains("\"type\":\"nav_state\""))
        assertTrue(json.contains("\"source\":\"wristroute\""))
        assertTrue(json.contains("\"mode\":\"hud\""))
        assertTrue(json.contains("\"dir\":\"LEFT\""))
        assertTrue(json.contains("\"dist\":\"200 m\""))
        assertTrue(json.contains("\"speed\":42"))
        assertTrue(json.contains("\"vib\":true"))
        assertTrue(json.contains("\"doubleVib\":true"))
        assertTrue(json.contains("\"hasMap\":true"))
    }

    @Test
    fun serializesCompactOfflineRouteJson() {
        val route = com.awd.wristroute.gpx.GpxRoute(
            name = "Test Route",
            profile = com.awd.wristroute.gpx.RouteProfile.CYCLING,
            start = com.awd.wristroute.gpx.GeoPoint(-6.175392, 106.827153, "Monas"),
            end = com.awd.wristroute.gpx.GeoPoint(-6.194449, 106.822920, "Bundaran HI"),
            trackPoints = listOf(
                com.awd.wristroute.gpx.GeoPoint(-6.175392, 106.827153),
                com.awd.wristroute.gpx.GeoPoint(-6.185000, 106.825000),
                com.awd.wristroute.gpx.GeoPoint(-6.194449, 106.822920)
            ),
            distanceMeters = 2400.0,
            durationSeconds = 540.0,
            turnSummaries = emptyList(),
            maneuvers = listOf(
                com.awd.wristroute.nav.RouteManeuver(
                    type = "turn", modifier = "left",
                    direction = TurnDirection.LEFT, streetName = "Jl. M.H. Thamrin",
                    location = com.awd.wristroute.gpx.GeoPoint(-6.185000, 106.825000),
                    distanceMeters = 1200.0, durationSeconds = 270.0,
                    distanceAlongRouteMeters = 1200.0
                ),
                com.awd.wristroute.nav.RouteManeuver(
                    type = "arrive", modifier = "straight",
                    direction = TurnDirection.ARRIVE, streetName = "Bundaran HI",
                    location = com.awd.wristroute.gpx.GeoPoint(-6.194449, 106.822920),
                    distanceMeters = 0.0, durationSeconds = 0.0,
                    distanceAlongRouteMeters = 2400.0
                )
            )
        )
        val json = com.awd.wristroute.watch.OfflineRouteSerializer.toJson(route)
        assertTrue(json.contains("\"type\":\"offline_route\""))
        assertTrue(json.contains("\"v\":2"))
        assertTrue(json.contains("\"hasOfflineMap\":true"))
        assertTrue(json.contains("\"maneuvers\""))
        assertTrue(json.contains("\"dir\":\"LEFT\""))
        assertTrue(json.contains("\"dir\":\"ARRIVE\""))
        assertTrue(json.contains("Jl. M.H. Thamrin"))
        assertTrue(json.contains("Bundaran HI"))
        // Geometry waypoints carry no fake STRAIGHT maneuvers in v2.
        val waypointsSection = json.substringBefore("\"maneuvers\"")
        assertTrue(!waypointsSection.contains("STRAIGHT"))
    }
}
