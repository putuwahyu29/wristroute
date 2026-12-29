package com.awd.wristroute.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.awd.wristroute.MainActivity
import com.awd.wristroute.NavBandApp
import com.awd.wristroute.R
import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.nav.LiveNavState
import com.awd.wristroute.nav.LiveServicePolicy
import com.awd.wristroute.nav.LocationHealth
import com.awd.wristroute.nav.NavPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Foreground service (type location) that owns LocationManager while live
 * guidance runs, so navigation survives screen-off and Samsung One UI
 * background limits as far as an app can guarantee. Fixes flow into
 * [com.awd.wristroute.nav.LiveNavigationController]; the persistent
 * notification shows the next maneuver and a stop action.
 *
 * Permission/provider problems never crash: they surface as
 * [LocationHealth] for the UI plus a plain notification, and the service
 * stops itself instead of pretending to navigate.
 */
class LiveNavigationService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var stateObserverJob: kotlinx.coroutines.Job? = null
    private var healthObserverJob: kotlinx.coroutines.Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var updatesRegistered = false

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            app.liveNavigation.onLocationFix(location)
        }

        override fun onProviderDisabled(provider: String) {
            if (!anyProviderEnabled()) {
                app.liveNavigation.setLocationHealth(LocationHealth.LOCATION_OFF)
                updateNotification(null, LocationHealth.LOCATION_OFF)
            }
        }

        override fun onProviderEnabled(provider: String) {
            registerUpdates()
            app.liveNavigation.setLocationHealth(LocationHealth.WAITING_FIX)
        }
    }

    private val app: NavBandApp get() = application as NavBandApp

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            app.liveNavigation.cleanup()
            stopSelf()
            return START_NOT_STICKY
        }
        val decision = LiveServicePolicy.decide(
            navigating = app.liveNavigation.isNavigating,
            hasLocationPermission = hasLocationPermission(),
            anyProviderEnabled = anyProviderEnabled()
        )
        when (decision) {
            LiveServicePolicy.Decision.STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            LiveServicePolicy.Decision.BLOCKED_PERMISSION,
            LiveServicePolicy.Decision.BLOCKED_LOCATION_OFF -> {
                val health = LiveServicePolicy.healthFor(decision, hasFix = false)
                app.liveNavigation.setLocationHealth(health)
                // Cannot startForeground with location type without the
                // permission (API 34+ throws); a plain notification plus
                // UI state is the honest signal, then stop.
                notifyProblem(health)
                stopSelf()
                return START_NOT_STICKY
            }
            LiveServicePolicy.Decision.START -> Unit
        }

        ensureChannel()
        val notification = buildNotification(null, LocationHealth.WAITING_FIX)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        acquireWakeLock()
        registerUpdates()
        observeState()
        // Guidance state lives in the Application; if the process dies the
        // route is gone too, so sticky restart would only fake navigation.
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        runCatching {
            (getSystemService(LOCATION_SERVICE) as LocationManager)
                .removeUpdates(listener)
        }
        updatesRegistered = false
        stateObserverJob?.cancel()
        healthObserverJob?.cancel()
        stateObserverJob = null
        healthObserverJob = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        scope.cancel()
        super.onDestroy()
    }

    private fun observeState() {
        stateObserverJob?.cancel()
        healthObserverJob?.cancel()
        stateObserverJob = scope.launch {
            app.liveNavigation.liveState.collectLatest { state ->
                updateNotification(state, app.liveNavigation.locationHealth.value)
            }
        }
        healthObserverJob = scope.launch {
            app.liveNavigation.locationHealth.collectLatest { health ->
                if (health == LocationHealth.PERMISSION_DENIED ||
                    health == LocationHealth.LOCATION_OFF
                ) {
                    updateNotification(app.liveNavigation.liveState.value, health)
                }
            }
        }
    }

    private fun registerUpdates() {
        if (updatesRegistered) return
        val hasFine = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return

        val manager = getSystemService(LOCATION_SERVICE) as LocationManager
        var registered = false
        for (provider in listOf(
            LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER
        )) {
            val enabled = runCatching {
                manager.isProviderEnabled(provider)
            }.getOrDefault(false)
            if (!enabled) continue
            val ok = try {
                manager.requestLocationUpdates(
                    provider, MIN_TIME_MS, MIN_DISTANCE_M,
                    listener, Looper.getMainLooper()
                )
                true
            } catch (_: SecurityException) {
                false
            } catch (_: IllegalArgumentException) {
                false
            }
            registered = registered || ok
        }
        updatesRegistered = registered
        if (!registered) {
            app.liveNavigation.setLocationHealth(LocationHealth.LOCATION_OFF)
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val power = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = power.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK, "WristRoute:LiveNavigation"
        ).apply {
            setReferenceCounted(false)
            // Bounded to 4 hours so the OS always cleans it up if anything
            // prevents onDestroy from firing.
            acquire(MAX_WAKELOCK_MS)
        }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

    private fun anyProviderEnabled(): Boolean {
        val manager = getSystemService(LOCATION_SERVICE) as LocationManager
        return listOf(
            LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER
        ).any { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
    }

    private fun ensureChannel() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.channel_live_nav_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.channel_live_nav_description)
                    setShowBadge(false)
                }
            )
        }
    }

    private fun updateNotification(state: LiveNavState?, health: LocationHealth) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        runCatching {
            manager.notify(NOTIFICATION_ID, buildNotification(state, health))
        }
    }

    private fun notifyProblem(health: LocationHealth) {
        ensureChannel()
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        runCatching {
            manager.notify(PROBLEM_NOTIFICATION_ID, buildNotification(null, health))
        }
    }

    private fun buildNotification(
        state: LiveNavState?,
        health: LocationHealth
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, LiveNavigationService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val (title, text) = when {
            health == LocationHealth.PERMISSION_DENIED ->
                getString(R.string.live_nav_permission_title) to
                    getString(R.string.live_nav_permission_text)
            health == LocationHealth.LOCATION_OFF ->
                getString(R.string.live_nav_location_off_title) to
                    getString(R.string.live_nav_location_off_text)
            state == null ->
                getString(R.string.live_nav_waiting_title) to
                    getString(R.string.live_nav_waiting_text)
            state.phase == NavPhase.ARRIVED ->
                getString(R.string.live_nav_arrived_title) to
                    getString(R.string.live_nav_arrived_text)
            else -> {
                val maneuver = state.nextManeuver
                val distance = state.distanceToNextManeuverMeters
                    ?.let { formatDistance(it) } ?: formatDistance(state.remainingMeters)
                val direction = maneuver?.direction ?: TurnDirection.STRAIGHT
                val etaMinutes = (state.remainingSeconds / 60.0).toInt()
                "WristRoute · $distance · ${directionLabel(direction)}" to
                    listOfNotNull(
                        maneuver?.streetName?.takeIf { it.isNotEmpty() },
                        "$etaMinutes mnt · ${formatDistance(state.remainingMeters)}"
                    ).joinToString(" · ")
            }
        }
        val isProblem = health == LocationHealth.PERMISSION_DENIED ||
            health == LocationHealth.LOCATION_OFF
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nav_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .setOngoing(!isProblem)
            .setAutoCancel(isProblem)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        if (!isProblem) {
            builder.addAction(0, getString(R.string.live_nav_stop), stopIntent)
        }
        return builder.build()
    }

    private fun directionLabel(direction: TurnDirection): String = when (direction) {
        TurnDirection.LEFT -> "Kiri"
        TurnDirection.RIGHT -> "Kanan"
        TurnDirection.SLIGHT_LEFT -> "Sedikit kiri"
        TurnDirection.SLIGHT_RIGHT -> "Sedikit kanan"
        TurnDirection.SHARP_LEFT -> "Tajam kiri"
        TurnDirection.SHARP_RIGHT -> "Tajam kanan"
        TurnDirection.KEEP_LEFT -> "Tetap kiri"
        TurnDirection.KEEP_RIGHT -> "Tetap kanan"
        TurnDirection.U_TURN_LEFT, TurnDirection.U_TURN_RIGHT -> "Putar balik"
        TurnDirection.ROUNDABOUT -> "Bundaran"
        TurnDirection.MERGE -> "Gabung"
        TurnDirection.ARRIVE -> "Tiba"
        else -> "Lurus"
    }

    private fun formatDistance(meters: Double): String =
        if (meters >= 1000.0) {
            String.format(Locale.forLanguageTag("id-ID"), "%.1f km", meters / 1000.0)
        } else {
            "${meters.toInt()} m"
        }

    companion object {
        private const val CHANNEL_ID = "wristroute_live_nav"
        private const val NOTIFICATION_ID = 4201
        private const val PROBLEM_NOTIFICATION_ID = 4202
        private const val MIN_TIME_MS = 1_000L
        private const val MIN_DISTANCE_M = 5f
        private const val MAX_WAKELOCK_MS = 4 * 60 * 60 * 1000L
        const val ACTION_STOP = "com.awd.wristroute.action.STOP_LIVE_NAV"

        fun start(context: Context) {
            val intent = Intent(context, LiveNavigationService::class.java)
            runCatching {
                context.startForegroundService(intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, LiveNavigationService::class.java)
                        .setAction(ACTION_STOP)
                )
            }
        }
    }
}
