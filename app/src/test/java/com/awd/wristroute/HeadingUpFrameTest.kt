package com.awd.wristroute

import com.awd.wristroute.gpx.GeoPoint
import com.awd.wristroute.nav.FrameThrottle
import com.awd.wristroute.nav.HeadingUpFrame
import com.awd.wristroute.nav.LiveServicePolicy
import com.awd.wristroute.nav.LocationHealth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeadingUpFrameTest {

    private val center = GeoPoint(-6.200000, 106.816666)

    @Test
    fun pointAheadLandsAboveAnchorWhateverTheBearing() {
        // ~100 m north of center, heading north: ahead = up.
        val north = GeoPoint(center.latitude + 0.0009, center.longitude)
        val (xN, yN) = HeadingUpFrame.project(north, center, 0.0, 2.0)
        val (ax, ay) = HeadingUpFrame.userAnchor()
        assertEquals(ax, xN, 1.5f)
        assertTrue(yN < ay - 30f)

        // ~100 m east, heading east: also ahead = up, not right.
        val east = GeoPoint(center.latitude, center.longitude + 0.0009)
        val (xE, yE) = HeadingUpFrame.project(east, center, 90.0, 2.0)
        assertEquals(ax, xE, 2.5f)
        assertTrue(yE < ay - 30f)
    }

    @Test
    fun pointToTheRightStaysRightWhenHeadingEast() {
        // Heading east, south is on the rider's right.
        val south = GeoPoint(center.latitude - 0.0009, center.longitude)
        val (x, y) = HeadingUpFrame.project(south, center, 90.0, 2.0)
        val (ax, ay) = HeadingUpFrame.userAnchor()
        assertTrue(x > ax + 30f)
        assertEquals(ay, y, 2.5f)
    }

    @Test
    fun rotationAndBearingMath() {
        assertEquals(0f, HeadingUpFrame.rotationDegrees(0.0), 0.01f)
        assertEquals(-90f, HeadingUpFrame.rotationDegrees(90.0), 0.01f)
        assertEquals(-350f, HeadingUpFrame.rotationDegrees(-10.0), 0.01f)
        assertEquals(20.0, HeadingUpFrame.bearingDelta(350.0, 10.0), 0.01)
        assertEquals(180.0, HeadingUpFrame.bearingDelta(0.0, 180.0), 0.01)
        assertEquals(10.0, HeadingUpFrame.normalizeBearing(370.0), 0.01)
    }

    @Test
    fun anchorBelowCenterAndZoomBySpeed() {
        val (_, ay) = HeadingUpFrame.userAnchor(280)
        assertTrue(ay > 140f)
        assertEquals(16, HeadingUpFrame.zoomForSpeed(20))
        assertEquals(15, HeadingUpFrame.zoomForSpeed(50))
        assertEquals(14, HeadingUpFrame.zoomForSpeed(90))
        assertTrue(HeadingUpFrame.sourceSizePx(280) > 280)
        assertTrue(HeadingUpFrame.metersPerPixel(16, -6.2) in 2.0..2.6)
    }

    @Test
    fun staleAfterTenSeconds() {
        assertFalse(HeadingUpFrame.isStale(1_000L, 5_000L))
        assertTrue(HeadingUpFrame.isStale(1_000L, 12_000L))
        assertTrue(HeadingUpFrame.isStale(0L, 12_000L))
    }

    @Test
    fun throttleRespectsIntervalMoveAndTurn() {
        val throttle = FrameThrottle()
        assertTrue(throttle.shouldSend(0L, center, 0.0))
        throttle.markSent(0L, center, 0.0)
        // Too soon even after moving far.
        val far = GeoPoint(center.latitude + 0.01, center.longitude)
        assertFalse(throttle.shouldSend(1_000L, far, 90.0))
        // Interval passed but neither moved nor turned: skip.
        assertFalse(throttle.shouldSend(2_000L, center, 3.0))
        // Turned enough: send.
        assertTrue(throttle.shouldSend(2_000L, center, 25.0))
        throttle.markSent(2_000L, center, 25.0)
        // Moved enough: send.
        assertTrue(throttle.shouldSend(4_000L, far, 25.0))
        throttle.markSent(4_000L, far, 25.0)
        // Stationary refresh once the frame gets old.
        assertFalse(throttle.shouldSend(6_000L, far, 25.0))
        assertTrue(throttle.shouldSend(11_000L, far, 25.0))
    }

    @Test
    fun servicePolicyMatrix() {
        assertEquals(
            LiveServicePolicy.Decision.START,
            LiveServicePolicy.decide(true, true, true)
        )
        assertEquals(
            LiveServicePolicy.Decision.BLOCKED_PERMISSION,
            LiveServicePolicy.decide(true, false, true)
        )
        assertEquals(
            LiveServicePolicy.Decision.BLOCKED_LOCATION_OFF,
            LiveServicePolicy.decide(true, true, false)
        )
        assertEquals(
            LiveServicePolicy.Decision.STOP,
            LiveServicePolicy.decide(false, true, true)
        )
        assertEquals(
            LocationHealth.PERMISSION_DENIED,
            LiveServicePolicy.healthFor(
                LiveServicePolicy.Decision.BLOCKED_PERMISSION, false
            )
        )
        assertEquals(
            LocationHealth.WAITING_FIX,
            LiveServicePolicy.healthFor(LiveServicePolicy.Decision.START, false)
        )
        assertEquals(
            LocationHealth.OK,
            LiveServicePolicy.healthFor(LiveServicePolicy.Decision.START, true)
        )
    }
}
