package com.awd.wristroute.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.awd.wristroute.MainActivity
import com.awd.wristroute.R
import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.FormattedBandNotification
import java.util.concurrent.atomic.AtomicInteger

class BandNotificationPublisher(private val context: Context) {

    companion object {
        const val CHANNEL_ID_HIGH = "navband_turn_high"
        const val CHANNEL_ID_NORMAL = "navband_turn_normal"
        private const val BASE_NOTIFICATION_ID = 4100
        private const val ROTATION_SPAN = 100
        private const val DOUBLE_BUZZ_DELAY_MS = 800L
    }

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingSecondPulse: Runnable? = null

    private val rotationCounter = AtomicInteger(0)
    private var lastPostedId: Int? = null

    init {
        ensureChannels()
    }

    fun ensureChannels() {
        val highChannel = NotificationChannel(
            CHANNEL_ID_HIGH,
            context.getString(R.string.channel_nav_name) + " (Prioritas Tinggi)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_nav_description)
            enableVibration(false)
            setSound(null, null)
            setShowBadge(false)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }

        val normalChannel = NotificationChannel(
            CHANNEL_ID_NORMAL,
            context.getString(R.string.channel_nav_name) + " (Tenang)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_nav_description)
            enableVibration(false)
            setSound(null, null)
            setShowBadge(false)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }

        notificationManager.createNotificationChannel(highChannel)
        notificationManager.createNotificationChannel(normalChannel)
    }

    fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    /**
     * Publishes a non-ongoing notification tailored for companion watch apps.
     * Rotating the notification ID guarantees updates are re-pushed instead of
     * suppressed. When [doubleBuzz] is true (<=100m or arrival), posts a second
     * rotated alert after ~800ms so single-buzz smartbands vibrate twice.
     */
    fun publish(
        formatted: FormattedBandNotification,
        settings: AppSettings,
        doubleBuzz: Boolean = false
    ): Boolean {
        cancelPendingPulse()
        val posted = postOnce(formatted, settings)
        if (posted && doubleBuzz && settings.rotateNotificationId) {
            val pulse = Runnable {
                pendingSecondPulse = null
                if (canPostNotifications()) {
                    postOnce(formatted, settings)
                }
            }
            pendingSecondPulse = pulse
            mainHandler.postDelayed(pulse, DOUBLE_BUZZ_DELAY_MS)
        }
        return posted
    }

    private fun postOnce(formatted: FormattedBandNotification, settings: AppSettings): Boolean {
        if (!canPostNotifications()) return false
        ensureChannels()

        val channelId = if (settings.highPriorityAlert) CHANNEL_ID_HIGH else CHANNEL_ID_NORMAL

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val previousId = lastPostedId
        val nextId = if (settings.rotateNotificationId) {
            BASE_NOTIFICATION_ID + (rotationCounter.incrementAndGet() % ROTATION_SPAN)
        } else {
            BASE_NOTIFICATION_ID
        }

        if (previousId != null && previousId != nextId) {
            notificationManager.cancel(previousId)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_nav_notification)
            .setContentTitle(formatted.title)
            .setContentText(formatted.body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(formatted.title)
                    .bigText(formatted.body)
            )
            .setPriority(
                if (settings.highPriorityAlert) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            // CATEGORY_MESSAGE forwards reliably through wearable companion apps
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            // Crucial: companion apps ignore ongoing/persistent notifications
            .setOngoing(false)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setGroupSummary(false)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(nextId, notification)
        lastPostedId = nextId
        return true
    }

    fun clearActive() {
        cancelPendingPulse()
        val currentId = lastPostedId
        if (currentId != null) {
            notificationManager.cancel(currentId)
            lastPostedId = null
        }
    }

    private fun cancelPendingPulse() {
        pendingSecondPulse?.let { mainHandler.removeCallbacks(it) }
        pendingSecondPulse = null
    }
}
