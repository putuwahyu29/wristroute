package com.awd.wristroute.watch

import com.awd.wristroute.model.WatchBrand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Which transports are active for a watch brand. The notification path is
 * separate and always available; brands without a watch app get no P2P
 * transport at all. UNIVERSAL enables both so an unlisted watch still has a
 * chance to connect.
 */
object WatchTransportPolicy {
    fun enabledTransports(brand: WatchBrand): Set<WatchTransportId> = when (brand) {
        WatchBrand.HUAWEI -> setOf(WatchTransportId.HARMONY_OS)
        WatchBrand.WEAR_OS, WatchBrand.SAMSUNG -> setOf(WatchTransportId.WEAR_OS)
        WatchBrand.OTHER -> setOf(WatchTransportId.WEAR_OS, WatchTransportId.HARMONY_OS)
        WatchBrand.XIAOMI, WatchBrand.AMAZFIT, WatchBrand.GARMIN -> emptySet()
    }
}

/**
 * Fan-out bridge: every send goes to each currently enabled transport and
 * succeeds if any of them delivered. Enablement is read live through
 * [enabledTransports] (driven by `settings.watchBrand`), so switching brand
 * in Settings reroutes traffic without restarting the app.
 *
 * Status aggregation: Ready wins (first ready transport), then the first
 * Error, otherwise NotConfigured. Disabled transports never contribute.
 */
class CompositeWatchBridge(
    private val transports: List<Pair<WatchTransportId, WearEngineBridge>>,
    private val enabledTransports: () -> Set<WatchTransportId>,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) : WearEngineBridge {

    private val _status = MutableStateFlow<WatchBridgeStatus>(WatchBridgeStatus.NotConfigured)
    override val status: StateFlow<WatchBridgeStatus> = _status.asStateFlow()

    private val _lastPacketJson = MutableStateFlow<String?>(null)
    override val lastPacketJson: StateFlow<String?> = _lastPacketJson.asStateFlow()

    private val _lastMapSizeBytes = MutableStateFlow(0)
    override val lastMapSizeBytes: StateFlow<Int> = _lastMapSizeBytes.asStateFlow()

    private val _incoming = MutableSharedFlow<String>(extraBufferCapacity = 16)
    override val incoming: SharedFlow<String> = _incoming.asSharedFlow()

    init {
        transports.forEach { (_, bridge) ->
            scope.launch { bridge.status.collect { refreshStatus() } }
            scope.launch { bridge.incoming.collect { _incoming.tryEmit(it) } }
        }
        refreshStatus()
    }

    /** Recompute aggregated status (call after the brand setting changes). */
    fun refreshStatus() {
        val enabled = enabledTransports()
        val statuses = transports
            .filter { (id, _) -> id in enabled }
            .map { (_, bridge) -> bridge.status.value }
        _status.value = statuses.firstOrNull { it is WatchBridgeStatus.Ready }
            ?: statuses.firstOrNull { it is WatchBridgeStatus.Error }
            ?: WatchBridgeStatus.NotConfigured
    }

    override suspend fun sendState(payload: WatchNavPayload): Boolean {
        val fitted = PayloadGuard.fitNavState(payload)
        _lastPacketJson.value = fitted.toJson()
        return fanOut { it.sendState(fitted) }
    }

    override suspend fun sendEnvelope(envelopeJson: String): Boolean {
        val fitted = PayloadGuard.fitJsonMessage(envelopeJson)
        if (!PayloadGuard.fitsMessage(fitted)) return false
        return fanOut { it.sendEnvelope(fitted) }
    }

    override suspend fun sendMapSnapshot(pngBytes: ByteArray): Boolean {
        _lastMapSizeBytes.value = pngBytes.size
        if (!PayloadGuard.fitsFile(pngBytes.size)) return false
        return fanOut { it.sendMapSnapshot(pngBytes) }
    }

    override suspend fun sendRouteData(jsonBytes: ByteArray): Boolean {
        if (!PayloadGuard.fitsFile(jsonBytes.size)) return false
        return fanOut { it.sendRouteData(jsonBytes) }
    }

    private suspend fun fanOut(send: suspend (WearEngineBridge) -> Boolean): Boolean {
        val enabled = enabledTransports()
        var delivered = false
        for ((id, bridge) in transports) {
            if (id !in enabled) continue
            val ok = runCatching { send(bridge) }.getOrDefault(false)
            if (ok) delivered = true
        }
        refreshStatus()
        return delivered
    }
}
