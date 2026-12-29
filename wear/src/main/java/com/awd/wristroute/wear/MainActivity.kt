package com.awd.wristroute.wear

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.awd.wristroute.wear.data.StandaloneGpsTracker
import com.awd.wristroute.wear.data.WatchGeoPoint
import com.awd.wristroute.wear.data.WearDataStore
import com.awd.wristroute.wear.data.WearNavState
import com.awd.wristroute.wear.data.WearOsmTileLoader
import com.awd.wristroute.wear.ui.WearTurnArrowCanvas
import kotlinx.coroutines.launch
import kotlin.math.cos

private val WristBg = Color(0xFF060F26)
private val WristSpruce = Color(0xFF22D3EE)
private val WristBone = Color(0xFFF2F7FF)
private val WristMuted = Color(0xFF9FB6D4)
private val WristHairline = Color(0xFF1D2F52)
private val Modes = listOf("text", "hud", "map")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            MaterialTheme {
                WristRouteWearScreen()
            }
        }
    }
}

@Composable
private fun WristRouteWearScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val navState by WearDataStore.state.collectAsStateWithLifecycle()
    val mapBitmap by WearDataStore.mapBitmap.collectAsStateWithLifecycle()
    val mapFrameAtMillis by WearDataStore.mapFrameAtMillis.collectAsStateWithLifecycle()
    val routePoints by WearDataStore.routePoints.collectAsStateWithLifecycle()
    val routeManeuvers by WearDataStore.routeManeuvers.collectAsStateWithLifecycle()

    var standaloneGpsEnabled by remember { mutableStateOf(false) }
    var ambientMode by remember { mutableStateOf(false) }
    var liveGpsPoint by remember { mutableStateOf<WatchGeoPoint?>(null) }
    var gpsBearing by remember { mutableFloatStateOf(0f) }
    var lastTilePoint by remember { mutableStateOf<WatchGeoPoint?>(null) }
    var lastRotaryMs by remember { mutableLongStateOf(0L) }
    var currentManeuverIdx by remember { androidx.compose.runtime.mutableIntStateOf(0) }

    LaunchedEffect(routeManeuvers) {
        currentManeuverIdx = 0
    }

    val gpsTracker = remember {
        StandaloneGpsTracker(context) { point, speedKmh, bearingDeg ->
            liveGpsPoint = point
            gpsBearing = bearingDeg
            val current = WearDataStore.state.value
            if (!current.isLive) {
                val maneuvers = WearDataStore.routeManeuvers.value
                if (maneuvers.isNotEmpty()) {
                    var idx = currentManeuverIdx.coerceIn(0, maneuvers.lastIndex)
                    var distM = StandaloneGpsTracker.distanceMeters(point, maneuvers[idx].point)
                    while (distM < 25.0 && idx < maneuvers.lastIndex) {
                        idx += 1
                        distM = StandaloneGpsTracker.distanceMeters(point, maneuvers[idx].point)
                    }
                    currentManeuverIdx = idx
                    val nextCue = maneuvers[idx]
                    val distLabel = if (distM >= 1000.0) {
                        String.format(java.util.Locale.US, "%.1f km", distM / 1000.0)
                    } else {
                        "${distM.toInt()} m"
                    }
                    WearDataStore.updateState(
                        current.copy(
                            source = "wristroute",
                            direction = nextCue.direction,
                            distanceText = distLabel,
                            streetName = nextCue.streetName.ifBlank {
                                String.format(
                                    java.util.Locale.US,
                                    "%.4f, %.4f",
                                    point.latitude,
                                    point.longitude
                                )
                            },
                            speedKmh = speedKmh,
                            etaText = "GPX Mandiri"
                        )
                    )
                } else {
                    WearDataStore.updateState(
                        current.copy(
                            speedKmh = speedKmh,
                            streetName = String.format(
                                java.util.Locale.US,
                                "%.4f, %.4f",
                                point.latitude,
                                point.longitude
                            ),
                            etaText = "GPS Mandiri"
                        )
                    )
                }
                // Fetch real OpenStreetMap tiles when standalone and moved >= 40 m
                val prev = lastTilePoint
                val moved = prev == null || StandaloneGpsTracker.distanceMeters(prev, point) >= 40.0
                if (moved) {
                    lastTilePoint = point
                    scope.launch {
                        WearOsmTileLoader.loadMapAround(context, point)?.let { bmp ->
                            WearDataStore.updateMap(bmp)
                        }
                    }
                }
            } else {
                WearDataStore.updateState(current.copy(speedKmh = speedKmh))
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            standaloneGpsEnabled = gpsTracker.start()
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    DisposableEffect(standaloneGpsEnabled) {
        if (standaloneGpsEnabled) {
            gpsTracker.start()
        } else {
            gpsTracker.stop()
        }
        onDispose { gpsTracker.stop() }
    }

    val toggleStandaloneGps: () -> Unit = {
        if (standaloneGpsEnabled) {
            standaloneGpsEnabled = false
        } else {
            val hasFine = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (hasFine || hasCoarse) {
                standaloneGpsEnabled = gpsTracker.start()
            } else {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    val cycleMode: (Int) -> Unit = { delta ->
        val cur = Modes.indexOf(navState.mode).coerceAtLeast(0)
        val next = (cur + delta + Modes.size) % Modes.size
        WearDataStore.updateMode(Modes[next])
    }

    Scaffold(
        timeText = {
            if (navState.mode != "map" || ambientMode) {
                TimeText()
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (ambientMode) Color.Black else WristBg)
                .focusRequester(focusRequester)
                .focusable()
                .onRotaryScrollEvent { event ->
                    val now = System.currentTimeMillis()
                    if (now - lastRotaryMs > 280L) {
                        lastRotaryMs = now
                        val delta = if (event.verticalScrollPixels >= 0f) 1 else -1
                        cycleMode(delta)
                    }
                    true
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (ambientMode) ambientMode = false else cycleMode(1)
                    }
                )
        ) {
            if (ambientMode) {
                WearAmbientFace(navState)
            } else {
                when (navState.mode) {
                    "text" -> WearEditorialTextFace(
                        state = navState,
                        gpsEnabled = standaloneGpsEnabled,
                        onToggleGps = toggleStandaloneGps,
                        onEnterAmbient = { ambientMode = true }
                    )
                    "map" -> WearCartographicMapFace(
                        state = navState,
                        mapBitmap = mapBitmap,
                        mapFrameAtMillis = mapFrameAtMillis,
                        routePoints = routePoints,
                        gpsPoint = liveGpsPoint,
                        bearingDeg = gpsBearing,
                        gpsEnabled = standaloneGpsEnabled,
                        onToggleGps = toggleStandaloneGps,
                        onEnterAmbient = { ambientMode = true }
                    )
                    else -> WearMinimalHudFace(
                        state = navState,
                        gpsEnabled = standaloneGpsEnabled,
                        onToggleGps = toggleStandaloneGps,
                        onEnterAmbient = { ambientMode = true }
                    )
                }
            }
        }
    }
}

@Composable
private fun WearAmbientFace(state: WearNavState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        WearTurnArrowCanvas(
            direction = state.direction,
            color = Color(0xFFA8BCD8),
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = state.distanceText,
            color = Color(0xFFA8BCD8),
            fontSize = 28.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = state.shortDirLabel(),
            color = Color(0xFF7C97B5),
            fontSize = 11.sp,
            letterSpacing = 1.sp
        )
    }
}

@Composable
private fun WatchMiniChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) WristSpruce.copy(alpha = 0.2f) else WristHairline)
            .border(1.dp, if (active) WristSpruce else WristHairline, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = if (active) WristSpruce else WristMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun WearEditorialTextFace(
    state: WearNavState,
    gpsEnabled: Boolean,
    onToggleGps: () -> Unit,
    onEnterAmbient: () -> Unit
) {
    val parts = state.distanceText.trim().split(Regex("\\s+"))
    val num = parts.firstOrNull().orEmpty().ifEmpty { "—" }
    val unit = if (parts.size >= 2) parts[1] else ""

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(WristSpruce.copy(alpha = 0.14f))
                        .border(1.dp, WristSpruce.copy(alpha = 0.4f), CircleShape)
                ) {
                    WearTurnArrowCanvas(
                        direction = state.direction,
                        color = WristSpruce,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = num,
                        color = WristBone,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (unit.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = unit,
                            color = WristMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .height(1.dp)
                    .background(WristHairline)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = state.streetName.ifEmpty { state.shortDirLabel() },
                color = WristBone,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WatchMiniChip(label = if (gpsEnabled) "GPS ON" else "GPS", active = gpsEnabled, onClick = onToggleGps)
            WatchMiniChip(label = "AOD", active = false, onClick = onEnterAmbient)
        }
    }
}

@Composable
private fun WearMinimalHudFace(
    state: WearNavState,
    gpsEnabled: Boolean,
    onToggleGps: () -> Unit,
    onEnterAmbient: () -> Unit
) {
    val meters = state.distanceMetersApprox()
    val filledSegments = when {
        meters <= 50 -> 5
        meters <= 100 -> 4
        meters <= 200 -> 3
        meters <= 500 -> 2
        else -> 1
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = state.shortDirLabel(),
            color = WristMuted,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(top = 8.dp)
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            WearTurnArrowCanvas(
                direction = state.direction,
                color = WristBone,
                modifier = Modifier.size(46.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = state.distanceText,
                color = WristBone,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(7.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.width(114.dp)
            ) {
                for (seg in 1..5) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (seg <= filledSegments) WristSpruce else WristHairline)
                    )
                }
            }
            if (state.streetName.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.streetName,
                    color = Color(0xFFD6E4F5),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "${if (state.speedKmh > 0) state.speedKmh else "—"} km/h",
                color = WristBone,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            WatchMiniChip(label = if (gpsEnabled) "GPS ON" else "GPS", active = gpsEnabled, onClick = onToggleGps)
            WatchMiniChip(label = "AOD", active = false, onClick = onEnterAmbient)
        }
    }
}

@Composable
private fun WearCartographicMapFace(
    state: WearNavState,
    mapBitmap: android.graphics.Bitmap?,
    mapFrameAtMillis: Long = 0L,
    routePoints: List<WatchGeoPoint>,
    gpsPoint: WatchGeoPoint?,
    bearingDeg: Float,
    gpsEnabled: Boolean,
    onToggleGps: () -> Unit,
    onEnterAmbient: () -> Unit
) {
    val hasLiveRoute = routePoints.size >= 2

    Box(modifier = Modifier.fillMaxSize()) {
        if (mapBitmap != null) {
            Image(
                bitmap = mapBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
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
        }

        // Heading-up route polyline overlay when GPX route was synced and GPS fix exists
        if (hasLiveRoute && gpsPoint != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val metersPerPx = 2.6
                val latCos = cos(Math.toRadians(gpsPoint.latitude)).coerceAtLeast(0.2)

                rotate(degrees = -bearingDeg, pivot = Offset(cx, cy)) {
                    val path = Path()
                    routePoints.forEachIndexed { idx, pt ->
                        val dxMeters = (pt.longitude - gpsPoint.longitude) * 111_320.0 * latCos
                        val dyMeters = (gpsPoint.latitude - pt.latitude) * 110_540.0
                        val px = (cx + dxMeters / metersPerPx).toFloat()
                        val py = (cy + dyMeters / metersPerPx).toFloat()
                        if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawPath(
                        path = path,
                        color = Color(0xE60A0C0D),
                        style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = path,
                        color = WristSpruce,
                        style = Stroke(width = 6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Centered heading puck pointing UP (direction of travel)
                drawCircle(WristSpruce.copy(alpha = 0.25f), radius = 16f, center = Offset(cx, cy))
                val puck = Path().apply {
                    moveTo(cx, cy - 10f)
                    lineTo(cx + 8f, cy + 8f)
                    lineTo(cx, cy + 4f)
                    lineTo(cx - 8f, cy + 8f)
                    close()
                }
                drawPath(puck, Color.White, style = Stroke(width = 3f))
                drawPath(puck, WristSpruce)
            }
        }

        // Top compact maneuver capsule
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xE80A0C0D))
                .border(1.dp, WristHairline, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            WearTurnArrowCanvas(
                direction = state.direction,
                color = WristSpruce,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = state.distanceText,
                color = WristBone,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Stale frame marker: frames should arrive every few seconds in
        // MAP mode; older than 10 s means the phone link is quiet.
        var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(mapFrameAtMillis) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                kotlinx.coroutines.delay(1_000L)
            }
        }
        if (mapBitmap != null && mapFrameAtMillis > 0L &&
            nowMillis - mapFrameAtMillis > 10_000L
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xE60E3A5C))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "BASI",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Bottom controls & street pill
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WatchMiniChip(label = if (gpsEnabled) "GPS ON" else "GPS", active = gpsEnabled, onClick = onToggleGps)
                WatchMiniChip(label = "AOD", active = false, onClick = onEnterAmbient)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xE60A0C0D))
                    .border(0.8.dp, WristHairline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = state.streetName.ifEmpty { state.shortDirLabel() },
                    color = WristBone,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
