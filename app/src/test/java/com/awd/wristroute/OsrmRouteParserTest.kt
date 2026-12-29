package com.awd.wristroute

import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.nav.OsrmRouteParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OsrmRouteParserTest {

    // Realistic OSRM shape: depart, sharp left, roundabout exit 2,
    // unnamed slight right, arrive. Coordinates around central Jakarta.
    private val fixture = """
    {
      "code": "Ok",
      "routes": [{
        "distance": 2400.0,
        "duration": 540.0,
        "geometry": {"type": "LineString", "coordinates": [
          [106.827153, -6.175392], [106.826000, -6.180000],
          [106.824000, -6.185000], [106.822920, -6.194449]
        ]},
        "legs": [{
          "distance": 2400.0, "duration": 540.0,
          "steps": [
            {"distance": 800.0, "duration": 180.0, "name": "Jl. Medan Merdeka",
             "maneuver": {"type": "depart", "modifier": "straight",
               "location": [106.827153, -6.175392], "bearing_before": 0, "bearing_after": 190}},
            {"distance": 700.0, "duration": 150.0, "name": "Jl. M.H. Thamrin",
             "maneuver": {"type": "turn", "modifier": "sharp left",
               "location": [106.826000, -6.180000], "bearing_before": 190, "bearing_after": 95}},
            {"distance": 600.0, "duration": 140.0, "name": "Jl. Jend. Sudirman",
             "maneuver": {"type": "roundabout", "modifier": "slight right", "exit": 2,
               "location": [106.824000, -6.185000], "bearing_before": 180, "bearing_after": 200}},
            {"distance": 300.0, "duration": 70.0, "name": "",
             "maneuver": {"type": "turn", "modifier": "slight right",
               "location": [106.823500, -6.190000], "bearing_before": 200, "bearing_after": 225}},
            {"distance": 0.0, "duration": 0.0, "name": "Bundaran HI",
             "maneuver": {"type": "arrive", "modifier": "straight",
               "location": [106.822920, -6.194449], "bearing_before": 225, "bearing_after": 0}}
          ]
        }]
      }]
    }
    """.trimIndent()

    @Test
    fun parsesAllManeuversStructured() {
        val route = OsrmRouteParser.parseResponse(fixture)
        assertEquals(4, route.trackPoints.size)
        assertEquals(2400.0, route.distanceMeters, 0.001)
        assertEquals(5, route.maneuvers.size)

        val depart = route.maneuvers[0]
        assertTrue(depart.isDepart)
        assertEquals(0.0, depart.distanceAlongRouteMeters, 0.001)

        val sharp = route.maneuvers[1]
        assertEquals(TurnDirection.SHARP_LEFT, sharp.direction)
        assertEquals("Jl. M.H. Thamrin", sharp.streetName)
        assertEquals(800.0, sharp.distanceAlongRouteMeters, 0.001)
        assertEquals(95, sharp.bearingAfter)

        val roundabout = route.maneuvers[2]
        assertEquals(TurnDirection.ROUNDABOUT, roundabout.direction)
        assertEquals(2, roundabout.roundaboutExit)
        assertEquals(1500.0, roundabout.distanceAlongRouteMeters, 0.001)

        val unnamed = route.maneuvers[3]
        assertEquals(TurnDirection.SLIGHT_RIGHT, unnamed.direction)
        assertEquals("", unnamed.streetName)

        val arrive = route.maneuvers[4]
        assertTrue(arrive.isArrive)
        assertEquals(TurnDirection.ARRIVE, arrive.direction)
        assertEquals(2400.0, arrive.distanceAlongRouteMeters, 0.001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonOkCode() {
        OsrmRouteParser.parseResponse("""{"code":"NoRoute","routes":[]}""")
    }
}
