package com.awd.wristroute.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.ArrowStyle
import com.awd.wristroute.model.BandScreenProfile
import com.awd.wristroute.model.FormattedBandNotification
import com.awd.wristroute.model.NavigationInstruction
import com.awd.wristroute.model.WatchFormFactor
import com.awd.wristroute.parser.TurnArrowRenderer
import com.awd.wristroute.ui.i18n.AppStrings
import com.awd.wristroute.ui.theme.BandScreen
import com.awd.wristroute.ui.theme.BandTextPrimary
import com.awd.wristroute.ui.theme.BandTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BandPreviewCard(
    instruction: NavigationInstruction,
    settings: AppSettings,
    strings: AppStrings,
    isLiveNavigation: Boolean,
    modifier: Modifier = Modifier
) {
    val formatted = TurnArrowRenderer.format(instruction, settings)
    val matrix = TurnArrowRenderer.rawMatrix(instruction.direction, settings.arrowStyle)
    val brandStyle = visualStyleFor(settings.watchBrand)
    val currentClock = remember {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.previewTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isLiveNavigation) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = if (isLiveNavigation) strings.badgeLive else strings.badgeSample,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isLiveNavigation) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (settings.watchFormFactor) {
                WatchFormFactor.SMARTBAND -> SmartbandNotifChassis(
                    currentClock = currentClock,
                    formatted = formatted,
                    matrix = matrix,
                    instruction = instruction,
                    settings = settings,
                    strings = strings,
                    brandStyle = brandStyle
                )
                WatchFormFactor.ROUND_WATCH -> RoundWatchNotifChassis(
                    currentClock = currentClock,
                    formatted = formatted,
                    matrix = matrix,
                    instruction = instruction,
                    settings = settings,
                    strings = strings,
                    brandStyle = brandStyle
                )
                WatchFormFactor.SQUARE_WATCH -> SquareWatchNotifChassis(
                    currentClock = currentClock,
                    formatted = formatted,
                    matrix = matrix,
                    instruction = instruction,
                    settings = settings,
                    strings = strings,
                    brandStyle = brandStyle
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            val statusParts = buildList {
                add(strings.targetWatchName(settings.watchBrand, settings.watchFormFactor))
                add(strings.screenProfileLabel(settings.screenProfile))
                if (settings.doubleVibrateNearTurn) add("2× ≤100 m")
                if (settings.ecoMode) add("Eco")
            }
            Text(
                text = statusParts.joinToString(" • "),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SmartbandNotifChassis(
    currentClock: String,
    formatted: FormattedBandNotification,
    matrix: List<String>,
    instruction: NavigationInstruction,
    settings: AppSettings,
    strings: AppStrings,
    brandStyle: BrandVisualStyle
) {
    val bezelWidth = when (settings.screenProfile) {
        BandScreenProfile.COMPACT -> 142.dp
        BandScreenProfile.STANDARD -> 158.dp
        BandScreenProfile.WIDE -> 174.dp
    }

    Box(contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            StrapEnd(width = 92.dp, height = 16.dp, isTop = true)
            Spacer(modifier = Modifier.height(238.dp))
            StrapEnd(width = 92.dp, height = 16.dp, isTop = false)
        }

        // Flush right-side button
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 4.dp)
                .width(5.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(listOf(brandStyle.bezelBorder, Color(0xFF252A2F)))
                )
        )

        Box(
            modifier = Modifier
                .width(bezelWidth)
                .height(246.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(brandStyle.bezelHighlights))
                .border(1.dp, brandStyle.bezelBorder.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(BandScreen)
            ) {
                NotificationCardContent(
                    currentClock = currentClock,
                    formatted = formatted,
                    matrix = matrix,
                    instruction = instruction,
                    settings = settings,
                    strings = strings,
                    brandStyle = brandStyle,
                    horizontalPadding = 12,
                    verticalPadding = 10,
                    arrowSizeDp = 84,
                    centered = false
                )
                GlassSheenOverlay()
            }
        }
    }
}

@Composable
private fun SquareWatchNotifChassis(
    currentClock: String,
    formatted: FormattedBandNotification,
    matrix: List<String>,
    instruction: NavigationInstruction,
    settings: AppSettings,
    strings: AppStrings,
    brandStyle: BrandVisualStyle
) {
    Box(contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            StrapEnd(width = 106.dp, height = 18.dp, isTop = true)
            Spacer(modifier = Modifier.height(216.dp))
            StrapEnd(width = 106.dp, height = 18.dp, isTop = false)
        }

        // Rotating crown on right edge
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 6.dp, y = (-26).dp)
                .width(9.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.verticalGradient(listOf(brandStyle.bezelBorder, Color(0xFF23282C), brandStyle.bezelHighlights.last()))
                )
                .border(0.7.dp, brandStyle.bezelBorder, RoundedCornerShape(4.dp))
        )

        Box(
            modifier = Modifier
                .width(204.dp)
                .height(228.dp)
                .clip(RoundedCornerShape(40.dp))
                .background(Brush.linearGradient(brandStyle.bezelHighlights))
                .border(1.2.dp, brandStyle.bezelBorder.copy(alpha = 0.72f), RoundedCornerShape(40.dp))
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(32.dp))
                    .background(BandScreen)
            ) {
                NotificationCardContent(
                    currentClock = currentClock,
                    formatted = formatted,
                    matrix = matrix,
                    instruction = instruction,
                    settings = settings,
                    strings = strings,
                    brandStyle = brandStyle,
                    horizontalPadding = 16,
                    verticalPadding = 12,
                    arrowSizeDp = 82,
                    centered = false
                )
                GlassSheenOverlay()
            }
        }
    }
}

@Composable
private fun RoundWatchNotifChassis(
    currentClock: String,
    formatted: FormattedBandNotification,
    matrix: List<String>,
    instruction: NavigationInstruction,
    settings: AppSettings,
    strings: AppStrings,
    brandStyle: BrandVisualStyle
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(258.dp)
    ) {
        Box(
            modifier = Modifier
                .size(248.dp)
                .offset(y = 4.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.30f), Color.Transparent))
                )
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.height(254.dp)
        ) {
            StrapEnd(width = 88.dp, height = 18.dp, isTop = true)
            StrapEnd(width = 88.dp, height = 18.dp, isTop = false)
        }

        // Crown + flat side pusher
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-5).dp, y = (-32).dp)
                .width(10.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.verticalGradient(listOf(brandStyle.bezelBorder, Color(0xFF282D30), brandStyle.bezelHighlights.last()))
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
                .background(Brush.verticalGradient(listOf(Color(0xFF454C50), Color(0xFF1F2326))))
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
                        .background(BandScreen)
                ) {
                    NotificationCardContent(
                        currentClock = currentClock,
                        formatted = formatted,
                        matrix = matrix,
                        instruction = instruction,
                        settings = settings,
                        strings = strings,
                        brandStyle = brandStyle,
                        horizontalPadding = 24,
                        verticalPadding = 16,
                        arrowSizeDp = 70,
                        centered = true
                    )
                    CircularGlassOverlay()
                }
            }
        }
    }
}

@Composable
private fun NotificationCardContent(
    currentClock: String,
    formatted: FormattedBandNotification,
    matrix: List<String>,
    instruction: NavigationInstruction,
    settings: AppSettings,
    strings: AppStrings,
    brandStyle: BrandVisualStyle,
    horizontalPadding: Int,
    verticalPadding: Int,
    arrowSizeDp: Int,
    centered: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPadding.dp, vertical = verticalPadding.dp),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        if (centered) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(brandStyle.accentDot)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = currentClock,
                    color = BandTextSecondary,
                    fontSize = 9.sp
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currentClock,
                    color = BandTextSecondary,
                    fontSize = 9.sp
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(brandStyle.accentDot)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(if (centered) 24.dp else 28.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(listOf(brandStyle.badgeInner, brandStyle.badgeOuter))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChatBubble,
                contentDescription = null,
                tint = Color(0xFFF3F4F6),
                modifier = Modifier.size(if (centered) 12.dp else 14.dp)
            )
        }

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = formatted.title,
            color = BandTextPrimary,
            fontSize = if (centered) 11.sp else 11.5.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart
        ) {
            when (settings.arrowStyle) {
                ArrowStyle.COMPACT_UNICODE, ArrowStyle.STANDARD_ARROW, ArrowStyle.ASCII_SIMPLE -> {
                    Text(
                        text = formatted.arrowBlock,
                        color = BandTextPrimary,
                        fontSize = if (formatted.arrowBlock.length > 1) 30.sp else 44.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ArrowStyle.TEXT_ONLY -> {
                    Text(
                        text = formatted.streetLine ?: formatted.title,
                        color = BandTextPrimary,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ArrowStyle.GEOMETRIC_BLOCKS, ArrowStyle.SOLID_PIXEL, ArrowStyle.MONO_DOT_GRID -> {
                    GeometricArrowCanvas(
                        matrix = matrix,
                        color = BandTextPrimary,
                        modifier = Modifier
                            .size(arrowSizeDp.dp)
                            .padding(start = if (centered) 0.dp else 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (formatted.streetLine != null) {
            Text(
                text = formatted.streetLine,
                color = BandTextPrimary,
                fontSize = if (centered) 11.5.sp else 12.5.sp,
                lineHeight = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = if (centered) 1 else settings.screenProfile.streetMaxLines,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (settings.showEta && !instruction.etaText.isNullOrBlank()) {
            Text(
                text = instruction.etaText,
                color = BandTextSecondary,
                fontSize = 9.sp,
                maxLines = 1,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = strings.justNow,
            color = BandTextSecondary,
            fontSize = 9.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StrapEnd(width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp, isTop: Boolean) {
    val shape = if (isTop) {
        RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
    } else {
        RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
    }
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF14171A), Color(0xFF23282D), Color(0xFF14171A))
                )
            )
    )
}

@Composable
private fun GlassSheenOverlay() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent))
            )
    )
}

@Composable
private fun CircularGlassOverlay() {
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
            size = Size(size.width - 28f, size.height - 28f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                0.78f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.42f)
            ),
            radius = r
        )
    }
}

@Composable
private fun GeometricArrowCanvas(
    matrix: List<String>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val rows = matrix.size.coerceAtLeast(1)
        val cols = matrix.maxOfOrNull { it.length }?.coerceAtLeast(1) ?: 1
        val gap = size.minDimension * 0.032f
        val cellW = (size.width - gap * (cols - 1)) / cols
        val cellH = (size.height - gap * (rows - 1)) / rows
        val cell = minOf(cellW, cellH)
        val gridW = cell * cols + gap * (cols - 1)
        val gridH = cell * rows + gap * (rows - 1)
        val offsetX = (size.width - gridW) / 2f
        val offsetY = (size.height - gridH) / 2f

        matrix.forEachIndexed { r, row ->
            row.forEachIndexed { c, ch ->
                val x = offsetX + c * (cell + gap)
                val y = offsetY + r * (cell + gap)
                when (ch) {
                    '■' -> drawRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(cell, cell)
                    )
                    '◢' -> drawPath(
                        Path().apply {
                            moveTo(x + cell, y)
                            lineTo(x + cell, y + cell)
                            lineTo(x, y + cell)
                            close()
                        },
                        color
                    )
                    '◣' -> drawPath(
                        Path().apply {
                            moveTo(x, y)
                            lineTo(x + cell, y + cell)
                            lineTo(x, y + cell)
                            close()
                        },
                        color
                    )
                    '◤' -> drawPath(
                        Path().apply {
                            moveTo(x, y)
                            lineTo(x + cell, y)
                            lineTo(x, y + cell)
                            close()
                        },
                        color
                    )
                    '◥' -> drawPath(
                        Path().apply {
                            moveTo(x, y)
                            lineTo(x + cell, y)
                            lineTo(x + cell, y + cell)
                            close()
                        },
                        color
                    )
                    '▼' -> drawPath(
                        Path().apply {
                            moveTo(x, y)
                            lineTo(x + cell, y)
                            lineTo(x + cell / 2f, y + cell)
                            close()
                        },
                        color
                    )
                    else -> Unit
                }
            }
        }
    }
}
