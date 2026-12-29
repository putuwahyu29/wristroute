package com.awd.wristroute.service

import android.app.Notification
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import com.awd.wristroute.NavBandApp
import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.parser.ManeuverIconClassifier
import com.awd.wristroute.parser.MapsNotificationParser
import com.awd.wristroute.parser.TurnArrowRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MapsNotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val forwardingGate = ForwardingGate()

    @Volatile
    private var latestSettings: AppSettings = AppSettings()

    override fun onCreate() {
        super.onCreate()
        val app = application as NavBandApp
        serviceScope.launch {
            app.settingsRepository.settingsFlow.collectLatest { settings ->
                latestSettings = settings
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val app = application as NavBandApp
        app.stateStore.setListenerConnected(true)

        runCatching {
            activeNotifications?.firstOrNull {
                it.packageName == MapsNotificationParser.GOOGLE_MAPS_PACKAGE
            }?.let { sbn ->
                processMapsNotification(sbn)
            }
        }
    }

    override fun onListenerDisconnected() {
        val app = application as NavBandApp
        app.stateStore.setListenerConnected(false)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName != MapsNotificationParser.GOOGLE_MAPS_PACKAGE) return
        processMapsNotification(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName != MapsNotificationParser.GOOGLE_MAPS_PACKAGE) return

        if (sbn.isOngoing || sbn.notification.flags and Notification.FLAG_ONGOING_EVENT != 0) {
            forwardingGate.reset()
            val app = application as NavBandApp
            app.stateStore.setActiveInstruction(null)
            if (latestSettings.autoClearOnStop) {
                app.notificationPublisher.clearActive()
            }
        }
    }

    override fun onDestroy() {
        val app = application as NavBandApp
        app.stateStore.setListenerConnected(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun processMapsNotification(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        val extras = notification.extras

        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: extras?.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
            ?: extras?.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()
            ?: extras?.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString()

        val remoteLines = if (title.isNullOrBlank() || (text.isNullOrBlank() && bigText.isNullOrBlank())) {
            extractRemoteViewsTexts(sbn.packageName, notification)
        } else {
            emptyList()
        }

        val combinedLower = buildString {
            title?.let { append(it).append('\n') }
            bigText?.let { append(it).append('\n') }
            text?.let { append(it).append('\n') }
            remoteLines.forEach { append(it).append('\n') }
        }.lowercase()

        val fallbackDistanceMeters = extractLiveUpdateRemainingMeters(extras)
        val fallbackDirection = if (!MapsNotificationParser.hasExplicitDirection(combinedLower)) {
            extractIconDirectionFallback(notification)
        } else {
            null
        }

        val isOngoing = sbn.isOngoing || (notification.flags and Notification.FLAG_ONGOING_EVENT != 0)

        val instruction = MapsNotificationParser.parse(
            title = title,
            text = text,
            bigText = bigText,
            subText = subText,
            extraLines = remoteLines,
            isOngoing = isOngoing,
            timestampMillis = sbn.postTime.takeIf { it > 0 } ?: System.currentTimeMillis(),
            fallbackDistanceMeters = fallbackDistanceMeters,
            fallbackDirection = fallbackDirection
        ) ?: return

        val app = application as NavBandApp
        val settings = latestSettings
        val formatted = TurnArrowRenderer.format(instruction, settings)

        app.stateStore.setActiveInstruction(instruction)

        val decision = forwardingGate.evaluate(
            instruction = instruction,
            renderedTitle = formatted.title,
            renderedBody = formatted.body,
            settings = settings
        )
        if (decision is GateDecision.Forward) {
            if (app.notificationPublisher.publish(formatted, settings, doubleBuzz = decision.doubleBuzz)) {
                app.stateStore.incrementForwarded()
            }
            serviceScope.launch {
                val payload = com.awd.wristroute.watch.WatchNavPayload(
                    source = com.awd.wristroute.watch.WatchNavSource.GOOGLE_MAPS,
                    mode = settings.watchAppMode,
                    direction = instruction.direction,
                    distanceText = instruction.distanceText.orEmpty(),
                    streetName = formatted.streetLine.orEmpty(),
                    etaText = instruction.etaText.orEmpty(),
                    shouldVibrate = true,
                    doubleVibrate = decision.doubleBuzz,
                    hasMapImage = settings.watchAppMode == com.awd.wristroute.watch.WatchAppMode.MAP
                )
                app.wearEngineBridge.sendState(payload)
            }
        }
    }

    /**
     * Reads remaining distance to the next turn from Android 16 ProgressStyle / Live Updates
     * extras (`progressSegments[0].length - progress`) when Google Maps omits distance text.
     */
    private fun extractLiveUpdateRemainingMeters(extras: Bundle?): Int? {
        if (extras == null) return null
        return runCatching {
            val progress = if (extras.containsKey("android.progress")) {
                extras.getInt("android.progress", -1)
            } else {
                -1
            }
            if (progress < 0) return null

            val rawSegments = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelableArrayList("android.progressSegments", android.os.Parcelable::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras.getParcelableArrayList<android.os.Parcelable>("android.progressSegments")
            } ?: return null

            val firstSeg = rawSegments.firstOrNull() ?: return null
            val segLength = when (firstSeg) {
                is Bundle -> firstSeg.getInt("length", -1)
                else -> (firstSeg.javaClass.methods.firstOrNull {
                    it.name == "getLength" && it.parameterCount == 0
                }?.invoke(firstSeg) as? Number)?.toInt() ?: -1
            }

            val remaining = segLength - progress
            if (remaining in 1..100_000) remaining else null
        }.getOrNull()
    }

    private fun extractIconDirectionFallback(
        notification: Notification
    ): TurnDirection? {
        return runCatching {
            val iconDrawable = notification.getLargeIcon()?.loadDrawable(this) ?: return@runCatching null
            ManeuverIconClassifier.classifyDrawable(iconDrawable)
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun extractRemoteViewsTexts(packageName: String, notification: Notification): List<String> {
        val views = listOfNotNull(notification.bigContentView, notification.contentView)
        if (views.isEmpty()) return emptyList()

        return runCatching {
            val remoteContext = createPackageContext(packageName, Context.CONTEXT_IGNORE_SECURITY)
            val collected = mutableListOf<String>()
            for (rv in views) {
                collectTextViews(remoteContext, rv, collected)
            }
            collected.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        }.getOrDefault(emptyList())
    }

    private fun collectTextViews(context: Context, remoteViews: RemoteViews, out: MutableList<String>) {
        runCatching {
            val container = FrameLayout(context)
            val root = remoteViews.apply(context, container)
            traverseView(root, out)
        }
    }

    private fun traverseView(view: View, out: MutableList<String>) {
        if (view is TextView && view.visibility == View.VISIBLE) {
            val text = view.text?.toString()?.trim()
            if (!text.isNullOrEmpty()) {
                out.add(text)
            }
        } else if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                traverseView(view.getChildAt(i), out)
            }
        }
    }
}
