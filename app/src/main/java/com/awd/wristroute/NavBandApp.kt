package com.awd.wristroute

import android.app.Application
import com.awd.wristroute.data.NavigationStateStore
import com.awd.wristroute.data.SettingsRepository
import com.awd.wristroute.model.WatchBrand
import com.awd.wristroute.nav.LiveNavigationController
import com.awd.wristroute.nav.NavEnvelope
import com.awd.wristroute.service.BandNotificationPublisher
import com.awd.wristroute.watch.CompositeWatchBridge
import com.awd.wristroute.watch.HarmonyOsWearEngineBridge
import com.awd.wristroute.watch.WearEngineBridge
import com.awd.wristroute.watch.WearEngineConfig
import com.awd.wristroute.watch.WearOsDataLayerBridge
import com.awd.wristroute.watch.WatchTransportId
import com.awd.wristroute.watch.WatchTransportPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NavBandApp : Application() {
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var stateStore: NavigationStateStore
        private set
    lateinit var notificationPublisher: BandNotificationPublisher
        private set
    lateinit var wearEngineBridge: WearEngineBridge
        private set
    lateinit var liveNavigation: LiveNavigationController
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** Live mirror of settings.watchBrand; drives the composite switch. */
    @Volatile
    private var currentBrand: WatchBrand = WatchBrand.HUAWEI

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        stateStore = NavigationStateStore()
        notificationPublisher = BandNotificationPublisher(this)

        // Fan-out over both watch transports; WatchTransportPolicy picks the
        // active one(s) from the brand setting. The HarmonyOS transport
        // degrades honestly (false + NotConfigured/Error) until Wear Engine
        // approval, the HMS SDK, and the watch fingerprint are in place.
        val composite = CompositeWatchBridge(
            transports = listOf(
                WatchTransportId.WEAR_OS to WearOsDataLayerBridge(this),
                WatchTransportId.HARMONY_OS to HarmonyOsWearEngineBridge(
                    context = this,
                    config = WearEngineConfig(
                        peerPackage = "com.awd.wristroute.watch",
                        peerFingerprint = BuildConfig.WEAR_PEER_FINGERPRINT
                    )
                )
            ),
            enabledTransports = { WatchTransportPolicy.enabledTransports(currentBrand) }
        )
        wearEngineBridge = composite

        appScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                if (settings.watchBrand != currentBrand) {
                    currentBrand = settings.watchBrand
                    composite.refreshStatus()
                }
            }
        }

        // Watch -> phone handshake: answer `hello` with a `hello_ack`
        // envelope so the watch can mark the phone connected. Other
        // incoming commands are observed here for future handling.
        appScope.launch {
            composite.incoming.collect { raw ->
                if (raw.contains("\"hello\"")) {
                    composite.sendEnvelope(
                        NavEnvelope.wrap(
                            type = "hello_ack",
                            seq = 0,
                            session = "handshake",
                            timestampMillis = System.currentTimeMillis(),
                            payloadJson = "{\"app\":\"com.awd.wristroute\"}"
                        )
                    )
                }
            }
        }

        liveNavigation = LiveNavigationController(
            context = this,
            bridge = wearEngineBridge,
            onInstruction = { instruction -> stateStore.setActiveInstruction(instruction) }
        )
    }
}
