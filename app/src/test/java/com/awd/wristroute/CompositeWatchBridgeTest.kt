package com.awd.wristroute

import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.model.WatchBrand
import com.awd.wristroute.watch.CompositeWatchBridge
import com.awd.wristroute.watch.PayloadGuard
import com.awd.wristroute.watch.WatchAppMode
import com.awd.wristroute.watch.WatchBridgeStatus
import com.awd.wristroute.watch.WatchNavPayload
import com.awd.wristroute.watch.WatchNavSource
import com.awd.wristroute.watch.WatchTransportId
import com.awd.wristroute.watch.WatchTransportPolicy
import com.awd.wristroute.watch.WearEngineBridge
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompositeWatchBridgeTest {

    private class FakeBridge(
        var sendResult: Boolean = true
    ) : WearEngineBridge {
        val statusFlow = MutableStateFlow<WatchBridgeStatus>(
            WatchBridgeStatus.NotConfigured
        )
        override val status: StateFlow<WatchBridgeStatus> = statusFlow.asStateFlow()
        override val lastPacketJson: StateFlow<String?> =
            MutableStateFlow<String?>(null).asStateFlow()
        override val lastMapSizeBytes: StateFlow<Int> =
            MutableStateFlow(0).asStateFlow()

        val incomingFlow = MutableSharedFlow<String>(extraBufferCapacity = 4)
        override val incoming: SharedFlow<String> = incomingFlow.asSharedFlow()

        var states = 0
        var envelopes = 0
        var maps = 0
        var routes = 0
        var lastStateJson: String? = null

        override suspend fun sendState(payload: WatchNavPayload): Boolean {
            states++
            lastStateJson = payload.toJson()
            return sendResult
        }

        override suspend fun sendEnvelope(envelopeJson: String): Boolean {
            envelopes++
            return sendResult
        }

        override suspend fun sendMapSnapshot(pngBytes: ByteArray): Boolean {
            maps++
            return sendResult
        }

        override suspend fun sendRouteData(jsonBytes: ByteArray): Boolean {
            routes++
            return sendResult
        }
    }

    private fun payload(street: String = "Jl. Sudirman") = WatchNavPayload(
        source = WatchNavSource.WRISTROUTE_MAP,
        mode = WatchAppMode.HUD,
        direction = TurnDirection.LEFT,
        distanceText = "200 m",
        streetName = street,
        etaText = "12 mnt",
        timestampMillis = 1_700_000_000_000L
    )

    @Test
    fun brandPolicySelectsTransports() {
        assertEquals(
            setOf(WatchTransportId.HARMONY_OS),
            WatchTransportPolicy.enabledTransports(WatchBrand.HUAWEI)
        )
        assertEquals(
            setOf(WatchTransportId.WEAR_OS),
            WatchTransportPolicy.enabledTransports(WatchBrand.WEAR_OS)
        )
        assertEquals(
            setOf(WatchTransportId.WEAR_OS),
            WatchTransportPolicy.enabledTransports(WatchBrand.SAMSUNG)
        )
        assertTrue(
            WatchTransportPolicy.enabledTransports(WatchBrand.XIAOMI).isEmpty()
        )
        assertEquals(
            setOf(WatchTransportId.WEAR_OS, WatchTransportId.HARMONY_OS),
            WatchTransportPolicy.enabledTransports(WatchBrand.OTHER)
        )
    }

    @Test
    fun fanOutOnlyToEnabledTransports() = runBlocking {
        val wearOs = FakeBridge()
        val harmony = FakeBridge()
        var brand = WatchBrand.HUAWEI
        val composite = CompositeWatchBridge(
            transports = listOf(
                WatchTransportId.WEAR_OS to wearOs,
                WatchTransportId.HARMONY_OS to harmony
            ),
            enabledTransports = { WatchTransportPolicy.enabledTransports(brand) }
        )

        assertTrue(composite.sendState(payload()))
        assertEquals(0, wearOs.states)
        assertEquals(1, harmony.states)

        brand = WatchBrand.WEAR_OS
        assertTrue(composite.sendState(payload()))
        assertEquals(1, wearOs.states)
        assertEquals(1, harmony.states)

        brand = WatchBrand.XIAOMI
        assertFalse(composite.sendState(payload()))
        assertEquals(1, wearOs.states)
        assertEquals(1, harmony.states)
    }

    @Test
    fun degradedTransportReturnsFalseWithoutCrashing() = runBlocking {
        val harmony = FakeBridge(sendResult = false)
        val composite = CompositeWatchBridge(
            transports = listOf(WatchTransportId.HARMONY_OS to harmony),
            enabledTransports = { setOf(WatchTransportId.HARMONY_OS) }
        )
        assertFalse(composite.sendState(payload()))
        assertFalse(composite.sendEnvelope("{\"v\":1}"))
        assertFalse(composite.sendMapSnapshot(ByteArray(1024)))
        assertFalse(composite.sendRouteData(ByteArray(4096)))
    }

    @Test
    fun oversizedFilesAreRejectedBeforeTransport() = runBlocking {
        val harmony = FakeBridge()
        val composite = CompositeWatchBridge(
            transports = listOf(WatchTransportId.HARMONY_OS to harmony),
            enabledTransports = { setOf(WatchTransportId.HARMONY_OS) }
        )
        assertFalse(
            composite.sendRouteData(ByteArray(PayloadGuard.MAX_FILE_BYTES + 1))
        )
        assertEquals(0, harmony.routes)
    }

    @Test
    fun stateIsFittedToOneKilobyteBeforeFanOut() = runBlocking {
        val harmony = FakeBridge()
        val composite = CompositeWatchBridge(
            transports = listOf(WatchTransportId.HARMONY_OS to harmony),
            enabledTransports = { setOf(WatchTransportId.HARMONY_OS) }
        )
        assertTrue(composite.sendState(payload(street = "Jalan ".repeat(400))))
        val sent = harmony.lastStateJson.orEmpty()
        assertTrue(sent.toByteArray(Charsets.UTF_8).size <= 1024)
        assertEquals(sent, composite.lastPacketJson.value)
    }

    @Test
    fun statusAggregationPrefersReadyThenError() = runBlocking {
        val wearOs = FakeBridge()
        val harmony = FakeBridge()
        val composite = CompositeWatchBridge(
            transports = listOf(
                WatchTransportId.WEAR_OS to wearOs,
                WatchTransportId.HARMONY_OS to harmony
            ),
            enabledTransports = {
                setOf(WatchTransportId.WEAR_OS, WatchTransportId.HARMONY_OS)
            }
        )
        assertEquals(WatchBridgeStatus.NotConfigured, composite.status.value)

        harmony.statusFlow.value = WatchBridgeStatus.Error("izin belum ada")
        composite.refreshStatus()
        assertTrue(composite.status.value is WatchBridgeStatus.Error)

        wearOs.statusFlow.value = WatchBridgeStatus.Ready("Pixel Watch")
        composite.refreshStatus()
        assertEquals(
            WatchBridgeStatus.Ready("Pixel Watch"), composite.status.value
        )
    }

    @Test
    fun incomingMessagesAreForwarded() = runBlocking {
        val harmony = FakeBridge()
        val composite = CompositeWatchBridge(
            transports = listOf(WatchTransportId.HARMONY_OS to harmony),
            enabledTransports = { setOf(WatchTransportId.HARMONY_OS) }
        )
        val received = launch {
            val first = withTimeout(2_000) { composite.incoming.first() }
            assertEquals("{\"type\":\"hello\"}", first)
        }
        // Let the composite collector subscribe before emitting.
        delay(100)
        harmony.incomingFlow.emit("{\"type\":\"hello\"}")
        received.join()
    }
}
