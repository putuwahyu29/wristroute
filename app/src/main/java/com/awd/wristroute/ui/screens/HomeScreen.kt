package com.awd.wristroute.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.awd.wristroute.gpx.GpxRoute
import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.NavigationInstruction
import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.ui.components.BandPreviewCard
import com.awd.wristroute.ui.components.ForwardingHeroCard
import com.awd.wristroute.ui.components.PermissionChecklistCard
import com.awd.wristroute.ui.components.WatchDeviceSelectorCard
import com.awd.wristroute.ui.components.WatchGtPreviewCard
import com.awd.wristroute.ui.i18n.AppStrings
import com.awd.wristroute.watch.WatchAppMode
import com.awd.wristroute.watch.WatchNavSource
import com.awd.wristroute.watch.WatchPreviewDevice

private val quickPreviewDirections = listOf(
    TurnDirection.LEFT,
    TurnDirection.RIGHT,
    TurnDirection.STRAIGHT,
    TurnDirection.SLIGHT_LEFT,
    TurnDirection.SLIGHT_RIGHT,
    TurnDirection.SHARP_LEFT,
    TurnDirection.SHARP_RIGHT,
    TurnDirection.U_TURN_LEFT,
    TurnDirection.ROUNDABOUT,
    TurnDirection.MERGE,
    TurnDirection.ARRIVE
)

@Composable
fun HomeScreen(
    settings: AppSettings,
    strings: AppStrings,
    previewInstruction: NavigationInstruction,
    isLiveNavigation: Boolean,
    listenerConnected: Boolean,
    forwardedCount: Int,
    activeRoute: GpxRoute?,
    mapSnapshotBitmap: android.graphics.Bitmap?,
    lastSnapshotBytes: Int,
    testCountdownSeconds: Int,
    isSimulating: Boolean,
    notificationAccessGranted: Boolean,
    postNotificationGranted: Boolean,
    batteryOptimizationIgnored: Boolean,
    companionAppLabel: String,
    onToggleForwarding: (Boolean) -> Unit,
    onOpenWatchPicker: () -> Unit,
    onSelectPreviewDevice: (WatchPreviewDevice) -> Unit,
    onSelectWatchSource: (WatchNavSource) -> Unit,
    onSelectWatchMode: (WatchAppMode) -> Unit,
    onSelectPreviewDirection: (TurnDirection) -> Unit,
    onSendTestNotification: () -> Unit,
    onSendDelayedTest: () -> Unit,
    onToggleSimulation: () -> Unit,
    onClearNotification: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenGoogleMaps: () -> Unit,
    onOpenMapsNotificationSettings: () -> Unit = {},
    onOpenCompanionApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allPermissionsReady = notificationAccessGranted && postNotificationGranted
    val setupFullyReady = allPermissionsReady && listenerConnected && batteryOptimizationIgnored
    val supportsWatchApp = settings.canUseWatchApp
    val showWatchAppPreview = supportsWatchApp && settings.watchPreviewDevice == WatchPreviewDevice.WATCH_GT_APP

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ForwardingHeroCard(
                forwardingEnabled = settings.forwardingEnabled,
                allPermissionsReady = allPermissionsReady,
                listenerConnected = listenerConnected,
                forwardedCount = forwardedCount,
                strings = strings,
                onToggleForwarding = onToggleForwarding
            )
        }

        if (!setupFullyReady) {
            item {
                PermissionChecklistCard(
                    notificationAccessGranted = notificationAccessGranted,
                    listenerConnected = listenerConnected,
                    postNotificationGranted = postNotificationGranted,
                    batteryOptimizationIgnored = batteryOptimizationIgnored,
                    strings = strings,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    onRequestPostNotifications = onRequestPostNotifications,
                    onOpenBatterySettings = onOpenBatterySettings,
                    onOpenAppInfo = onOpenAppInfo
                )
            }
        }

        item {
            WatchDeviceSelectorCard(
                settings = settings,
                strings = strings,
                onClick = onOpenWatchPicker
            )
        }

        if (!setupFullyReady) {
            item {
                SmartwatchSetupGuideCard(
                    strings = strings,
                    brand = settings.watchBrand,
                    onOpenMapsNotificationSettings = onOpenMapsNotificationSettings
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (supportsWatchApp) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        WatchPreviewDevice.entries.forEachIndexed { index, device ->
                            val label = if (device == WatchPreviewDevice.BAND_NOTIF) {
                                strings.previewBandTab
                            } else {
                                strings.previewWatchOsTab
                            }
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = WatchPreviewDevice.entries.size
                                ),
                                onClick = { onSelectPreviewDevice(device) },
                                selected = settings.watchPreviewDevice == device
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }

                if (!showWatchAppPreview) {
                    BandPreviewCard(
                        instruction = previewInstruction,
                        settings = settings,
                        strings = strings,
                        isLiveNavigation = isLiveNavigation
                    )
                } else {
                    WatchGtPreviewCard(
                        instruction = previewInstruction,
                        settings = settings,
                        strings = strings,
                        activeRoute = activeRoute,
                        mapSnapshotBitmap = mapSnapshotBitmap,
                        lastSnapshotBytes = lastSnapshotBytes,
                        onSelectSource = onSelectWatchSource,
                        onSelectMode = onSelectWatchMode
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.pickDirectionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    androidx.compose.material3.TextButton(
                        onClick = onToggleSimulation,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (isSimulating) strings.stopSimulateBtn else strings.simulateBtn,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPreviewDirections) { dir ->
                        val selected = !isLiveNavigation && previewInstruction.direction == dir
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPreviewDirection(dir) },
                            label = {
                                Text(
                                    dir.label(
                                        language = settings.labelLanguage,
                                        roundaboutExit = if (dir == TurnDirection.ROUNDABOUT) 2 else null
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSendTestNotification,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.sendTestBtn, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onSendDelayedTest,
                    enabled = testCountdownSeconds == 0,
                    modifier = Modifier.height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Text(strings.sendTestDelayedBtn(if (testCountdownSeconds > 0) testCountdownSeconds else 5), maxLines = 1)
                }
                OutlinedButton(
                    onClick = onClearNotification,
                    modifier = Modifier.height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ClearAll,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenGoogleMaps,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Google Maps")
                }
                OutlinedButton(
                    onClick = onOpenCompanionApp,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Watch,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(companionAppLabel, maxLines = 1)
                }
            }
        }

        if (setupFullyReady) {
            item {
                SmartwatchSetupGuideCard(
                    strings = strings,
                    brand = settings.watchBrand,
                    onOpenMapsNotificationSettings = onOpenMapsNotificationSettings
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SmartwatchSetupGuideCard(
    strings: AppStrings,
    brand: com.awd.wristroute.model.WatchBrand,
    onOpenMapsNotificationSettings: () -> Unit
) {
    val steps = strings.dynamicSetupSteps(brand)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Watch,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.setupGuideTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            steps.forEachIndexed { index, stepText ->
                GuideStep("${index + 1}", stepText)
                if (index < steps.lastIndex) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            FilledTonalButton(
                onClick = onOpenMapsNotificationSettings,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.liveUpdatesSettingsBtn)
            }
        }
    }
}

@Composable
private fun GuideStep(number: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(22.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = number,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
