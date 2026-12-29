package com.awd.wristroute.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.HuaweiCompatibility
import com.awd.wristroute.model.WatchBrand
import com.awd.wristroute.model.WatchFormFactor
import com.awd.wristroute.ui.i18n.AppStrings
import com.awd.wristroute.watch.WatchPreviewDevice

/**
 * Brand-authentic subtle hardware finish & notification bubble accents
 * so previews match the selected ecosystem without trademarked logos or clutter.
 */
data class BrandVisualStyle(
    val bezelHighlights: List<Color>,
    val bezelBorder: Color,
    val badgeInner: Color,
    val badgeOuter: Color,
    val accentDot: Color
)

fun visualStyleFor(brand: WatchBrand): BrandVisualStyle = when (brand) {
    WatchBrand.HUAWEI -> BrandVisualStyle(
        bezelHighlights = listOf(Color(0xFF5C6368), Color(0xFF23272A), Color(0xFF101214), Color(0xFF3E4449)),
        bezelBorder = Color(0xFF70787E),
        badgeInner = Color(0xFF38BDF8),
        badgeOuter = Color(0xFF0369A1),
        accentDot = Color(0xFF38BDF8)
    )
    WatchBrand.WEAR_OS -> BrandVisualStyle(
        bezelHighlights = listOf(Color(0xFF6B7278), Color(0xFF2B3035), Color(0xFF14171A), Color(0xFF4C5359)),
        bezelBorder = Color(0xFF818A91),
        badgeInner = Color(0xFF6FA8F5),
        badgeOuter = Color(0xFF2F6EDB),
        accentDot = Color(0xFF7AB3F7)
    )
    WatchBrand.XIAOMI -> BrandVisualStyle(
        bezelHighlights = listOf(Color(0xFF50555B), Color(0xFF1F2226), Color(0xFF0E1012), Color(0xFF383C42)),
        bezelBorder = Color(0xFF636A72),
        badgeInner = Color(0xFF60A5FA),
        badgeOuter = Color(0xFF1D6FD1),
        accentDot = Color(0xFF38BDF8)
    )
    WatchBrand.AMAZFIT -> BrandVisualStyle(
        bezelHighlights = listOf(Color(0xFF525B60), Color(0xFF202529), Color(0xFF0E1214), Color(0xFF3B4347)),
        bezelBorder = Color(0xFF657077),
        badgeInner = Color(0xFF22D3EE),
        badgeOuter = Color(0xFF0E7490),
        accentDot = Color(0xFF67E8F9)
    )
    WatchBrand.SAMSUNG -> BrandVisualStyle(
        bezelHighlights = listOf(Color(0xFF68707A), Color(0xFF2A2E35), Color(0xFF121519), Color(0xFF4A5058)),
        bezelBorder = Color(0xFF7C8590),
        badgeInner = Color(0xFF5FA2F8),
        badgeOuter = Color(0xFF2B6BD6),
        accentDot = Color(0xFF7EB4F8)
    )
    WatchBrand.GARMIN -> BrandVisualStyle(
        bezelHighlights = listOf(Color(0xFF4D5459), Color(0xFF1E2225), Color(0xFF0D0F11), Color(0xFF373D42)),
        bezelBorder = Color(0xFF616B72),
        badgeInner = Color(0xFF38BDF8),
        badgeOuter = Color(0xFF0369A1),
        accentDot = Color(0xFF7DD3FC)
    )
    WatchBrand.OTHER -> BrandVisualStyle(
        bezelHighlights = listOf(Color(0xFF555D63), Color(0xFF22262A), Color(0xFF0F1113), Color(0xFF3A4046)),
        bezelBorder = Color(0xFF69727A),
        badgeInner = Color(0xFF38BDF8),
        badgeOuter = Color(0xFF155E8A),
        accentDot = Color(0xFF38BDF8)
    )
}

/**
 * Compact selector card showing the active watch brand, realistic mini silhouette,
 * form factor, and capability mode.
 */
@Composable
fun WatchDeviceSelectorCard(
    settings: AppSettings,
    strings: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = visualStyleFor(settings.watchBrand)
    val modeText = if (settings.watchPreviewDevice == WatchPreviewDevice.WATCH_GT_APP &&
        settings.canUseWatchApp
    ) {
        strings.previewWatchOsTab
    } else {
        strings.previewBandTab
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                WatchShapePreviewArtwork(
                    formFactor = settings.watchFormFactor,
                    accentColor = style.accentDot,
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.targetWatchLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = strings.targetWatchName(settings.watchBrand, settings.watchFormFactor),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${strings.brandCompanionLabel(settings.watchBrand)} · $modeText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
                ) {
                    Text(
                        text = strings.changeWatchBtn,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * First-step full-screen device picker shown on initial launch so new users
 * immediately pick their watch brand & shape (HuaFace-style visual preview cards).
 */
@Composable
fun DeviceOnboardingScreen(
    settings: AppSettings,
    strings: AppStrings,
    onSelectBrand: (WatchBrand) -> Unit,
    onSelectFormFactor: (WatchFormFactor) -> Unit,
    onFinish: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Watch,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (strings.isEnglish) "Step 1 of 1 · Device Setup" else "Langkah Awal · Pilih Perangkat",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "WristRoute",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (strings.isEnglish) {
                    "Pick your watch brand and shape so navigation previews and instructions fit your screen."
                } else {
                    "Pilih merek & bentuk jam Anda agar pratinjau arah belok dan panduan sesuai dengan layar jam."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                WatchDevicePickerBody(
                    settings = settings,
                    strings = strings,
                    onSelectBrand = onSelectBrand,
                    onSelectFormFactor = onSelectFormFactor
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onFinish,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (strings.isEnglish) "Continue to WristRoute" else "Lanjut ke WristRoute",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchDevicePickerSheet(
    settings: AppSettings,
    strings: AppStrings,
    onSelectBrand: (WatchBrand) -> Unit,
    onSelectFormFactor: (WatchFormFactor) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = strings.pickerTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.pickerSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))
            WatchDevicePickerBody(
                settings = settings,
                strings = strings,
                onSelectBrand = onSelectBrand,
                onSelectFormFactor = onSelectFormFactor
            )

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(strings.doneBtn, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WatchDevicePickerBody(
    settings: AppSettings,
    strings: AppStrings,
    onSelectBrand: (WatchBrand) -> Unit,
    onSelectFormFactor: (WatchFormFactor) -> Unit
) {
    val style = visualStyleFor(settings.watchBrand)
    var showHuaweiList by remember { mutableStateOf(false) }

    Text(
        text = strings.pickerBrandHeading,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(8.dp))

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        WatchBrand.entries.forEach { brand ->
            val selected = settings.watchBrand == brand
            FilterChip(
                selected = selected,
                onClick = { onSelectBrand(brand) },
                leadingIcon = if (selected) {
                    {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    null
                },
                label = { Text(strings.brandLabel(brand)) }
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Spacer(modifier = Modifier.height(14.dp))

    Text(
        text = strings.pickerFormHeading,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(10.dp))

    // HuaFace-style visual watch shape preview cards, filtered strictly per selected brand
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        settings.watchBrand.availableFormFactors.forEach { form ->
            val selected = settings.watchFormFactor == form
            val isHuaweiBand = settings.watchBrand == WatchBrand.HUAWEI && form == WatchFormFactor.SMARTBAND
            val supportsInternalApp = settings.watchBrand.supportsWatchApp && !isHuaweiBand

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectFormFactor(form) },
                shape = RoundedCornerShape(20.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                },
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    // Realistic mini watch hardware preview
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF071226))
                    ) {
                        WatchShapePreviewArtwork(
                            formFactor = form,
                            accentColor = style.accentDot,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.formFactorLabel(form),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = strings.formFactorExampleFor(settings.watchBrand, form),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (supportsInternalApp) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = if (supportsInternalApp) {
                                        Icons.Rounded.Watch
                                    } else {
                                        Icons.Rounded.NotificationsActive
                                    },
                                    contentDescription = null,
                                    tint = if (supportsInternalApp) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.capabilityBadge(settings.watchBrand, form),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (supportsInternalApp) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                    if (selected) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = strings.brandCapabilityNote(settings.watchBrand, settings.watchFormFactor),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }

    if (settings.watchBrand == WatchBrand.HUAWEI) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { showHuaweiList = !showHuaweiList }
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (strings.isEnglish) {
                            "Supported Huawei HarmonyOS series"
                        } else {
                            "Daftar seri Huawei yang mendukung aplikasi jam"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = if (showHuaweiList) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AnimatedVisibility(visible = showHuaweiList) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (strings.isEnglish) "Round watches (AppGallery):" else "Jam Bulat (AppGallery HarmonyOS):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HuaweiCompatibility.roundWatchAppSeries.forEach {
                            Text(
                                text = "• $it",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (strings.isEnglish) "Square watches (AppGallery):" else "Jam Kotak (AppGallery HarmonyOS):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HuaweiCompatibility.squareWatchAppSeries.forEach {
                            Text(
                                text = "• $it",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (strings.isEnglish) "Notifications only (no internal app):" else "Notifikasi saja (tanpa aplikasi internal):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HuaweiCompatibility.notificationOnlySeries.forEach {
                            Text(
                                text = "• $it",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * HuaFace-style mini watch hardware illustration rendered cleanly with Canvas
 * (strap stubs, bezel, crown button, dark navy screen, glowing turn arrow).
 */
@Composable
fun WatchShapePreviewArtwork(
    formFactor: WatchFormFactor,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val strapColor = Color(0xFF1F2A3E)
        val bezelColor = Color(0xFF3A4A66)
        val screenColor = Color(0xFF0A162E)

        when (formFactor) {
            WatchFormFactor.ROUND_WATCH -> {
                val r = size.minDimension * 0.34f
                val strapW = r * 0.92f
                drawRoundRect(
                    color = strapColor,
                    topLeft = Offset(cx - strapW / 2f, h * 0.04f),
                    size = Size(strapW, h * 0.24f),
                    cornerRadius = CornerRadius(strapW * 0.25f, strapW * 0.25f)
                )
                drawRoundRect(
                    color = strapColor,
                    topLeft = Offset(cx - strapW / 2f, h * 0.72f),
                    size = Size(strapW, h * 0.24f),
                    cornerRadius = CornerRadius(strapW * 0.25f, strapW * 0.25f)
                )
                // Metallic bezel
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF6B7E9C), Color(0xFF1B273D))
                    ),
                    radius = r * 1.12f,
                    center = Offset(cx, cy)
                )
                // Screen
                drawCircle(color = screenColor, radius = r, center = Offset(cx, cy))
                // Crown
                drawRoundRect(
                    color = Color(0xFF7B90B2),
                    topLeft = Offset(cx + r * 1.05f, cy - r * 0.22f),
                    size = Size(r * 0.20f, r * 0.36f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
            WatchFormFactor.SQUARE_WATCH -> {
                val bw = w * 0.56f
                val bh = h * 0.62f
                val left = cx - bw / 2f
                val top = cy - bh / 2f
                val strapW = bw * 0.68f
                drawRoundRect(
                    color = strapColor,
                    topLeft = Offset(cx - strapW / 2f, h * 0.04f),
                    size = Size(strapW, h * 0.22f),
                    cornerRadius = CornerRadius(strapW * 0.22f, strapW * 0.22f)
                )
                drawRoundRect(
                    color = strapColor,
                    topLeft = Offset(cx - strapW / 2f, h * 0.74f),
                    size = Size(strapW, h * 0.22f),
                    cornerRadius = CornerRadius(strapW * 0.22f, strapW * 0.22f)
                )
                // Outer bezel
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF6B7E9C), Color(0xFF1B273D))
                    ),
                    topLeft = Offset(left - 2.5f, top - 2.5f),
                    size = Size(bw + 5f, bh + 5f),
                    cornerRadius = CornerRadius(bw * 0.30f, bw * 0.30f)
                )
                // Screen
                drawRoundRect(
                    color = screenColor,
                    topLeft = Offset(left, top),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(bw * 0.26f, bw * 0.26f)
                )
                // Crown
                drawRoundRect(
                    color = Color(0xFF7B90B2),
                    topLeft = Offset(left + bw + 2f, cy - bh * 0.14f),
                    size = Size(w * 0.06f, bh * 0.26f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
            WatchFormFactor.SMARTBAND -> {
                val bw = w * 0.34f
                val bh = h * 0.72f
                val left = cx - bw / 2f
                val top = cy - bh / 2f
                drawRoundRect(
                    color = strapColor,
                    topLeft = Offset(cx - bw * 0.44f, h * 0.02f),
                    size = Size(bw * 0.88f, h * 0.96f),
                    cornerRadius = CornerRadius(bw * 0.44f, bw * 0.44f)
                )
                drawRoundRect(
                    color = bezelColor,
                    topLeft = Offset(left - 1.5f, top - 1.5f),
                    size = Size(bw + 3f, bh + 3f),
                    cornerRadius = CornerRadius(bw * 0.36f, bw * 0.36f)
                )
                drawRoundRect(
                    color = screenColor,
                    topLeft = Offset(left, top),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(bw * 0.32f, bw * 0.32f)
                )
            }
        }

        // Mini glowing turn arrow inside watch display
        val arrowSize = size.minDimension * 0.15f
        val arrow = Path().apply {
            moveTo(cx, cy - arrowSize * 1.1f)
            lineTo(cx + arrowSize * 0.9f, cy + arrowSize * 0.7f)
            lineTo(cx, cy + arrowSize * 0.25f)
            lineTo(cx - arrowSize * 0.9f, cy + arrowSize * 0.7f)
            close()
        }
        drawPath(
            path = arrow,
            color = accentColor,
            style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(path = arrow, color = accentColor)
    }
}

@Composable
fun FormFactorMiniGlyph(
    formFactor: WatchFormFactor,
    strokeColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    WatchShapePreviewArtwork(
        formFactor = formFactor,
        accentColor = accentColor,
        modifier = modifier
    )
}
