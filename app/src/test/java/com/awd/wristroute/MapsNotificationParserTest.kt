package com.awd.wristroute

import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.parser.MapsNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MapsNotificationParserTest {

    @Test
    fun parsesIndonesianLeftTurnMatchingPhoto() {
        val result = MapsNotificationParser.parse(
            title = "200 m",
            text = "Belok kiri ke Jl. Jend. Sudirman",
            subText = "12 mnt · 4,8 km · 18.25"
        )
        assertNotNull(result)
        assertEquals(TurnDirection.LEFT, result!!.direction)
        assertEquals("200 m", result.distanceText)
        assertEquals(200, result.distanceMeters)
        assertEquals("Jl. Jend. Sudirman", result.streetName)
        assertEquals("12 mnt · 4,8 km · 18.25", result.etaText)
    }

    @Test
    fun parsesIndonesianRightTurnWithDecimalKm() {
        val result = MapsNotificationParser.parse(
            title = "1,2 km",
            text = "Belok kanan menuju Jl. M.H. Thamrin"
        )
        assertNotNull(result)
        assertEquals(TurnDirection.RIGHT, result!!.direction)
        assertEquals("1,2 km", result.distanceText)
        assertEquals(1200, result.distanceMeters)
        assertEquals("Jl. M.H. Thamrin", result.streetName)
    }

    @Test
    fun parsesIndonesianRoundaboutWithExitNumber() {
        val result = MapsNotificationParser.parse(
            title = "100 m",
            text = "Di bundaran, ambil keluar ke-2 ke Jl. Asia Afrika"
        )
        assertNotNull(result)
        assertEquals(TurnDirection.ROUNDABOUT, result!!.direction)
        assertEquals(2, result.roundaboutExit)
        assertEquals("Jl. Asia Afrika", result.streetName)
    }

    @Test
    fun parsesIndonesianUTurn() {
        val result = MapsNotificationParser.parse(
            title = "50 m",
            text = "Putar balik di Jl. Braga"
        )
        assertNotNull(result)
        assertEquals(TurnDirection.U_TURN_LEFT, result!!.direction)
        assertEquals("Jl. Braga", result.streetName)
    }

    @Test
    fun parsesIndonesianArrivalWithoutMisclassifyingLeftSide() {
        val result = MapsNotificationParser.parse(
            title = "Tiba di tujuan",
            text = "Tujuan Anda ada di sebelah kiri"
        )
        assertNotNull(result)
        assertEquals(TurnDirection.ARRIVE, result!!.direction)
    }

    @Test
    fun parsesEnglishSharpRightAndImperialDistance() {
        val result = MapsNotificationParser.parse(
            title = "500 ft",
            text = "Sharp right onto Market St"
        )
        assertNotNull(result)
        assertEquals(TurnDirection.SHARP_RIGHT, result!!.direction)
        assertEquals("500 ft", result.distanceText)
        assertEquals(152, result.distanceMeters)
        assertEquals("Market St", result.streetName)
    }

    @Test
    fun parsesEnglishRoundaboutExit() {
        val result = MapsNotificationParser.parse(
            title = "0.2 mi",
            text = "At the roundabout, take the 3rd exit onto Broadway"
        )
        assertNotNull(result)
        assertEquals(TurnDirection.ROUNDABOUT, result!!.direction)
        assertEquals(3, result.roundaboutExit)
        assertEquals("Broadway", result.streetName)
    }

    @Test
    fun ignoresNonNavigationReviewNotification() {
        val result = MapsNotificationParser.parse(
            title = "Kopi Kenangan",
            text = "Bagikan ulasan tentang kunjungan Anda",
            isOngoing = false
        )
        assertNull(result)
    }

    @Test
    fun ignoresReroutingPlaceholder() {
        val result = MapsNotificationParser.parse(
            title = "Mengalihkan rute...",
            text = "Mencari sinyal GPS",
            isOngoing = true
        )
        assertNull(result)
    }

    @Test
    fun parsesDistanceAndStreetCombinedInTitle() {
        val result = MapsNotificationParser.parse(
            title = "200 m · Jl. Jend. Sudirman",
            text = "Belok kiri"
        )
        assertNotNull(result)
        assertEquals(TurnDirection.LEFT, result!!.direction)
        assertEquals("200 m", result.distanceText)
        assertEquals("Jl. Jend. Sudirman", result.streetName)
    }

    @Test
    fun usesLiveUpdateDistanceAndIconDirectionFallbacks() {
        val result = MapsNotificationParser.parse(
            title = "Jl. Asia Afrika",
            text = null,
            isOngoing = true,
            fallbackDistanceMeters = 180,
            fallbackDirection = TurnDirection.RIGHT
        )
        assertNotNull(result)
        assertEquals(TurnDirection.RIGHT, result!!.direction)
        assertEquals("180 m", result.distanceText)
        assertEquals(180, result.distanceMeters)
        assertEquals("Jl. Asia Afrika", result.streetName)
    }

    @Test
    fun formatsLargeFallbackDistanceAsKm() {
        val result = MapsNotificationParser.parse(
            title = "Jl. Braga",
            text = null,
            isOngoing = true,
            fallbackDistanceMeters = 1400,
            fallbackDirection = TurnDirection.STRAIGHT
        )
        assertNotNull(result)
        assertEquals("1,4 km", result!!.distanceText)
        assertEquals(1400, result.distanceMeters)
    }
}
