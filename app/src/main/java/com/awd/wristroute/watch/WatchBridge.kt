package com.awd.wristroute.watch

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed class WatchBridgeStatus {
    data object NotConfigured : WatchBridgeStatus()
    data class Ready(val deviceName: String) : WatchBridgeStatus()
    data class Error(val message: String) : WatchBridgeStatus()
}

/**
 * One phone -> watch transport (Wear OS Data Layer, Huawei Wear Engine, ...).
 *
 * Implementations must never throw across this interface: a missing SDK,
 * missing permission, or absent watch is reported through [status] plus a
 * `false` return, so navigation and the notification path keep running.
 */
interface WearEngineBridge {
    val status: StateFlow<WatchBridgeStatus>
    val lastPacketJson: StateFlow<String?>
    val lastMapSizeBytes: StateFlow<Int>

    /**
     * Raw JSON messages received from the watch (e.g. `hello`, `command`
     * envelopes). Transports without a receive channel keep the default
     * empty flow.
     */
    val incoming: SharedFlow<String>
        get() = EmptyIncoming.flow

    /** Legacy flat `nav_state` payload (kept for current watch apps). */
    suspend fun sendState(payload: WatchNavPayload): Boolean

    /**
     * Versioned telemetry envelope `{v,type,seq,ts,session,payload}`
     * (see NavTelemetry). Sent alongside [sendState]; readers accept both.
     * Default: transport does not carry envelopes yet.
     */
    suspend fun sendEnvelope(envelopeJson: String): Boolean = false

    suspend fun sendMapSnapshot(pngBytes: ByteArray): Boolean
    suspend fun sendRouteData(jsonBytes: ByteArray): Boolean

    private object EmptyIncoming {
        val flow: SharedFlow<String> = MutableSharedFlow<String>().asSharedFlow()
    }
}

/** Identifies a transport inside [CompositeWatchBridge]. */
enum class WatchTransportId {
    WEAR_OS,
    HARMONY_OS
}
