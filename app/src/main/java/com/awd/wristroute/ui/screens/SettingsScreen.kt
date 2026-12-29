package com.awd.wristroute.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.awd.wristroute.BuildConfig
import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.ArrowStyle
import com.awd.wristroute.model.LabelLanguage
import com.awd.wristroute.model.ThemeMode
import com.awd.wristroute.ui.components.WatchDeviceSelectorCard
import com.awd.wristroute.ui.i18n.AppStrings
import com.awd.wristroute.update.AppUpdateChecker
import com.awd.wristroute.update.UpdateCheckResult
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    strings: AppStrings,
    onOpenWatchPicker: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active watch brand & form factor selector
        item {
            WatchDeviceSelectorCard(
                settings = settings,
                strings = strings,
                onClick = onOpenWatchPicker
            )
        }

        // Appearance: Theme & Language
        item {
            SettingsCard(title = strings.appearanceTitle) {
                Text(
                    text = strings.themeLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemeMode.entries.size
                            ),
                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                            selected = settings.themeMode == mode
                        ) {
                            Text(strings.themeLabel(mode), maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.languageLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    LabelLanguage.entries.forEachIndexed { index, lang ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = LabelLanguage.entries.size
                            ),
                            onClick = { onUpdateSettings { it.copy(labelLanguage = lang) } },
                            selected = settings.labelLanguage == lang
                        ) {
                            Text(lang.displayName, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Essential Watch Display settings
        item {
            SettingsCard(title = strings.watchDisplayTitle) {
                Text(
                    text = strings.screenProfileLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.screenProfileDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    com.awd.wristroute.model.BandScreenProfile.entries.forEachIndexed { index, profile ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = com.awd.wristroute.model.BandScreenProfile.entries.size
                            ),
                            onClick = { onUpdateSettings { it.copy(screenProfile = profile) } },
                            selected = settings.screenProfile == profile
                        ) {
                            Text(strings.screenProfileLabel(profile), maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.arrowStyleLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                ArrowStyle.entries.forEachIndexed { index, style ->
                    RadioOptionRow(
                        title = strings.arrowStyleTitle(style),
                        subtitle = strings.arrowStyleDesc(style),
                        selected = settings.arrowStyle == style,
                        onSelect = { onUpdateSettings { it.copy(arrowStyle = style) } }
                    )
                    if (index < ArrowStyle.entries.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(6.dp))

                SwitchOptionRow(
                    title = strings.doubleVibrateTitle,
                    subtitle = strings.doubleVibrateDesc,
                    checked = settings.doubleVibrateNearTurn,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(doubleVibrateNearTurn = v) } }
                )

                Spacer(modifier = Modifier.height(4.dp))
                SwitchOptionRow(
                    title = strings.ecoModeTitle,
                    subtitle = strings.ecoModeDesc,
                    checked = settings.ecoMode,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(ecoMode = v) } }
                )

                Spacer(modifier = Modifier.height(4.dp))
                SwitchOptionRow(
                    title = strings.showEtaTitle,
                    subtitle = strings.showEtaDesc,
                    checked = settings.showEta,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showEta = v) } }
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.updateIntervalLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (settings.ecoMode) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Text(
                        text = if (settings.ecoMode) {
                            "300/100/50 m"
                        } else {
                            "${settings.minUpdateIntervalSeconds} ${strings.secondsShort}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.minUpdateIntervalSeconds.toFloat(),
                    onValueChange = { value ->
                        onUpdateSettings { it.copy(minUpdateIntervalSeconds = value.roundToInt()) }
                    },
                    enabled = !settings.ecoMode,
                    valueRange = 2f..30f,
                    steps = 27
                )

                Spacer(modifier = Modifier.height(6.dp))
                FilledTonalButton(
                    onClick = onSendTestNotification,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.sendTestBtn)
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val report = buildString {
                            appendLine("WristRoute Notification Compatibility Report")
                            appendLine("App Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                            appendLine("Android: ${android.os.Build.VERSION.RELEASE} (SDK ${android.os.Build.VERSION.SDK_INT})")
                            appendLine("Phone: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
                            appendLine("Watch Brand: ${settings.watchBrand}")
                            appendLine("Form Factor: ${settings.watchFormFactor}")
                            appendLine("Screen Profile: ${settings.screenProfile}")
                            appendLine("Arrow/Format Style: ${settings.arrowStyle}")
                            appendLine("Eco Mode: ${settings.ecoMode}")
                            appendLine("Show ETA: ${settings.showEta}")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "WristRoute Compatibility Report")
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        runCatching {
                            context.startActivity(
                                Intent.createChooser(
                                    intent,
                                    if (strings.isEnglish) "Share test report" else "Bagikan laporan tes"
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (strings.isEnglish) "Share Notification Test Report" else "Bagikan Laporan Tes Notifikasi"
                    )
                }
            }
        }

        // System shortcuts
        item {
            SettingsCard(title = strings.systemTitle) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SystemActionButton(
                        icon = Icons.Rounded.NotificationsActive,
                        label = strings.sysNotifAccess,
                        onClick = onOpenNotificationAccess
                    )
                    SystemActionButton(
                        icon = Icons.Rounded.BatteryChargingFull,
                        label = strings.sysBattery,
                        onClick = onOpenBatterySettings
                    )
                    SystemActionButton(
                        icon = Icons.Rounded.Info,
                        label = strings.sysAppInfo,
                        onClick = onOpenAppInfo
                    )
                }
            }
        }

        // About App & GitHub Update Checker
        item {
            SettingsCard(title = strings.aboutTitle) {
                Text(
                    text = "WristRoute",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${strings.aboutVersionLabel(BuildConfig.VERSION_NAME)} · ${strings.aboutDeveloperLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.aboutDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                FilledTonalButton(
                    onClick = {
                        if (checkingUpdate) return@FilledTonalButton
                        checkingUpdate = true
                        updateResult = null
                        scope.launch {
                            updateResult = AppUpdateChecker.checkLatestRelease(BuildConfig.VERSION_NAME)
                            checkingUpdate = false
                        }
                    },
                    enabled = !checkingUpdate,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (checkingUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(strings.updateChecking)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(strings.updateCheckBtn)
                    }
                }

                when (val result = updateResult) {
                    is UpdateCheckResult.UpdateAvailable -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.updateAvailable(result.info.latestVersion),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SystemActionButton(
                            icon = Icons.Rounded.Download,
                            label = strings.updateDownloadBtn,
                            onClick = {
                                val target = result.info.apkDownloadUrl ?: result.info.releaseUrl
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(target))
                                    )
                                }
                            }
                        )
                    }
                    is UpdateCheckResult.UpToDate -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.updateUpToDate(result.currentVersion),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    UpdateCheckResult.NoReleasePublished -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.updateNoRelease,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    is UpdateCheckResult.Error -> {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.updateError(result.message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    null -> Unit
                }

                Spacer(modifier = Modifier.height(8.dp))
                SystemActionButton(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    label = if (strings.isEnglish) "Open Website (huawrist.biz.id)" else "Buka Website (huawrist.biz.id)",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(AppUpdateChecker.HOMEPAGE_URL))
                            )
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                SystemActionButton(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    label = strings.aboutGithubBtn,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(AppUpdateChecker.GITHUB_REPO_URL))
                            )
                        }
                    }
                )
            }
        }

        item {
            Text(
                text = strings.footerText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun RadioOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SwitchOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SystemActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(label)
        }
    }
}
