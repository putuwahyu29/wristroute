package com.awd.wristroute.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.awd.wristroute.gpx.GeoPoint
import com.awd.wristroute.gpx.GpxRoute
import com.awd.wristroute.ui.i18n.AppStrings
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint as OsmGeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File

enum class MapPinTarget {
    START,
    END
}

private class OsmMapHolder(
    val mapView: MapView,
    val casingLine: Polyline,
    val routeLine: Polyline,
    val startMarker: Marker,
    val endMarker: Marker
) {
    var lastDarkMode: Boolean? = null
    var lastRouteId: Long = -1L
    var detached: Boolean = false
}

/**
 * Crash-proof, lightweight OpenStreetMap card.
 *
 * Key stability fixes vs naive Compose AndroidView usage:
 *  - Lives outside LazyColumn so scrolling never triggers onDetach().
 *  - Allocates overlays ONCE inside factory; update only mutates properties (never overlays.clear()).
 *  - Dispatches tap events via mapView.post {} so Compose state never mutates during touch iteration.
 *  - Downsamples long route polylines to <=350 points for smooth rendering while keeping full GPX data.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun OsmRouteMapCard(
    strings: AppStrings,
    isDarkTheme: Boolean,
    pinTarget: MapPinTarget,
    startPoint: GeoPoint?,
    endPoint: GeoPoint?,
    route: GpxRoute?,
    onPinTargetChange: (MapPinTarget) -> Unit,
    onMapTap: (GeoPoint) -> Unit,
    onRequestMyLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnMapTap by rememberUpdatedState(onMapTap)
    val darkTileFilter = remember { buildDarkTileFilter() }

    val startIcon = remember(context) { createPinDrawable(context, 0xFF16A34A.toInt()) }
    val endIcon = remember(context) { createPinDrawable(context, 0xFFDC2626.toInt()) }

    val holder = remember(context) {
        initOsmdroidLightweight(context)
        val map = MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            // Keep false so high-DPI phones don't allocate 2-3x tile bitmaps and stall
            isTilesScaledToDpi = false
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 19.0
            controller.setZoom(13.0)
            controller.setCenter(OsmGeoPoint(-6.175392, 106.827153))

            setOnTouchListener { v, event ->
                val disallow = event.actionMasked != MotionEvent.ACTION_UP &&
                    event.actionMasked != MotionEvent.ACTION_CANCEL
                v.parent?.requestDisallowInterceptTouchEvent(disallow)
                false
            }
        }

        val tapOverlay = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: OsmGeoPoint): Boolean {
                val tapped = GeoPoint(p.latitude, p.longitude)
                // Defer state mutation until touch dispatch loop exits to prevent ConcurrentModificationException
                map.post { currentOnMapTap(tapped) }
                return true
            }

            override fun longPressHelper(p: OsmGeoPoint): Boolean = false
        })

        val casing = Polyline(map).apply {
            outlinePaint.strokeWidth = 12f
            isEnabled = false
        }
        val routeLine = Polyline(map).apply {
            outlinePaint.strokeWidth = 7.5f
            isEnabled = false
        }
        val startMarker = Marker(map).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = startIcon
            setInfoWindow(null)
            isEnabled = false
        }
        val endMarker = Marker(map).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = endIcon
            setInfoWindow(null)
            isEnabled = false
        }

        map.overlays.add(tapOverlay)
        map.overlays.add(casing)
        map.overlays.add(routeLine)
        map.overlays.add(startMarker)
        map.overlays.add(endMarker)

        OsmMapHolder(
            mapView = map,
            casingLine = casing,
            routeLine = routeLine,
            startMarker = startMarker,
            endMarker = endMarker
        )
    }

    var mapInitialized by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, holder) {
        val observer = LifecycleEventObserver { _, event ->
            if (holder.detached) return@LifecycleEventObserver
            runCatching {
                when (event) {
                    Lifecycle.Event.ON_RESUME -> holder.mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> holder.mapView.onPause()
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        runCatching { holder.mapView.onResume() }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (!holder.detached) {
                holder.detached = true
                runCatching {
                    holder.mapView.onPause()
                    holder.mapView.onDetach()
                }
            }
        }
    }

    val fitToContent: () -> Unit = {
        if (!holder.detached) {
            val points = buildList {
                route?.trackPoints?.let { pts ->
                    downsample(pts, 200).forEach { add(OsmGeoPoint(it.latitude, it.longitude)) }
                }
                if (isEmpty()) {
                    startPoint?.let { add(OsmGeoPoint(it.latitude, it.longitude)) }
                    endPoint?.let { add(OsmGeoPoint(it.latitude, it.longitude)) }
                }
            }
            holder.mapView.post {
                if (holder.detached) return@post
                runCatching {
                    when {
                        points.size >= 2 -> {
                            val box = BoundingBox.fromGeoPointsSafe(points)
                            holder.mapView.zoomToBoundingBox(box, true, 72)
                        }
                        points.size == 1 -> {
                            holder.mapView.controller.animateTo(points.first(), 15.0, 280L)
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(route?.createdAtMillis) {
        if (route != null && route.trackPoints.size >= 2) {
            fitToContent()
        }
    }

    LaunchedEffect(startPoint, mapInitialized) {
        if (mapInitialized && startPoint != null && route == null) {
            holder.mapView.post {
                if (!holder.detached) {
                    runCatching {
                        holder.mapView.controller.animateTo(
                            OsmGeoPoint(startPoint.latitude, startPoint.longitude),
                            maxOf(holder.mapView.zoomLevelDouble, 14.0),
                            250L
                        )
                    }
                }
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                MapPinTarget.entries.forEachIndexed { index, target ->
                    val label = if (target == MapPinTarget.START) {
                        strings.mapPickStart
                    } else {
                        strings.mapPickEnd
                    }
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = MapPinTarget.entries.size
                        ),
                        onClick = { onPinTargetChange(target) },
                        selected = pinTarget == target
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(225.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                AndroidView(
                    factory = {
                        mapInitialized = true
                        holder.mapView
                    },
                    modifier = Modifier.fillMaxSize(),
                    update = { map ->
                        if (holder.detached) return@AndroidView
                        runCatching {
                            if (holder.lastDarkMode != isDarkTheme) {
                                map.overlayManager.tilesOverlay.setColorFilter(
                                    if (isDarkTheme) darkTileFilter else null
                                )
                                holder.casingLine.outlinePaint.color =
                                    if (isDarkTheme) 0xFF0E1213.toInt() else 0xFFFFFFFF.toInt()
                                holder.routeLine.outlinePaint.color =
                                    if (isDarkTheme) 0xFF22D3EE.toInt() else 0xFF0369A1.toInt()
                                holder.lastDarkMode = isDarkTheme
                            }

                            val routeKey = route?.createdAtMillis ?: -1L
                            if (holder.lastRouteId != routeKey) {
                                holder.lastRouteId = routeKey
                                if (route != null && route.trackPoints.size >= 2) {
                                    val sampled = downsample(route.trackPoints, 350)
                                        .map { OsmGeoPoint(it.latitude, it.longitude) }
                                    holder.casingLine.setPoints(sampled)
                                    holder.routeLine.setPoints(sampled)
                                    holder.casingLine.isEnabled = true
                                    holder.routeLine.isEnabled = true
                                } else {
                                    holder.casingLine.isEnabled = false
                                    holder.routeLine.isEnabled = false
                                }
                            }

                            val effStart = startPoint ?: route?.start
                            if (effStart != null) {
                                holder.startMarker.position =
                                    OsmGeoPoint(effStart.latitude, effStart.longitude)
                                holder.startMarker.isEnabled = true
                            } else {
                                holder.startMarker.isEnabled = false
                            }

                            val effEnd = endPoint ?: route?.end
                            if (effEnd != null) {
                                holder.endMarker.position =
                                    OsmGeoPoint(effEnd.latitude, effEnd.longitude)
                                holder.endMarker.isEnabled = true
                            } else {
                                holder.endMarker.isEnabled = false
                            }

                            map.postInvalidate()
                        }
                    }
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "© OpenStreetMap",
                        color = Color.White,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = onRequestMyLocation,
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = strings.gpxMyLocation,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (route != null || (startPoint != null && endPoint != null)) {
                        SmallFloatingActionButton(
                            onClick = fitToContent,
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FitScreen,
                                contentDescription = strings.mapFitRoute,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    SmallFloatingActionButton(
                        onClick = { if (!holder.detached) runCatching { holder.mapView.controller.zoomIn() } },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Zoom in",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    SmallFloatingActionButton(
                        onClick = { if (!holder.detached) runCatching { holder.mapView.controller.zoomOut() } },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Zoom out",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun downsample(points: List<GeoPoint>, maxPoints: Int): List<GeoPoint> {
    if (points.size <= maxPoints) return points
    val step = (points.size - 1).toDouble() / (maxPoints - 1)
    return List(maxPoints) { idx ->
        points[(idx * step).toInt().coerceIn(0, points.lastIndex)]
    }
}

private fun initOsmdroidLightweight(context: Context) {
    runCatching {
        val config = Configuration.getInstance()
        val cacheRoot = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        config.osmdroidBasePath = cacheRoot
        config.osmdroidTileCache = File(cacheRoot, "tiles").apply { mkdirs() }
        config.userAgentValue = "WristRoute/${com.awd.wristroute.BuildConfig.VERSION_NAME} (${context.packageName})"
        config.isDebugMode = false
        config.tileFileSystemCacheMaxBytes = 20L * 1024L * 1024L
        config.tileFileSystemCacheTrimBytes = 15L * 1024L * 1024L
        config.tileDownloadThreads = 2
    }
}

private fun buildDarkTileFilter(): ColorMatrixColorFilter {
    val matrix = ColorMatrix(
        floatArrayOf(
            -0.88f, 0f, 0f, 0f, 228f,
            0f, -0.86f, 0f, 0f, 232f,
            0f, 0f, -0.82f, 0f, 228f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    return ColorMatrixColorFilter(matrix)
}

private fun createPinDrawable(context: Context, outerColor: Int): GradientDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (18f * density).toInt()
    val strokePx = (3f * density).toInt()
    return GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setSize(sizePx, sizePx)
        setColor(outerColor)
        setStroke(strokePx, Color.White.toArgb())
    }
}
