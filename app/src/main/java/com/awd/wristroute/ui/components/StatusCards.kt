package com.awd.wristroute.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.awd.wristroute.ui.i18n.AppStrings

@Composable
fun ForwardingHeroCard(
    forwardingEnabled: Boolean,
    allPermissionsReady: Boolean,
    listenerConnected: Boolean,
    forwardedCount: Int,
    strings: AppStrings,
    onToggleForwarding: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    // One calm navy status card for every state; the icon chip carries the
    // accent, never a full cream/orange block.
    val accentColor = if (allPermissionsReady && forwardingEnabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusTitle = when {
        !allPermissionsReady -> strings.statusNeedsPermission
        !forwardingEnabled -> strings.statusPaused
        listenerConnected -> strings.statusReady
        else -> strings.statusWaiting
    }

    val statusSubtitle = when {
        !allPermissionsReady -> strings.statusNeedsPermissionDesc
        !forwardingEnabled -> strings.statusPausedDesc
        listenerConnected -> strings.statusReadyDesc(forwardedCount)
        else -> strings.statusWaitingDesc
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = when {
                            !allPermissionsReady -> Icons.Rounded.ErrorOutline
                            forwardingEnabled -> Icons.Rounded.CheckCircle
                            else -> Icons.Rounded.NotificationsActive
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Switch(
                    checked = forwardingEnabled,
                    onCheckedChange = onToggleForwarding
                )
                Text(
                    text = strings.forwardingToggleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PermissionChecklistCard(
    notificationAccessGranted: Boolean,
    listenerConnected: Boolean = true,
    postNotificationGranted: Boolean,
    batteryOptimizationIgnored: Boolean,
    strings: AppStrings,
    onOpenNotificationAccess: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val notifAccessHealthy = notificationAccessGranted && listenerConnected
    val completedSteps = listOf(notifAccessHealthy, postNotificationGranted, batteryOptimizationIgnored).count { it }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.permissionsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = "$completedSteps/3",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { completedSteps / 3f },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))

            PermissionRow(
                icon = Icons.Rounded.NotificationsActive,
                title = strings.permNotifAccessTitle,
                description = if (notificationAccessGranted && !listenerConnected) {
                    strings.permNotifMasterOffDesc
                } else {
                    strings.permNotifAccessDesc
                },
                granted = notifAccessHealthy,
                activeBadge = strings.permActiveBadge,
                buttonLabel = strings.permNotifAccessBtn,
                onClick = onOpenNotificationAccess
            )

            Spacer(modifier = Modifier.height(10.dp))

            PermissionRow(
                icon = Icons.Rounded.CheckCircle,
                title = strings.permPostNotifTitle,
                description = strings.permPostNotifDesc,
                granted = postNotificationGranted,
                activeBadge = strings.permActiveBadge,
                buttonLabel = strings.permPostNotifBtn,
                onClick = onRequestPostNotifications
            )

            Spacer(modifier = Modifier.height(10.dp))

            PermissionRow(
                icon = Icons.Rounded.BatteryChargingFull,
                title = strings.permBatteryTitle,
                description = strings.permBatteryDesc,
                granted = batteryOptimizationIgnored,
                activeBadge = strings.permActiveBadge,
                buttonLabel = strings.permBatteryBtn,
                onClick = onOpenBatterySettings
            )

            if (!notifAccessHealthy) {
                Spacer(modifier = Modifier.height(4.dp))
                var restrictedExpanded by remember { mutableStateOf(false) }
                TextButton(
                    onClick = { restrictedExpanded = !restrictedExpanded },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text(
                        text = strings.restrictedTitle,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (restrictedExpanded) {
                    Text(
                        text = strings.restrictedDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onOpenAppInfo,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.restrictedBtn,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    activeBadge: String,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (granted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!granted) {
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(onClick = onClick) {
                Text(buttonLabel)
            }
        } else {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = activeBadge,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
