package com.awd.wristroute

import com.awd.wristroute.gpx.GeoPoint
import com.awd.wristroute.gpx.GpxRoute
import com.awd.wristroute.gpx.RouteProfile
import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.nav.LiveNavigationEngine
import com.awd.wristroute.nav.NavFix
import com.awd.wristroute.nav.NavPhase
import com.awd.wristroute.nav.NavTelemetry
import com.awd.wristroute.nav.RouteManeuver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveNavigationEngineTest {

    // Straight 2.2 km route heading south, one left turn halfway.
    private fun route(): GpxRoute {
        val points = (0..20).map { i ->
            GeoPoint(latitude = -6.1700 - i * 0.001, longitude = 106.8300)
        }
        val length = LiveNavigationEngine.haversineMeters(points.first(), points.last())
        val turnAt = length / 2.0
        return GpxRoute(
            name = "Uji",
            profile = RouteProfile.DRIVING,
            start = points.first(),
            end = points.last(),
            trackPoints = points,
            distanceMeters = length,
            durationSeconds = 360.0,
            turnSummaries = emptyList(),
            maneuvers = listOf(
                RouteManeuver(
                    type = "depart", modifier = "straight",
                    direction = TurnDirection.STRAIGHT, streetName = "Jl. Awal",
                    location = points.first(), distanceMeters = turnAt,
                    durationSeconds = 180.0, distanceAlongRouteMeters = 0.0
                ),
                RouteManeuver(
                    type = "turn", modifier = "left",
                    direction = TurnDirection.LEFT, streetName = "Jl. Belok",
                    location = points[10], distanceMeters = length - turnAt,
                    durationSeconds = 180.0, distanceAlongRouteMeters = turnAt
                ),
                RouteManeuver(
                    type = "arrive", modifier = "straight",
                    direction = TurnDirection.ARRIVE, streetName = "Tujuan",
                    location = points.last(), distanceMeters = 0.0,
                    durationSeconds = 0.0, distanceAlongRouteMeters = length
                )
            )
        )
    }

    @Test
    fun snapsAndReportsNextManeuverAndEta() {
        val engine = LiveNavigationEngine(route())
        // ~10 m east of the route, a quarter of the way along.
        val state = engine.onFix(
            NavFix(GeoPoint(-6.1750, 106.83009), speedMetersPerSecond = 10.0)
        )
        assertEquals(NavPhase.ON_ROUTE, state.phase)
        assertTrue(state.distanceFromRouteMeters < 20.0)
        assertEquals(TurnDirection.LEFT, state.nextManeuver?.direction)
        val distToTurn = state.distanceToNextManeuverMeters ?: -1.0
        assertTrue(distToTurn in 400.0..700.0)
        assertTrue(state.remainingMeters > 1400.0)
        assertTrue(state.remainingSeconds in 100.0..360.0)
        assertEquals(36, state.speedKmh)
        assertFalse(state.shouldReroute)
    }

    @Test
    fun offRouteNeedsConfirmationThenFiresRerouteOnce() {
        val engine = LiveNavigationEngine(route())
        // ~200 m east: beyond the hard threshold, confirms immediately.
        val far = GeoPoint(-6.1750, 106.8318)
        val first = engine.onFix(NavFix(far))
        assertEquals(NavPhase.OFF_ROUTE, first.phase)
        assertTrue(first.shouldReroute)
        val second = engine.onFix(NavFix(far))
        assertEquals(NavPhase.OFF_ROUTE, second.phase)
        assertFalse(second.shouldReroute)
        // Back on route clears the state; a new excursion can fire again.
        val back = engine.onFix(NavFix(GeoPoint(-6.1760, 106.8300)))
        assertEquals(NavPhase.ON_ROUTE, back.phase)
        val again = engine.onFix(NavFix(far))
        assertTrue(again.shouldReroute)
    }

    @Test
    fun moderateDeviationNeedsThreeFixes() {
        val engine = LiveNavigationEngine(route())
        // ~60 m east: beyond 45 m threshold, below 120 m hard limit.
        val offset = GeoPoint(-6.1750, 106.83054)
        assertEquals(NavPhase.ON_ROUTE, engine.onFix(NavFix(offset)).phase)
        assertEquals(NavPhase.ON_ROUTE, engine.onFix(NavFix(offset)).phase)
        val third = engine.onFix(NavFix(offset))
        assertEquals(NavPhase.OFF_ROUTE, third.phase)
        assertTrue(third.shouldReroute)
    }

    @Test
    fun arrivalNearDestination() {
        val engine = LiveNavigationEngine(route())
        val state = engine.onFix(NavFix(GeoPoint(-6.18995, 106.8300)))
        assertEquals(NavPhase.ARRIVED, state.phase)
        assertTrue(state.remainingMeters < 30.0)
    }

    @Test
    fun telemetryEnvelopeIsVersionedAndCompact() {
        val engine = LiveNavigationEngine(route())
        val state = engine.onFix(
            NavFix(GeoPoint(-6.1750, 106.8300), speedMetersPerSecond = 8.0, timestampMillis = 123L)
        )
        val json = NavTelemetry.envelopeJson(state, seq = 7, session = "nav-test")
        assertTrue(json.contains("\"v\":1"))
        assertTrue(json.contains("\"type\":\"telemetry\""))
        assertTrue(json.contains("\"seq\":7"))
        assertTrue(json.contains("\"maneuver\":\"LEFT\""))
        assertTrue(json.contains("\"street\":\"Jl. Belok\""))
        assertTrue(json.toByteArray(Charsets.UTF_8).size < 1024)
    }
}
