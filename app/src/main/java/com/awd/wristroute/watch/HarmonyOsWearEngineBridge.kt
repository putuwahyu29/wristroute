package com.awd.wristroute.watch

import android.content.Context
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Huawei Wear Engine transport for HarmonyOS lite wearables (Watch GT etc.).
 *
 * Real logic, honest degradation: until the Wear Engine application is
 * approved, the HMS SDK dependency is deliberately enabled, and the watch
 * app fingerprint is configured, every send returns `false` and [status]
 * explains exactly which prerequisite is missing. Nothing here crashes and
 * nothing pretends to be connected.
 *
 * Channel rules (official P2P limits): messages <= 1 KB (fitted by
 * [PayloadGuard]), files <= 4 MB. The route package (5-13 KB) and map
 * frames therefore always travel as files with fixed names the watch app
 * branches on: `offline_route.json` and `map_snapshot.png`.
 */
class HarmonyOsWearEngineBridge(
    private val context: Context,
    private val config: WearEngineConfig = WearEngineConfig(),
    private val transport: WearEngineTransport =
        ReflectiveWearEngineTransport(context, config)
) : WearEngineBridge {

    // Starts NotConfigured; the first send records the exact missing
    // prerequisite (fingerprint, SDK, permission, or watch) in status.
    private val _status =
        MutableStateFlow<WatchBridgeStatus>(WatchBridgeStatus.NotConfigured)
    override val status: StateFlow<WatchBridgeStatus> = _status.asStateFlow()

    private val _lastPacketJson = MutableStateFlow<String?>(null)
    override val lastPacketJson: StateFlow<String?> = _lastPacketJson.asStateFlow()

    private val _lastMapSizeBytes = MutableStateFlow(0)
    override val lastMapSizeBytes: StateFlow<Int> = _lastMapSizeBytes.asStateFlow()

    private val _incoming = MutableSharedFlow<String>(extraBufferCapacity = 16)
    override val incoming: SharedFlow<String> = _incoming.asSharedFlow()

    override suspend fun sendState(payload: WatchNavPayload): Boolean {
        val fitted = PayloadGuard.fitNavState(payload)
        val json = fitted.toJson()
        _lastPacketJson.value = json
        return sendMessage(json)
    }

    override suspend fun sendEnvelope(envelopeJson: String): Boolean {
        val fitted = PayloadGuard.fitJsonMessage(envelopeJson)
        if (!PayloadGuard.fitsMessage(fitted)) return false
        return sendMessage(fitted)
    }

    override suspend fun sendMapSnapshot(pngBytes: ByteArray): Boolean {
        _lastMapSizeBytes.value = pngBytes.size
        return sendFile(MAP_FILE_NAME, pngBytes)
    }

    override suspend fun sendRouteData(jsonBytes: ByteArray): Boolean =
        sendFile(ROUTE_FILE_NAME, jsonBytes)

    private suspend fun sendMessage(json: String): Boolean {
        if (!PayloadGuard.fitsMessage(json)) return false
        if (!ensureReady()) return false
        val sent = runCatching { transport.sendMessage(json) }.getOrDefault(false)
        if (!sent) {
            _status.value = WatchBridgeStatus.Error("Kirim pesan Wear Engine gagal")
        }
        return sent
    }

    private suspend fun sendFile(name: String, bytes: ByteArray): Boolean {
        if (!PayloadGuard.fitsFile(bytes.size)) {
            _status.value = WatchBridgeStatus.Error(
                "Berkas $name ${bytes.size} byte melebihi batas file P2P 4 MB"
            )
            return false
        }
        if (!ensureReady()) return false
        val file = runCatching {
            val dir = File(context.cacheDir, "wearengine").apply { mkdirs() }
            File(dir, name).apply { writeBytes(bytes) }
        }.getOrNull() ?: return false
        val sent = runCatching { transport.sendFile(file) }.getOrDefault(false)
        if (!sent) {
            _status.value = WatchBridgeStatus.Error("Kirim berkas $name Wear Engine gagal")
        }
        return sent
    }

    /**
     * Checks prerequisites in order and records the first missing one in
     * [status]: fingerprint -> SDK presence -> auth/device/ping.
     */
    private suspend fun ensureReady(): Boolean {
        if (config.peerFingerprint.isBlank()) {
            _status.value = WatchBridgeStatus.NotConfigured
            return false
        }
        if (!transport.isSdkPresent()) {
            _status.value = WatchBridgeStatus.NotConfigured
            return false
        }
        val result = runCatching { transport.ensureReady() }
            .getOrElse { WearTransportResult(false, it.message ?: "Wear Engine error") }
        if (!result.ready) {
            _status.value = WatchBridgeStatus.Error(result.message)
            return false
        }
        _status.value = WatchBridgeStatus.Ready(result.message)
        // Receive channel only exists once the P2P client is prepared.
        transport.registerReceiver { text -> _incoming.tryEmit(text) }
        return true
    }

    companion object {
        const val ROUTE_FILE_NAME = "offline_route.json"
        const val MAP_FILE_NAME = "map_snapshot.png"
    }
}
