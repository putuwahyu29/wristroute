package com.awd.wristroute.nav

import com.awd.wristroute.gpx.GeoPoint
import com.awd.wristroute.gpx.GpxRoute
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** One GPS fix fed into [LiveNavigationEngine]. */
data class NavFix(
    val point: GeoPoint,
    val speedMetersPerSecond: Double? = null,
    val bearingDegrees: Double? = null,
    val accuracyMeters: Double? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

enum class NavPhase {
    ON_ROUTE,
    OFF_ROUTE,
    ARRIVED
}

/**
 * Snapshot of live guidance after one fix. [shouldReroute] is an edge
 * trigger: it fires once when off-route is confirmed, then stays quiet
 * until the rider is back on a route (see hysteresis in the engine).
 */
data class LiveNavState(
    val phase: NavPhase,
    val snappedPoint: GeoPoint,
    val distanceAlongRouteMeters: Double,
    val distanceFromRouteMeters: Double,
    val remainingMeters: Double,
    val remainingSeconds: Double,
    val nextManeuver: RouteManeuver?,
    val followingManeuver: RouteManeuver?,
    val distanceToNextManeuverMeters: Double?,
    val speedKmh: Int,
    val shouldReroute: Boolean,
    val timestampMillis: Long
)

/**
 * Pure live-navigation engine: snap-to-route, next maneuver, ETA,
 * off-route detection with hysteresis, arrival. No Android types, so the
 * whole guidance logic is unit-testable on the JVM.
 *
 * Off-route policy tuned for motorcycle use in dense streets:
 * - a fix farther than [offRouteThresholdMeters] from the route starts a
 *   confirmation window; [offRouteConfirmFixes] consecutive far fixes (or
 *   one fix beyond [offRouteHardMeters]) confirm off-route and fire one
 *   reroute request;
 * - returning within [onRouteThresholdMeters] clears the off-route state,
 *   so GPS jitter around a parallel alley does not flap the guidance.
 */
class LiveNavigationEngine(
    private val route: GpxRoute,
    private val offRouteThresholdMeters: Double = 45.0,
    private val onRouteThresholdMeters: Double = 25.0,
    private val offRouteHardMeters: Double = 120.0,
    private val offRouteConfirmFixes: Int = 3,
    private val arrivalRadiusMeters: Double = 30.0
) {
    private val points: List<GeoPoint> = route.trackPoints
    private val cumulative: DoubleArray = DoubleArray(points.size).also { acc ->
        for (i in 1 until points.size) {
            acc[i] = acc[i - 1] + haversineMeters(points[i - 1], points[i])
        }
    }
    private val geometryLength: Double = if (cumulative.isEmpty()) 0.0 else cumulative.last()
    private val totalMeters: Double =
        if (route.distanceMeters > 0) route.distanceMeters else geometryLength
    private val maneuvers: List<RouteManeuver> = route.maneuvers
        .sortedBy { it.distanceAlongRouteMeters }

    private var farFixStreak = 0
    private var offRoute = false
    private var rerouteFiredForThisExcursion = false
    private var arrived = false
    private var lastAlongMeters = 0.0

    fun onFix(fix: NavFix): LiveNavState {
        val snap = snapToRoute(fix.point)
        // Progress never jumps backwards by more than a small GPS wobble,
        // which keeps the next-maneuver distance stable at junctions.
        val along = max(snap.alongMeters, lastAlongMeters - BACKWARD_TOLERANCE_METERS)
            .coerceIn(0.0, max(totalMeters, geometryLength))
        if (!offRoute) lastAlongMeters = max(lastAlongMeters, along)

        val remaining = max(0.0, totalMeters - along)
        val destinationDistance = if (points.isEmpty()) Double.MAX_VALUE
            else haversineMeters(fix.point, points.last())
        if (!arrived && remaining <= arrivalRadiusMeters &&
            destinationDistance <= arrivalRadiusMeters * 1.5
        ) {
            arrived = true
        }

        var shouldReroute = false
        if (!arrived) {
            when {
                snap.distanceMeters > offRouteHardMeters -> {
                    farFixStreak = offRouteConfirmFixes
                }
                snap.distanceMeters > offRouteThresholdMeters -> farFixStreak++
                snap.distanceMeters <= onRouteThresholdMeters -> {
                    farFixStreak = 0
                    offRoute = false
                    rerouteFiredForThisExcursion = false
                }
                else -> {
                    // Hysteresis band: neither confirm nor clear.
                }
            }
            if (!offRoute && farFixStreak >= offRouteConfirmFixes) {
                offRoute = true
            }
            if (offRoute && !rerouteFiredForThisExcursion) {
                shouldReroute = true
                rerouteFiredForThisExcursion = true
            }
        }

        val upcoming = maneuvers.filter {
            !it.isDepart && it.distanceAlongRouteMeters > along + MANEUVER_PASSED_TOLERANCE_METERS
        }
        val next = upcoming.firstOrNull()
        val following = upcoming.getOrNull(1)

        return LiveNavState(
            phase = when {
                arrived -> NavPhase.ARRIVED
                offRoute -> NavPhase.OFF_ROUTE
                else -> NavPhase.ON_ROUTE
            },
            snappedPoint = snap.point,
            distanceAlongRouteMeters = along,
            distanceFromRouteMeters = snap.distanceMeters,
            remainingMeters = remaining,
            remainingSeconds = estimateRemainingSeconds(remaining, fix),
            nextManeuver = next,
            followingManeuver = following,
            distanceToNextManeuverMeters = next?.let {
                max(0.0, it.distanceAlongRouteMeters - along)
            },
            speedKmh = fix.speedMetersPerSecond?.let { (it * 3.6).toInt().coerceAtLeast(0) } ?: 0,
            shouldReroute = shouldReroute,
            timestampMillis = fix.timestampMillis
        )
    }

    private fun estimateRemainingSeconds(remainingMeters: Double, fix: NavFix): Double {
        if (remainingMeters <= 0.0) return 0.0
        // Blend the routing engine's average pace with current speed: the
        // route duration already encodes road class, current speed reacts
        // to traffic. Never promise faster than either alone suggests by
        // more than the blend.
        val routePace = if (totalMeters > 0 && route.durationSeconds > 0) {
            route.durationSeconds * (remainingMeters / totalMeters)
        } else {
            remainingMeters / DEFAULT_SPEED_MPS
        }
        val speed = fix.speedMetersPerSecond
        return if (speed != null && speed > 2.0) {
            val bySpeed = remainingMeters / speed
            (routePace + bySpeed) / 2.0
        } else {
            routePace
        }
    }

    private data class Snap(val point: GeoPoint, val alongMeters: Double, val distanceMeters: Double)

    private fun snapToRoute(point: GeoPoint): Snap {
        if (points.isEmpty()) return Snap(point, 0.0, 0.0)
        if (points.size == 1) {
            return Snap(points[0], 0.0, haversineMeters(point, points[0]))
        }
        var best = Snap(points[0], 0.0, Double.MAX_VALUE)
        for (i in 0 until points.lastIndex) {
            val a = points[i]
            val b = points[i + 1]
            val segmentLength = cumulative[i + 1] - cumulative[i]
            val t = projectionFraction(point, a, b)
            val projected = GeoPoint(
                latitude = a.latitude + (b.latitude - a.latitude) * t,
                longitude = a.longitude + (b.longitude - a.longitude) * t
            )
            val distance = haversineMeters(point, projected)
            if (distance < best.distanceMeters) {
                best = Snap(projected, cumulative[i] + segmentLength * t, distance)
            }
        }
        return best
    }

    /** Fraction along segment a-b closest to [point], in a local flat projection. */
    private fun projectionFraction(point: GeoPoint, a: GeoPoint, b: GeoPoint): Double {
        val latRad = Math.toRadians((a.latitude + b.latitude) / 2.0)
        val ax = Math.toRadians(a.longitude) * cos(latRad)
        val ay = Math.toRadians(a.latitude)
        val bx = Math.toRadians(b.longitude) * cos(latRad)
        val by = Math.toRadians(b.latitude)
        val px = Math.toRadians(point.longitude) * cos(latRad)
        val py = Math.toRadians(point.latitude)
        val dx = bx - ax
        val dy = by - ay
        val lengthSq = dx * dx + dy * dy
        if (lengthSq == 0.0) return 0.0
        return (((px - ax) * dx + (py - ay) * dy) / lengthSq).coerceIn(0.0, 1.0)
    }

    companion object {
        private const val BACKWARD_TOLERANCE_METERS = 15.0
        private const val MANEUVER_PASSED_TOLERANCE_METERS = 5.0
        private const val DEFAULT_SPEED_MPS = 8.3

        fun haversineMeters(a: GeoPoint, b: GeoPoint): Double {
            val earthRadius = 6_371_000.0
            val dLat = Math.toRadians(b.latitude - a.latitude)
            val dLon = Math.toRadians(b.longitude - a.longitude)
            val lat1 = Math.toRadians(a.latitude)
            val lat2 = Math.toRadians(b.latitude)
            val h = sin(dLat / 2) * sin(dLat / 2) +
                cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
            return 2 * earthRadius * asin(min(1.0, sqrt(h)))
        }
    }
}
