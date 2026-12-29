package com.awd.wristroute.nav

import android.content.Context
import android.location.Location
import com.awd.wristroute.gpx.GeoPoint
import com.awd.wristroute.gpx.GpxRoute
import com.awd.wristroute.gpx.RouteService
import com.awd.wristroute.model.NavigationInstruction
import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.watch.OfflineRouteSerializer
import com.awd.wristroute.watch.WatchAppMode
import com.awd.wristroute.watch.WatchNavPayload
import com.awd.wristroute.watch.WatchNavSource
import com.awd.wristroute.watch.OsmTileHelper
import com.awd.wristroute.watch.WearEngineBridge
import com.awd.wristroute.service.LiveNavigationService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Connects [LiveNavigationEngine] to the real phone: LocationManager fixes
 * in, `nav_state` payloads to the watch bridge and [NavigationInstruction]
 * updates to the UI store out, automatic reroute through [RouteService]
 * when the engine confirms off-route.
 *
 * Lives in the Application so guidance survives Activity recreation.
 * Location fixes arrive from [LiveNavigationService], a foreground
 * service of type location, so guidance keeps running with the screen
 * off and the app backgrounded.
 */
class LiveNavigationController(
    private val context: Context,
    private val bridge: WearEngineBridge,
    private val onInstruction: (NavigationInstruction?) -> Unit,
    private val routeService: RouteService = RouteService()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _liveState = MutableStateFlow<LiveNavState?>(null)
    val liveState: StateFlow<LiveNavState?> = _liveState.asStateFlow()

    private val _activeRoute = MutableStateFlow<GpxRoute?>(null)
    val activeRoute: StateFlow<GpxRoute?> = _activeRoute.asStateFlow()

    private var engine: LiveNavigationEngine? = null
    private var sessionId: String = ""
    private var seq: Long = 0
    private var rerouting = false
    private var lastSentAtMillis = 0L
    private var lastSentManeuverAlong: Double? = null
    private var watchMode: WatchAppMode = WatchAppMode.HUD
    private val frameThrottle = FrameThrottle()
    private var lastBearingDegrees: Double = 0.0

    private val _locationHealth = MutableStateFlow(LocationHealth.WAITING_FIX)
    val locationHealth: StateFlow<LocationHealth> = _locationHealth.asStateFlow()

    fun setLocationHealth(health: LocationHealth) {
        _locationHealth.value = health
    }

    val isNavigating: Boolean get() = engine != null

    fun start(route: GpxRoute, mode: WatchAppMode) {
        cleanup()
        watchMode = mode
        _activeRoute.value = route
        engine = LiveNavigationEngine(route)
        sessionId = "nav-" + System.currentTimeMillis()
        seq = 0
        lastSentAtMillis = 0L
        lastSentManeuverAlong = null
        frameThrottle.reset()
        _locationHealth.value = LocationHealth.WAITING_FIX
        scope.launch {
            bridge.sendRouteData(
                OfflineRouteSerializer.toJson(route).toByteArray(Charsets.UTF_8)
            )
        }
        // Foreground service owns LocationManager from here; it reports
        // permission/provider problems back through setLocationHealth.
        LiveNavigationService.start(context)
    }

    /** User pressed stop (UI or notification action). */
    fun stop() {
        cleanup()
        LiveNavigationService.stop(context)
    }

    /** Clear guidance state without touching the service (service calls this). */
    fun cleanup() {
        engine = null
        _liveState.value = null
        _activeRoute.value = null
        frameThrottle.reset()
        onInstruction(null)
    }

    /** Fixes flow in from LiveNavigationService. */
    fun onLocationFix(location: Location) {
        if (_locationHealth.value != LocationHealth.OK) {
            _locationHealth.value = LocationHealth.OK
        }
        val activeEngine = engine ?: return
        val route = _activeRoute.value ?: return
        val fix = NavFix(
            point = GeoPoint(location.latitude, location.longitude),
            speedMetersPerSecond = if (location.hasSpeed()) location.speed.toDouble() else null,
            bearingDegrees = if (location.hasBearing()) location.bearing.toDouble() else null,
            accuracyMeters = if (location.hasAccuracy()) location.accuracy.toDouble() else null,
            timestampMillis = location.time.takeIf { it > 0 } ?: System.currentTimeMillis()
        )
        val state = activeEngine.onFix(fix)
        _liveState.value = state
        publish(state, route)

        maybeSendFrame(state, route, fix)
        if (state.phase == NavPhase.ARRIVED) {
            stop()
            return
        }
        if (state.shouldReroute && !rerouting) {
            rerouting = true
            scope.launch {
                try {
                    val rebuilt = routeService.buildRoute(
                        start = fix.point,
                        end = route.end,
                        profile = route.profile,
                        customName = route.name
                    ).getOrNull()
                    if (rebuilt != null && engine != null) {
                        start(rebuilt, watchMode)
                    }
                } finally {
                    rerouting = false
                }
            }
        }
    }

    /**
     * Heading-up map frame to the watch, MAP mode only, throttled by
     * [FrameThrottle] (min 1,5 s, only on real move/turn). Telemetry
     * nav_state stays separate at 1x/second. The HarmonyOS bridge is
     * still a stub until v1 Wear Engine; frames go through the same
     * bridge call; the HarmonyOS transport sends it as the
     * `map_snapshot.png` file once Wear Engine is configured.
     */
    private fun maybeSendFrame(state: LiveNavState, route: GpxRoute, fix: NavFix) {
        if (watchMode != WatchAppMode.MAP) return
        val bearing = when {
            fix.bearingDegrees != null && (fix.speedMetersPerSecond ?: 0.0) > 1.0 ->
                fix.bearingDegrees
            state.nextManeuver != null ->
                bearingBetween(state.snappedPoint, state.nextManeuver.location)
            else -> lastBearingDegrees
        }
        lastBearingDegrees = bearing
        val now = System.currentTimeMillis()
        if (!frameThrottle.shouldSend(now, fix.point, bearing)) return
        frameThrottle.markSent(now, fix.point, bearing)
        scope.launch {
            val frame = runCatching {
                OsmTileHelper.renderHeadingUpFrame(
                    context = context,
                    route = route,
                    userPoint = fix.point,
                    bearingDegrees = bearing,
                    speedKmh = state.speedKmh
                )
            }.getOrNull() ?: return@launch
            bridge.sendMapSnapshot(frame)
        }
    }

    private fun bearingBetween(from: GeoPoint, to: GeoPoint): Double {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val dLon = Math.toRadians(to.longitude - from.longitude)
        val y = kotlin.math.sin(dLon) * kotlin.math.cos(lat2)
        val x = kotlin.math.cos(lat1) * kotlin.math.sin(lat2) -
            kotlin.math.sin(lat1) * kotlin.math.cos(lat2) * kotlin.math.cos(dLon)
        return HeadingUpFrame.normalizeBearing(
            Math.toDegrees(kotlin.math.atan2(y, x))
        )
    }

    private fun publish(state: LiveNavState, route: GpxRoute) {
        val maneuver = state.nextManeuver
        val direction = when {
            state.phase == NavPhase.ARRIVED -> TurnDirection.ARRIVE
            maneuver != null -> maneuver.direction
            else -> TurnDirection.STRAIGHT
        }
        val distanceMeters = state.distanceToNextManeuverMeters?.toInt()
        val instruction = NavigationInstruction(
            direction = direction,
            distanceText = distanceMeters?.let { formatDistance(it.toDouble()) },
            distanceMeters = distanceMeters,
            streetName = maneuver?.streetName?.takeIf { it.isNotEmpty() }
                ?: route.end.label,
            etaText = formatEta(state),
            roundaboutExit = maneuver?.roundaboutExit,
            timestampMillis = state.timestampMillis
        )
        onInstruction(instruction)

        // Throttle watch traffic: at most one telemetry per second, sooner
        // when the maneuver changes. Both shapes go out: legacy nav_state
        // for current watch apps and the versioned telemetry envelope;
        // both watch parsers accept both forms.
        val now = System.currentTimeMillis()
        val maneuverChanged = maneuver?.distanceAlongRouteMeters != lastSentManeuverAlong
        if (!maneuverChanged && now - lastSentAtMillis < MIN_SEND_INTERVAL_MS) return
        lastSentAtMillis = now
        lastSentManeuverAlong = maneuver?.distanceAlongRouteMeters
        seq++
        val payload = WatchNavPayload(
            source = WatchNavSource.WRISTROUTE_MAP,
            mode = watchMode,
            direction = direction,
            distanceText = instruction.distanceText.orEmpty(),
            streetName = instruction.streetName.orEmpty(),
            etaText = instruction.etaText.orEmpty(),
            speedKmh = state.speedKmh,
            shouldVibrate = distanceMeters != null && distanceMeters <= VIBRATE_WITHIN_M,
            doubleVibrate = direction == TurnDirection.ARRIVE ||
                (distanceMeters != null && distanceMeters <= DOUBLE_VIBRATE_WITHIN_M),
            hasMapImage = watchMode == WatchAppMode.MAP,
            timestampMillis = state.timestampMillis
        )
        val envelope = NavTelemetry.envelopeJson(state, seq, sessionId)
        scope.launch {
            bridge.sendState(payload)
            bridge.sendEnvelope(envelope)
        }
    }

    private fun formatDistance(meters: Double): String =
        if (meters >= 1000.0) {
            String.format(Locale.forLanguageTag("id-ID"), "%.1f km", meters / 1000.0)
        } else {
            "${meters.toInt()} m"
        }

    private fun formatEta(state: LiveNavState): String {
        val minutes = (state.remainingSeconds / 60.0).toInt()
        val km = String.format(Locale.forLanguageTag("id-ID"), "%.1f km", state.remainingMeters / 1000.0)
        return "$minutes mnt · $km"
    }

    companion object {
        private const val MIN_SEND_INTERVAL_MS = 1_000L
        private const val VIBRATE_WITHIN_M = 200
        private const val DOUBLE_VIBRATE_WITHIN_M = 60
    }
}
