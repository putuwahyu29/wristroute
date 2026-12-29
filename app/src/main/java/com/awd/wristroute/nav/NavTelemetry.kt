package com.awd.wristroute.nav

import com.awd.wristroute.model.TurnDirection
import java.util.Locale

/**
 * Versioned protocol envelope from roadmap chapter 5:
 * `{v, type, seq, ts, session, payload}`. Telemetry payloads stay well
 * under the 1 KB Wear Engine message limit; the legacy flat `nav_state`
 * shape keeps flowing to existing watch apps until they learn the envelope.
 */
object NavEnvelope {
    const val PROTOCOL_VERSION = 1

    fun wrap(type: String, seq: Long, session: String, timestampMillis: Long, payloadJson: String): String =
        buildString {
            append("{\"v\":").append(PROTOCOL_VERSION)
            append(",\"type\":").append(jsonString(type))
            append(",\"seq\":").append(seq)
            append(",\"ts\":").append(timestampMillis)
            append(",\"session\":").append(jsonString(session))
            append(",\"payload\":").append(payloadJson)
            append('}')
        }

    fun jsonString(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch < ' ') append(String.format(Locale.US, "\\u%04x", ch.code)) else append(ch)
            }
        }
        append('"')
    }
}

/** Builds the `telemetry` payload JSON for one live state. */
object NavTelemetry {
    fun payloadJson(state: LiveNavState): String {
        val maneuver = state.nextManeuver
        val direction = when {
            state.phase == NavPhase.ARRIVED -> TurnDirection.ARRIVE
            maneuver != null -> maneuver.direction
            else -> TurnDirection.STRAIGHT
        }
        return buildString {
            append('{')
            append("\"maneuver\":").append(NavEnvelope.jsonString(direction.name))
            append(",\"phase\":").append(NavEnvelope.jsonString(state.phase.name.lowercase()))
            append(",\"distToTurnM\":").append(state.distanceToNextManeuverMeters?.toInt() ?: -1)
            append(",\"street\":").append(NavEnvelope.jsonString(maneuver?.streetName.orEmpty()))
            append(",\"etaMin\":").append((state.remainingSeconds / 60.0).toInt())
            append(",\"remainM\":").append(state.remainingMeters.toInt())
            append(",\"speedKmh\":").append(state.speedKmh)
            append(",\"offRouteM\":").append(state.distanceFromRouteMeters.toInt())
            append(",\"stale\":false")
            append('}')
        }
    }

    fun envelopeJson(state: LiveNavState, seq: Long, session: String): String =
        NavEnvelope.wrap("telemetry", seq, session, state.timestampMillis, payloadJson(state))
}
