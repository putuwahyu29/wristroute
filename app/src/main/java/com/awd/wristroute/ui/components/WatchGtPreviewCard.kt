package com.awd.wristroute.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.RoundaboutRight
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material.icons.rounded.UTurnRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.awd.wristroute.gpx.GpxRoute
import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.NavigationInstruction
import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.model.WatchFormFactor
import com.awd.wristroute.ui.i18n.AppStrings
import com.awd.wristroute.watch.WatchAppMode
import com.awd.wristroute.watch.WatchNavSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WatchSpruce = Color(0xFF22D3EE)
private val WatchBone = Color(0xFFF2F7FF)
private val WatchMuted = Color(0xFF9FB6D4)
private val WatchHairline = Color(0xFF1D2F52)
private val WatchDeep = Color(0xFF060F26)

/**
 * Realistic smartwatch app preview supporting both circular and rounded-square
 * form factors with brand-authentic hardware finish.
 * Honestly differentiates Google Maps notification-mirroring vs WristRoute GPX map mode.
 */
@Composable
fun WatchGtPreviewCard(
    instruction: NavigationInstruction,
    settings: AppSettings,
    strings: AppStrings,
    activeRoute: GpxRoute?,
    mapSnapshotBitmap: android.graphics.Bitmap?,
    lastSnapshotBytes: Int,
    onSelectSource: (WatchNavSource) -> Unit,
    onSelectMode: (WatchAppMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentClock = remember {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }
    val brandStyle = visualStyleFor(settings.watchBrand)
    val hasGpxRoute = settings.watchNavSource == WatchNavSource.WRISTROUTE_MAP && activeRoute != null
    val isRound = settings.watchFormFactor == WatchFormFactor.ROUND_WATCH

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                WatchNavSource.entries.forEachIndexed { index, source ->
                    val label = if (source == WatchNavSource.GOOGLE_MAPS) {
                        "Google Maps"
                    } else {
                        strings.watchSourceMap
                    }
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = WatchNavSource.entries.size
                        ),
                        onClick = { onSelectSource(source) },
                        selected = settings.watchNavSource == source
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isRound) {
                RoundWatchAppChassis(brandStyle = brandStyle) {
                    WatchAppFaceContent(
                        mode = settings.watchAppMode,
                        currentClock = currentClock,
                        instruction = instruction,
                        settings = settings,
                        strings = strings,
                        accentColor = brandStyle.accentDot,
                        hasRouteOverlay = hasGpxRoute,
                        mapSnapshotBitmap = mapSnapshotBitmap,
                        isRound = true
                    )
                }
            } else {
                SquareWatchAppChassis(brandStyle = brandStyle) {
                    WatchAppFaceContent(
                        mode = settings.watchAppMode,
                        currentClock = currentClock,
                        instruction = instruction,
                        settings = settings,
                        strings = strings,
                        accentColor = brandStyle.accentDot,
                        hasRouteOverlay = hasGpxRoute,
                        mapSnapshotBitmap = mapSnapshotBitmap,
                        isRound = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                WatchAppMode.entries.forEachIndexed { index, mode ->
                    val label = when (mode) {
                        WatchAppMode.TEXT -> strings.watchModeText
                        WatchAppMode.HUD -> "HUD"
                        WatchAppMode.MAP -> strings.watchModeMap
                    }
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = WatchAppMode.entries.size
                        ),
                        onClick = { onSelectMode(mode) },
                        selected = settings.watchAppMode == mode
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val snapshotHint = if (lastSnapshotBytes > 0 && settings.watchAppMode == WatchAppMode.MAP) {
                " • ${(lastSnapshotBytes / 1024f).let { String.format(Locale.US, "%.1f", it) }} KB"
            } else {
                ""
            }
            val caption = when {
                settings.watchAppMode == WatchAppMode.MAP && settings.watchNavSource == WatchNavSource.GOOGLE_MAPS ->
                    strings.watchGmapsMapHint
                settings.watchAppMode == WatchAppMode.MAP && !hasGpxRoute ->
                    strings.watchRouteEmptyMapHint
                else -> strings.watchAppCaptionFor(settings.watchBrand) + snapshotHint
            }
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RoundWatchAppChassis(
    brandStyle: BrandVisualStyle,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(260.dp)
    ) {
        Box(
            modifier = Modifier
                .size(252.dp)
                .offset(y = 4.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color.Black.copy(alpha = 0.32f), Color.Transparent)
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.height(256.dp)
        ) {
            StrapStub(isTop = true, widthDp = 88)
            StrapStub(isTop = false, widthDp = 88)
        }

        // Knurled rotating crown + flat side pusher
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-5).dp, y = (-32).dp)
                .width(10.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(brandStyle.bezelBorder, Color(0xFF282D30), brandStyle.bezelHighlights.last())
                    )
                )
                .border(0.75.dp, brandStyle.bezelBorder, RoundedCornerShape(4.dp))
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-7).dp, y = 38.dp)
                .width(7.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF454C50), Color(0xFF1F2326)))
                )
        )

        Box(
            modifier = Modifier
                .size(234.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(brandStyle.bezelHighlights))
                .border(1.2.dp, brandStyle.bezelBorder.copy(alpha = 0.72f), CircleShape)
                .padding(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Color(0xFF0E1012))
                    .border(0.8.dp, Color(0xFF2A3034), CircleShape)
                    .padding(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(WatchDeep)
                ) {
                    content()
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        drawArc(
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.11f),
                                0.35f to Color.Transparent
                            ),
                            startAngle = 200f,
                            sweepAngle = 140f,
                            useCenter = false,
                            style = Stroke(width = 18f, cap = StrokeCap.Round),
                            topLeft = Offset(14f, 14f),
                            size = androidx.compose.ui.geometry.Size(size.width - 28f, size.height - 28f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.78f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.45f)
                            ),
                            radius = r
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SquareWatchAppChassis(
    brandStyle: BrandVisualStyle,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(236.dp)
            .height(260.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.height(256.dp)
        ) {
            StrapStub(isTop = true, widthDp = 108)
            StrapStub(isTop = false, widthDp = 108)
        }

        // Rotating crown + slim pusher on right rim
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-6).dp, y = (-26).dp)
                .width(10.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(brandStyle.bezelBorder, Color(0xFF23282C), brandStyle.bezelHighlights.last())
                    )
                )
                .border(0.75.dp, brandStyle.bezelBorder, RoundedCornerShape(4.dp))
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-8).dp, y = 34.dp)
                .width(6.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF454C50), Color(0xFF1F2326))))
        )

        Box(
            modifier = Modifier
                .width(210.dp)
                .height(232.dp)
                .clip(RoundedCornerShape(42.dp))
                .background(Brush.linearGradient(brandStyle.bezelHighlights))
                .border(1.2.dp, brandStyle.bezelBorder.copy(alpha = 0.72f), RoundedCornerShape(42.dp))
                .padding(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(36.dp))
                    .background(Color(0xFF0E1012))
                    .border(0.8.dp, Color(0xFF2A3034), RoundedCornerShape(36.dp))
                    .padding(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(30.dp))
                        .background(WatchDeep)
                ) {
                    content()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchAppFaceContent(
    mode: WatchAppMode,
    currentClock: String,
    instruction: NavigationInstruction,
    settings: AppSettings,
    strings: AppStrings,
    accentColor: Color,
    hasRouteOverlay: Boolean,
    mapSnapshotBitmap: android.graphics.Bitmap?,
    isRound: Boolean
) {
    when (mode) {
        WatchAppMode.TEXT -> RealisticTextFace(currentClock, instruction, settings, accentColor, isRound)
        WatchAppMode.HUD -> RealisticHudFace(currentClock, instruction, settings, accentColor, isRound)
        WatchAppMode.MAP -> RealisticMapFace(
            instruction = instruction,
            settings = settings,
            strings = strings,
            accentColor = accentColor,
            hasRouteOverlay = hasRouteOverlay,
            mapSnapshotBitmap = mapSnapshotBitmap,
            isRound = isRound
        )
    }
}

@Composable
private fun StrapStub(isTop: Boolean, widthDp: Int = 88) {
    val shape = if (isTop) {
        RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
    } else {
        RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
    }
    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .height(18.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF191C1F), Color(0xFF282D31), Color(0xFF191C1F))
                )
            )
    )
}

@Composable
private fun WatchTopStatusStrip(clock: String, statusTag: String, accentColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = "$clock · $statusTag",
            color = WatchMuted,
            fontSize = 9.5.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun RealisticTextFace(
    clock: String,
    instruction: NavigationInstruction,
    settings: AppSettings,
    accentColor: Color,
    isRound: Boolean
) {
    val icon = turnVector(instruction.direction)
    val (distNumber, distUnit) = splitDistance(instruction.distanceText)
    val street = instruction.streetName ?: instruction.direction.label(settings.labelLanguage)
    val eta = instruction.etaText ?: "12 mnt · 4,8 km"
    val sourceTag = if (settings.watchNavSource == WatchNavSource.GOOGLE_MAPS) "MAPS" else "GPX"
    val hPad = if (isRound) 24.dp else 16.dp
    val vPad = if (isRound) 18.dp else 14.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = hPad, vertical = vPad),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        WatchTopStatusStrip(clock = clock, statusTag = sourceTag, accentColor = accentColor)

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(1.dp, accentColor.copy(alpha = 0.4f), CircleShape)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = distNumber,
                        color = WatchBone,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 36.sp,
                        letterSpacing = (-1).sp
                    )
                    if (distUnit.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = distUnit,
                            color = WatchMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(
                color = WatchHairline,
                thickness = 1.dp,
                modifier = Modifier.width(122.dp)
            )
            Spacer(modifier = Modifier.height(9.dp))

            Text(
                text = street,
                color = WatchBone,
                fontSize = 12.5.sp,
                lineHeight = 15.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFF15191C),
            border = BorderStroke(0.8.dp, WatchHairline)
        ) {
            Text(
                text = eta,
                color = WatchMuted,
                fontSize = 9.5.sp,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun RealisticHudFace(
    clock: String,
    instruction: NavigationInstruction,
    settings: AppSettings,
    accentColor: Color,
    isRound: Boolean
) {
    val icon = turnVector(instruction.direction)
    val dist = instruction.distanceText ?: "—"
    val dirText = instruction.direction.watchLabel(
        language = settings.labelLanguage,
        roundaboutExit = instruction.roundaboutExit
    )
    val street = instruction.streetName ?: ""
    val meters = instruction.distanceMeters ?: 200
    val filledSegments = when {
        meters <= 50 -> 5
        meters <= 100 -> 4
        meters <= 200 -> 3
        meters <= 500 -> 2
        else -> 1
    }
    val hPad = if (isRound) 24.dp else 16.dp
    val vPad = if (isRound) 18.dp else 14.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = hPad, vertical = vPad),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        WatchTopStatusStrip(clock = clock, statusTag = dirText, accentColor = accentColor)

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = WatchBone,
                modifier = Modifier.size(50.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = dist,
                color = WatchBone,
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            // 5-segment turn proximity bar (maps cleanly to 1000/500/200/100/50m thresholds)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.width(124.dp)
            ) {
                for (seg in 1..5) {
                    val active = seg <= filledSegments
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (active) accentColor else WatchHairline)
                    )
                }
            }

            if (street.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = street,
                    color = Color(0xFFD6E4F5),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "42",
                color = WatchBone,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "km/h",
                color = WatchMuted,
                fontSize = 9.5.sp,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            if (!instruction.etaText.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "· ${instruction.etaText.substringBefore("·").trim()}",
                    color = WatchMuted,
                    fontSize = 9.5.sp,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun RealisticMapFace(
    instruction: NavigationInstruction,
    settings: AppSettings,
    strings: AppStrings,
    accentColor: Color,
    hasRouteOverlay: Boolean,
    mapSnapshotBitmap: android.graphics.Bitmap?,
    isRound: Boolean
) {
    val icon = turnVector(instruction.direction)
    val dist = instruction.distanceText ?: "—"
    val street = instruction.streetName ?: instruction.direction.label(settings.labelLanguage)
    val topPad = if (isRound) 16.dp else 10.dp
    val bottomPad = if (isRound) 16.dp else 10.dp
    val sidePad = if (isRound) 12.dp else 8.dp
    val bottomHP = if (isRound) 28.dp else 14.dp

    Box(modifier = Modifier.fillMaxSize()) {
        if (mapSnapshotBitmap != null) {
            Image(
                bitmap = mapSnapshotBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Honest dark cartographic loading disc (no fake hardcoded route line)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF101416))
            ) {
                val c = center
                val maxR = size.minDimension * 0.44f
                for (f in listOf(0.35f, 0.68f, 1f)) {
                    drawCircle(
                        color = Color(0xFF1E2529),
                        radius = maxR * f,
                        center = c,
                        style = Stroke(width = 1.4f)
                    )
                }
                drawLine(Color(0xFF1E2529), Offset(c.x, c.y - maxR), Offset(c.x, c.y + maxR), strokeWidth = 1.2f)
                drawLine(Color(0xFF1E2529), Offset(c.x - maxR, c.y), Offset(c.x + maxR, c.y), strokeWidth = 1.2f)
            }
            Text(
                text = strings.watchOsmLoading,
                color = WatchMuted,
                fontSize = 9.5.sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 34.dp)
            )
        }

        // Heading puck centered when showing GPS-only OSM map (no route overlay)
        if (!hasRouteOverlay) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(28.dp)
            ) {
                drawCircle(accentColor.copy(alpha = 0.24f), radius = size.minDimension * 0.48f)
                val path = Path().apply {
                    moveTo(size.width / 2f, size.height * 0.18f)
                    lineTo(size.width * 0.78f, size.height * 0.76f)
                    lineTo(size.width / 2f, size.height * 0.62f)
                    lineTo(size.width * 0.22f, size.height * 0.76f)
                    close()
                }
                drawPath(path, Color.White, style = Stroke(width = 3.5f))
                drawPath(path, accentColor)
            }
        }

        // Minimal compass N indicator
        Surface(
            shape = CircleShape,
            color = Color(0xCC0A0C0D),
            border = BorderStroke(0.8.dp, WatchHairline),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = sidePad, bottom = 18.dp)
                .size(20.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "N",
                    color = accentColor,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Subtle OSM badge + tiny scale bar
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = sidePad, bottom = 18.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(2.dp)
                    .background(WatchBone.copy(alpha = 0.8f))
            )
            Text(
                text = if (hasRouteOverlay) "GPX" else "OSM",
                color = WatchBone.copy(alpha = 0.75f),
                fontSize = 7.5.sp
            )
        }

        // Top compact maneuver capsule
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xE80A0C0D),
            border = BorderStroke(1.dp, WatchHairline),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topPad)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = dist,
                    color = WatchBone,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Bottom street caption pill
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xE60A0C0D),
            border = BorderStroke(0.75.dp, WatchHairline),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPad, start = bottomHP, end = bottomHP)
        ) {
            Text(
                text = street,
                color = WatchBone,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.5.dp)
            )
        }
    }
}

private fun splitDistance(distanceText: String?): Pair<String, String> {
    if (distanceText.isNullOrBlank()) return "—" to ""
    val parts = distanceText.trim().split(Regex("\\s+"))
    return if (parts.size >= 2) parts[0] to parts[1] else parts[0] to ""
}

private fun turnVector(direction: TurnDirection): ImageVector {
    return when (direction) {
        TurnDirection.STRAIGHT -> Icons.Rounded.ArrowUpward
        TurnDirection.LEFT -> Icons.AutoMirrored.Rounded.ArrowBack
        TurnDirection.RIGHT -> Icons.AutoMirrored.Rounded.ArrowForward
        TurnDirection.SLIGHT_LEFT, TurnDirection.KEEP_LEFT -> Icons.Rounded.NorthWest
        TurnDirection.SLIGHT_RIGHT, TurnDirection.KEEP_RIGHT -> Icons.Rounded.NorthEast
        TurnDirection.SHARP_LEFT -> Icons.Rounded.SouthWest
        TurnDirection.SHARP_RIGHT -> Icons.Rounded.SouthEast
        TurnDirection.U_TURN_LEFT -> Icons.Rounded.UTurnLeft
        TurnDirection.U_TURN_RIGHT -> Icons.Rounded.UTurnRight
        TurnDirection.ROUNDABOUT -> Icons.Rounded.RoundaboutRight
        TurnDirection.MERGE -> Icons.AutoMirrored.Rounded.MergeType
        TurnDirection.ARRIVE -> Icons.Rounded.Flag
    }
}
