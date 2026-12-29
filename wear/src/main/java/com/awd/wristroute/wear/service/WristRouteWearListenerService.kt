package com.awd.wristroute.wear.service

import android.content.Context
import android.graphics.BitmapFactory
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.awd.wristroute.wear.data.WearDataStore
import com.awd.wristroute.wear.data.WearNavState

class WristRouteWearListenerService : WearableListenerService() {

    companion object {
        const val PATH_STATE = "/wristroute/state"
        const val PATH_MAP = "/wristroute/map"
        const val PATH_ROUTE = "/wristroute/route"
        const val PATH_TELEMETRY = "/wristroute/telemetry"
    }

    override fun onMessageReceived(event: MessageEvent) {
        when (event.path) {
            PATH_STATE, PATH_TELEMETRY -> {
                val json = String(event.data, Charsets.UTF_8)
                val parsed = WearNavState.fromJson(json) ?: return
                val (state, shouldVibrate) = parsed
                WearDataStore.updateState(state)
                if (shouldVibrate) {
                    if (state.doubleVibrate) pulseDouble() else pulseShort()
                }
            }
            PATH_MAP -> {
                val bytes = event.data
                if (bytes.isNotEmpty()) {
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bitmap != null) {
                        WearDataStore.updateMap(bitmap)
                    }
                }
            }
            PATH_ROUTE -> {
                val json = String(event.data, Charsets.UTF_8)
                WearDataStore.updateRouteFromJson(json)
            }
        }
    }

    private fun vibrator(): Vibrator {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private fun pulseShort() {
        val v = vibrator()
        if (v.hasVibrator()) {
            v.vibrate(VibrationEffect.createOneShot(85L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun pulseDouble() {
        val v = vibrator()
        if (v.hasVibrator()) {
            v.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 95L, 90L, 145L), -1))
        }
    }
}
