package com.awd.wristroute.nav

import com.awd.wristroute.gpx.GeoPoint
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure heading-up frame math, shared by the phone frame renderer and unit
 * tests. No Android types.
 *
 * The rider sits below frame center ([USER_ANCHOR_Y_FRACTION]) so more of
 * the road ahead is visible, and the world rotates so the direction of
 * travel always points up, like Navio/G Navigation watch frames.
 */
object HeadingUpFrame {
    const val FRAME_SIZE_PX = 280
    const val USER_ANCHOR_Y_FRACTION = 0.62

    /** Hard cap for one frame over Bluetooth; renderer degrades to fit. */
    const val MAX_FRAME_BYTES = 48 * 1024

    /** Navio evidence: map frames at minimum 1.200 ms apart. We use 1,5 s. */
    const val MIN_FRAME_INTERVAL_MS = 1_500L

    /** Even when stationary, refresh occasionally so the watch is not stale. */
    const val MAX_FRAME_INTERVAL_MS = 6_000L

    const val STALE_AFTER_MS = 10_000L

    fun normalizeBearing(degrees: Double): Double {
        var b = degrees % 360.0
        if (b < 0) b += 360.0
        return b
    }

    /** Smallest absolute turn between two bearings, 0..180. */
    fun bearingDelta(a: Double, b: Double): Double {
        val d = abs(normalizeBearing(a) - normalizeBearing(b)) % 360.0
        return if (d > 180.0) 360.0 - d else d
    }

    /** Canvas rotation that turns a north-up map into heading-up. */
    fun rotationDegrees(bearingDegrees: Double): Float =
        (-normalizeBearing(bearingDegrees)).toFloat()

    fun userAnchor(sizePx: Int = FRAME_SIZE_PX): Pair<Float, Float> =
        (sizePx / 2f) to (sizePx * USER_ANCHOR_Y_FRACTION).toFloat()

    /**
     * Project [point] into frame pixels around [center] (the rider),
     * rotated heading-up. A point straight ahead lands above the anchor;
     * a point to the rider's right lands right of it, whatever the compass
     * bearing is.
     */
    fun project(
        point: GeoPoint,
        center: GeoPoint,
        bearingDegrees: Double,
        metersPerPixel: Double,
        sizePx: Int = FRAME_SIZE_PX
    ): Pair<Float, Float> {
        val latCos = cos(Math.toRadians(center.latitude)).coerceAtLeast(0.2)
        val east = (point.longitude - center.longitude) * 111_320.0 * latCos
        val north = (point.latitude - center.latitude) * 110_540.0
        val b = Math.toRadians(normalizeBearing(bearingDegrees))
        // Forward unit vector (east, north) and right unit vector.
        val fx = sin(b); val fy = cos(b)
        val rx = cos(b); val ry = -sin(b)
        val ahead = east * fx + north * fy
        val right = east * rx + north * ry
        val (ax, ay) = userAnchor(sizePx)
        return (ax + (right / metersPerPixel)).toFloat() to
            (ay - (ahead / metersPerPixel)).toFloat()
    }

    /** Meters per pixel of slippy-map tiles at [zoom] near [latitude]. */
    fun metersPerPixel(zoom: Int, latitude: Double): Double {
        val latCos = cos(Math.toRadians(latitude)).coerceAtLeast(0.2)
        return 156_543.03392 * latCos / (1 shl zoom).toDouble()
    }

    /** Closer zoom in town, wider at speed so the next turn stays in frame. */
    fun zoomForSpeed(speedKmh: Int): Int = when {
        speedKmh >= 70 -> 14
        speedKmh >= 40 -> 15
        else -> 16
    }

    /** Source bitmap edge needed so a rotated crop has no empty corners. */
    fun sourceSizePx(sizePx: Int = FRAME_SIZE_PX): Int =
        (sizePx * 1.6).toInt()

    fun isStale(frameTimestampMillis: Long, nowMillis: Long): Boolean =
        frameTimestampMillis <= 0L || nowMillis - frameTimestampMillis > STALE_AFTER_MS
}

/**
 * Decides when a new frame is worth its Bluetooth/battery cost: at most
 * one per [HeadingUpFrame.MIN_FRAME_INTERVAL_MS], and only when the rider
 * actually moved or turned, unless the frame is getting old.
 */
class FrameThrottle(
    private val minIntervalMs: Long = HeadingUpFrame.MIN_FRAME_INTERVAL_MS,
    private val maxIntervalMs: Long = HeadingUpFrame.MAX_FRAME_INTERVAL_MS,
    private val minMoveMeters: Double = 8.0,
    private val minTurnDegrees: Double = 10.0
) {
    private var lastSentAtMs: Long = Long.MIN_VALUE / 2
    private var lastPoint: GeoPoint? = null
    private var lastBearing: Double? = null

    fun shouldSend(nowMs: Long, point: GeoPoint, bearingDegrees: Double): Boolean {
        val elapsed = nowMs - lastSentAtMs
        if (elapsed < minIntervalMs) return false
        val prevPoint = lastPoint ?: return true
        val prevBearing = lastBearing ?: return true
        if (elapsed >= maxIntervalMs) return true
        val moved = LiveNavigationEngine.haversineMeters(prevPoint, point)
        val turned = HeadingUpFrame.bearingDelta(prevBearing, bearingDegrees)
        return moved >= minMoveMeters || turned >= minTurnDegrees
    }

    fun markSent(nowMs: Long, point: GeoPoint, bearingDegrees: Double) {
        lastSentAtMs = nowMs
        lastPoint = point
        lastBearing = bearingDegrees
    }

    fun reset() {
        lastSentAtMs = Long.MIN_VALUE / 2
        lastPoint = null
        lastBearing = null
    }
}

enum class LocationHealth {
    OK,
    WAITING_FIX,
    PERMISSION_DENIED,
    LOCATION_OFF
}

/**
 * Pure start/stop policy for the foreground location service, separated so
 * the permission/provider matrix is unit-testable without Android.
 */
object LiveServicePolicy {
    enum class Decision { START, BLOCKED_PERMISSION, BLOCKED_LOCATION_OFF, STOP }

    fun decide(
        navigating: Boolean,
        hasLocationPermission: Boolean,
        anyProviderEnabled: Boolean
    ): Decision = when {
        !navigating -> Decision.STOP
        !hasLocationPermission -> Decision.BLOCKED_PERMISSION
        !anyProviderEnabled -> Decision.BLOCKED_LOCATION_OFF
        else -> Decision.START
    }

    fun healthFor(decision: Decision, hasFix: Boolean): LocationHealth = when (decision) {
        Decision.BLOCKED_PERMISSION -> LocationHealth.PERMISSION_DENIED
        Decision.BLOCKED_LOCATION_OFF -> LocationHealth.LOCATION_OFF
        Decision.START -> if (hasFix) LocationHealth.OK else LocationHealth.WAITING_FIX
        Decision.STOP -> LocationHealth.WAITING_FIX
    }
}
