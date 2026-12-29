package com.awd.wristroute.service

import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.NavigationInstruction
import com.awd.wristroute.model.TurnDirection

sealed class GateDecision {
    data class Forward(val reason: String, val doubleBuzz: Boolean = false) : GateDecision()
    data class SkipDuplicate(val reason: String) : GateDecision()
    data class SkipDebounce(val reason: String) : GateDecision()
    data object SkipDisabled : GateDecision()
}

/**
 * Smart deduplication & throttling gate so smartbands vibrate on meaningful
 * turn/street/threshold updates without flooding on every single meter tick.
 */
class ForwardingGate {

    private var lastForwardedKey: String? = null
    private var lastDirection: TurnDirection? = null
    private var lastStreet: String? = null
    private var lastDistanceMeters: Int? = null
    private var lastThresholdBucket: Int? = null
    private var lastForwardedAtMillis: Long = 0L

    private val distanceThresholds = listOf(1000, 500, 300, 200, 100, 50, 20)
    private val ecoThresholds = listOf(300, 100, 50)

    fun evaluate(
        instruction: NavigationInstruction,
        renderedTitle: String,
        renderedBody: String,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): GateDecision {
        if (!settings.forwardingEnabled) {
            return GateDecision.SkipDisabled
        }

        val contentKey = "$renderedTitle|$renderedBody"
        if (contentKey == lastForwardedKey) {
            return GateDecision.SkipDuplicate("Sama persis dengan notifikasi terakhir")
        }

        val isFirst = lastForwardedKey == null
        val directionChanged = instruction.direction != lastDirection
        val streetChanged = !instruction.streetName.isNullOrBlank() &&
            !instruction.streetName.equals(lastStreet, ignoreCase = true)

        val activeThresholds = if (settings.ecoMode) ecoThresholds else distanceThresholds
        val currentBucket = instruction.distanceMeters?.let { meters ->
            activeThresholds.firstOrNull { meters <= it && (lastDistanceMeters == null || lastDistanceMeters!! > it) }
                ?: currentBucketOf(meters)
        }
        val crossedThreshold = settings.distanceThresholdsEnabled &&
            instruction.distanceMeters != null &&
            lastDistanceMeters != null &&
            activeThresholds.any { threshold ->
                lastDistanceMeters!! > threshold && instruction.distanceMeters <= threshold
            }

        val elapsedMillis = nowMillis - lastForwardedAtMillis
        val minIntervalMillis = settings.minUpdateIntervalSeconds.coerceIn(1, 60) * 1000L

        val shouldDoubleBuzz = settings.doubleVibrateNearTurn && (
            (instruction.direction == TurnDirection.ARRIVE && (isFirst || directionChanged)) ||
                (instruction.distanceMeters != null &&
                    instruction.distanceMeters <= 100 &&
                    (lastDistanceMeters == null ||
                        lastDistanceMeters!! > 100 ||
                        (lastDistanceMeters!! > 50 && instruction.distanceMeters <= 50) ||
                        directionChanged))
            )

        val decision = when {
            isFirst -> GateDecision.Forward("Instruksi pertama terdeteksi", doubleBuzz = shouldDoubleBuzz)
            directionChanged -> GateDecision.Forward("Arah berubah (${lastDirection?.name} → ${instruction.direction.name})", doubleBuzz = shouldDoubleBuzz)
            streetChanged -> GateDecision.Forward("Jalan berubah", doubleBuzz = shouldDoubleBuzz)
            crossedThreshold -> GateDecision.Forward("Memasuki ambang jarak ${instruction.distanceText ?: "${instruction.distanceMeters} m"}", doubleBuzz = shouldDoubleBuzz)
            !settings.ecoMode && elapsedMillis >= minIntervalMillis -> GateDecision.Forward("Pembaruan berkala (${elapsedMillis / 1000} dtk)", doubleBuzz = shouldDoubleBuzz)
            else -> GateDecision.SkipDebounce(
                if (settings.ecoMode) "Mode hemat aktif" else "Tunggu ${(minIntervalMillis - elapsedMillis + 999) / 1000} dtk lagi"
            )
        }

        if (decision is GateDecision.Forward) {
            lastForwardedKey = contentKey
            lastDirection = instruction.direction
            lastStreet = instruction.streetName
            lastDistanceMeters = instruction.distanceMeters
            lastThresholdBucket = currentBucket
            lastForwardedAtMillis = nowMillis
        }

        return decision
    }

    fun reset() {
        lastForwardedKey = null
        lastDirection = null
        lastStreet = null
        lastDistanceMeters = null
        lastThresholdBucket = null
        lastForwardedAtMillis = 0L
    }

    private fun currentBucketOf(meters: Int): Int {
        return distanceThresholds.lastOrNull { meters <= it } ?: Int.MAX_VALUE
    }
}
