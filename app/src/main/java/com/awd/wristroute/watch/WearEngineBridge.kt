package com.awd.wristroute.watch

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Live direct P2P sender for Wear OS watches via Google Play Services Wearable Data Layer.
 *
 * Works out of the box when both the phone APK and the `:wear` APK share the same
 * `applicationId` (`com.awd.wristroute`) and signing certificate.
 */
class WearOsDataLayerBridge(
    private val context: Context
) : WearEngineBridge {

    companion object {
        const val PATH_STATE = "/wristroute/state"
        const val PATH_MAP = "/wristroute/map"
        const val PATH_ROUTE = "/wristroute/route"
        const val PATH_TELEMETRY = "/wristroute/telemetry"
    }

    private val _status = MutableStateFlow<WatchBridgeStatus>(WatchBridgeStatus.NotConfigured)
    override val status: StateFlow<WatchBridgeStatus> = _status.asStateFlow()

    private val _lastPacketJson = MutableStateFlow<String?>(null)
    override val lastPacketJson: StateFlow<String?> = _lastPacketJson.asStateFlow()

    private val _lastMapSizeBytes = MutableStateFlow(0)
    override val lastMapSizeBytes: StateFlow<Int> = _lastMapSizeBytes.asStateFlow()

    override suspend fun sendState(payload: WatchNavPayload): Boolean {
        val json = PayloadGuard.fitNavState(payload).toJson()
        _lastPacketJson.value = json
        return sendBytes(PATH_STATE, json.toByteArray(Charsets.UTF_8))
    }

    override suspend fun sendEnvelope(envelopeJson: String): Boolean {
        val fitted = PayloadGuard.fitJsonMessage(envelopeJson)
        if (!PayloadGuard.fitsMessage(fitted)) return false
        return sendBytes(PATH_TELEMETRY, fitted.toByteArray(Charsets.UTF_8))
    }

    override suspend fun sendMapSnapshot(pngBytes: ByteArray): Boolean {
        _lastMapSizeBytes.value = pngBytes.size
        return sendBytes(PATH_MAP, pngBytes)
    }

    override suspend fun sendRouteData(jsonBytes: ByteArray): Boolean {
        return sendBytes(PATH_ROUTE, jsonBytes)
    }

    private suspend fun sendBytes(path: String, bytes: ByteArray): Boolean {
        return runCatching {
            val nodeClient = Wearable.getNodeClient(context)
            val messageClient = Wearable.getMessageClient(context)
            val nodes = nodeClient.connectedNodes.awaitTask()
            if (nodes.isEmpty()) {
                _status.value = WatchBridgeStatus.NotConfigured
                return false
            }
            var sentAny = false
            for (node in nodes) {
                messageClient.sendMessage(node.id, path, bytes).awaitTask()
                sentAny = true
                _status.value = WatchBridgeStatus.Ready(node.displayName)
            }
            sentAny
        }.getOrElse { err ->
            _status.value = WatchBridgeStatus.Error(err.message ?: "Wear OS unavailable")
            false
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWithException(exc)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }
}

