package com.awd.wristroute.watch

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import com.awd.wristroute.gpx.GeoPoint
import com.awd.wristroute.gpx.GpxRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.tan

/**
 * Stitches real OpenStreetMap raster tiles (256x256) into a compact 280x280 PNG
 * with a matte dark-slate filter and the WristRoute spruce-teal route polyline.
 * Reuses a bounded disk cache inside `cacheDir/osm_watch_tiles` so it stays light
 * and fast for both the in-app watch preview and Bluetooth watch transfers.
 */
object OsmTileHelper {

    private const val TILE_SIZE = 256
    private const val USER_AGENT = "WristRoute/1.0.1 (Android Watch Map Snapshot)"
    private const val MAX_CACHE_FILES = 80

    suspend fun renderRealOsmSnapshot(
        context: Context,
        route: GpxRoute?,
        focusPoint: GeoPoint? = null,
        sizePx: Int = 280
    ): ByteArray = withContext(Dispatchers.IO) {
        val rawPts = route?.trackPoints.orEmpty()
        val points = if (rawPts.size > 250) {
            val step = (rawPts.size - 1).toDouble() / 249.0
            List(250) { idx -> rawPts[(idx * step).toInt().coerceIn(0, rawPts.lastIndex)] }
        } else {
            rawPts
        }

        val centerLat: Double
        val centerLon: Double
        val zoom: Int

        if (points.size >= 2) {
            val minLat = points.minOf { it.latitude }
            val maxLat = points.maxOf { it.latitude }
            val minLon = points.minOf { it.longitude }
            val maxLon = points.maxOf { it.longitude }
            centerLat = (minLat + maxLat) / 2.0
            centerLon = (minLon + maxLon) / 2.0
            zoom = chooseZoomForBounds(minLat, maxLat, minLon, maxLon, sizePx)
        } else {
            val pt = focusPoint ?: GeoPoint(-6.175392, 106.827153)
            centerLat = pt.latitude
            centerLon = pt.longitude
            zoom = 15
        }

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#08122B"))

        val centerPxX = lonToWorldX(centerLon, zoom)
        val centerPxY = latToWorldY(centerLat, zoom)
        val topLeftX = centerPxX - sizePx / 2.0
        val topLeftY = centerPxY - sizePx / 2.0

        val minTileX = floor(topLeftX / TILE_SIZE).toInt()
        val maxTileX = floor((topLeftX + sizePx) / TILE_SIZE).toInt()
        val minTileY = floor(topLeftY / TILE_SIZE).toInt()
        val maxTileY = floor((topLeftY + sizePx) / TILE_SIZE).toInt()

        val maxIdx = (1 shl zoom) - 1
        val darkPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = buildDarkTileFilter()
        }

        val cacheDir = File(context.cacheDir, "osm_watch_tiles").apply { mkdirs() }
        var drewAnyTile = false

        for (tx in minTileX..maxTileX) {
            for (ty in minTileY..maxTileY) {
                if (ty < 0 || ty > maxIdx) continue
                val wrappedX = ((tx % (maxIdx + 1)) + (maxIdx + 1)) % (maxIdx + 1)
                val tileBmp = fetchOrLoadTile(cacheDir, zoom, wrappedX, ty)
                if (tileBmp != null) {
                    val drawX = (tx * TILE_SIZE - topLeftX).toFloat()
                    val drawY = (ty * TILE_SIZE - topLeftY).toFloat()
                    canvas.drawBitmap(tileBmp, drawX, drawY, darkPaint)
                    tileBmp.recycle()
                    drewAnyTile = true
                }
            }
        }

        // Subtle fallback grid only if offline and tile wasn't cached
        if (!drewAnyTile) {
            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#16264F")
                strokeWidth = 1.5f
            }
            val step = sizePx / 6f
            for (i in 1 until 6) {
                val p = i * step
                canvas.drawLine(p, 0f, p, sizePx.toFloat(), gridPaint)
                canvas.drawLine(0f, p, sizePx.toFloat(), p, gridPaint)
            }
        }

        // Overlay real aligned route polyline on top of OSM tiles
        if (points.size >= 2) {
            val path = Path()
            val fx = (lonToWorldX(points.first().longitude, zoom) - topLeftX).toFloat()
            val fy = (latToWorldY(points.first().latitude, zoom) - topLeftY).toFloat()
            path.moveTo(fx, fy)
            for (i in 1 until points.size) {
                val px = (lonToWorldX(points[i].longitude, zoom) - topLeftX).toFloat()
                val py = (latToWorldY(points[i].latitude, zoom) - topLeftY).toFloat()
                path.lineTo(px, py)
            }

            val casing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E60A0C0D")
                style = Paint.Style.STROKE
                strokeWidth = 11f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#22D3EE")
                style = Paint.Style.STROKE
                strokeWidth = 6.5f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, casing)
            canvas.drawPath(path, line)

            val startPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#38BDF8") }
            val endPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EF4444") }
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            val ex = (lonToWorldX(points.last().longitude, zoom) - topLeftX).toFloat()
            val ey = (latToWorldY(points.last().latitude, zoom) - topLeftY).toFloat()
            canvas.drawCircle(fx, fy, 7.5f, startPaint)
            canvas.drawCircle(fx, fy, 7.5f, ringPaint)
            canvas.drawCircle(ex, ey, 7.5f, endPaint)
            canvas.drawCircle(ex, ey, 7.5f, ringPaint)
        } else {
            val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22D3EE") }
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, 8f, dot)
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, 8f, ring)
        }

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 86, out)
        bitmap.recycle()
        trimCacheIfNeeded(cacheDir)
        out.toByteArray()
    }

    /**
     * Heading-up frame around the rider for the watch: real OSM tiles
     * (cached) stitched north-up on an oversized canvas, route polyline and
     * rider puck drawn, then the whole bitmap rotated so travel direction
     * points up and cropped to [sizePx] with the rider below center.
     * Offline with no cached tiles it degrades to grid + route geometry.
     * Encoded under [com.awd.wristroute.nav.HeadingUpFrame.MAX_FRAME_BYTES].
     */
    suspend fun renderHeadingUpFrame(
        context: Context,
        route: GpxRoute?,
        userPoint: GeoPoint,
        bearingDegrees: Double,
        speedKmh: Int = 0,
        sizePx: Int = com.awd.wristroute.nav.HeadingUpFrame.FRAME_SIZE_PX
    ): ByteArray = withContext(Dispatchers.IO) {
        val zoom = com.awd.wristroute.nav.HeadingUpFrame.zoomForSpeed(speedKmh)
        val srcSize = com.awd.wristroute.nav.HeadingUpFrame.sourceSizePx(sizePx)
        val src = Bitmap.createBitmap(srcSize, srcSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(src)
        canvas.drawColor(Color.parseColor("#08122B"))

        val centerPxX = lonToWorldX(userPoint.longitude, zoom)
        val centerPxY = latToWorldY(userPoint.latitude, zoom)
        val topLeftX = centerPxX - srcSize / 2.0
        val topLeftY = centerPxY - srcSize / 2.0
        val minTileX = floor(topLeftX / TILE_SIZE).toInt()
        val maxTileX = floor((topLeftX + srcSize) / TILE_SIZE).toInt()
        val minTileY = floor(topLeftY / TILE_SIZE).toInt()
        val maxTileY = floor((topLeftY + srcSize) / TILE_SIZE).toInt()
        val maxIdx = (1 shl zoom) - 1
        val darkPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = buildDarkTileFilter()
        }
        val cacheDir = File(context.cacheDir, "osm_watch_tiles").apply { mkdirs() }
        var drewAnyTile = false
        for (tx in minTileX..maxTileX) {
            for (ty in minTileY..maxTileY) {
                if (ty < 0 || ty > maxIdx) continue
                val wrappedX = ((tx % (maxIdx + 1)) + (maxIdx + 1)) % (maxIdx + 1)
                val tileBmp = fetchOrLoadTile(cacheDir, zoom, wrappedX, ty)
                if (tileBmp != null) {
                    canvas.drawBitmap(
                        tileBmp,
                        (tx * TILE_SIZE - topLeftX).toFloat(),
                        (ty * TILE_SIZE - topLeftY).toFloat(),
                        darkPaint
                    )
                    tileBmp.recycle()
                    drewAnyTile = true
                }
            }
        }
        if (!drewAnyTile) {
            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#16264F")
                strokeWidth = 1.5f
            }
            val step = srcSize / 8f
            for (i in 1 until 8) {
                val p = i * step
                canvas.drawLine(p, 0f, p, srcSize.toFloat(), gridPaint)
                canvas.drawLine(0f, p, srcSize.toFloat(), p, gridPaint)
            }
        }

        fun pxX(lon: Double) = (lonToWorldX(lon, zoom) - topLeftX).toFloat()
        fun pxY(lat: Double) = (latToWorldY(lat, zoom) - topLeftY).toFloat()

        val rawPts = route?.trackPoints.orEmpty()
        if (rawPts.size >= 2) {
            val path = Path()
            path.moveTo(pxX(rawPts.first().longitude), pxY(rawPts.first().latitude))
            for (i in 1 until rawPts.size) {
                path.lineTo(pxX(rawPts[i].longitude), pxY(rawPts[i].latitude))
            }
            val casing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E60A0C0D")
                style = Paint.Style.STROKE
                strokeWidth = 13f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#22D3EE")
                style = Paint.Style.STROKE
                strokeWidth = 8f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, casing)
            canvas.drawPath(path, line)
            val endPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#EF4444")
            }
            canvas.drawCircle(
                pxX(rawPts.last().longitude), pxY(rawPts.last().latitude), 9f, endPaint
            )
        }

        // Rider puck at source center; after rotation it points up.
        val cx = srcSize / 2f
        val cy = srcSize / 2f
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5522D3EE")
        }
        canvas.drawCircle(cx, cy, 20f, halo)
        val puck = Path().apply {
            moveTo(cx, cy - 14f)
            lineTo(cx + 10f, cy + 11f)
            lineTo(cx, cy + 5f)
            lineTo(cx - 10f, cy + 11f)
            close()
        }
        // Counter-rotate the puck so it ends up pointing up after the
        // whole-frame heading-up rotation below.
        canvas.save()
        canvas.rotate(
            com.awd.wristroute.nav.HeadingUpFrame.normalizeBearing(bearingDegrees).toFloat(),
            cx, cy
        )
        val puckFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
        }
        val puckStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawPath(puck, puckFill)
        canvas.drawPath(puck, puckStroke)
        canvas.restore()

        // Rotate north-up source into heading-up and crop, rider anchored
        // below center so the road ahead gets most of the frame.
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val outCanvas = Canvas(out)
        outCanvas.drawColor(Color.parseColor("#08122B"))
        val (anchorX, anchorY) =
            com.awd.wristroute.nav.HeadingUpFrame.userAnchor(sizePx)
        val matrix = android.graphics.Matrix().apply {
            postTranslate(-cx, -cy)
            postRotate(
                com.awd.wristroute.nav.HeadingUpFrame.rotationDegrees(bearingDegrees)
            )
            postTranslate(anchorX, anchorY)
        }
        outCanvas.drawBitmap(
            src, matrix,
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        )
        src.recycle()
        trimCacheIfNeeded(cacheDir)
        encodeCapped(out)
    }

    /** PNG first; shrink then JPEG until under the Bluetooth frame cap. */
    private fun encodeCapped(bitmap: Bitmap): ByteArray {
        val cap = com.awd.wristroute.nav.HeadingUpFrame.MAX_FRAME_BYTES
        var current = bitmap
        while (true) {
            val png = ByteArrayOutputStream().also {
                current.compress(Bitmap.CompressFormat.PNG, 90, it)
            }.toByteArray()
            if (png.size <= cap) {
                if (current !== bitmap) current.recycle()
                bitmap.recycle()
                return png
            }
            if (current.width > 200) {
                val smaller = Bitmap.createScaledBitmap(
                    current, (current.width * 0.8).toInt(),
                    (current.height * 0.8).toInt(), true
                )
                if (current !== bitmap) current.recycle()
                current = smaller
                continue
            }
            val jpeg = ByteArrayOutputStream().also {
                current.compress(Bitmap.CompressFormat.JPEG, 65, it)
            }.toByteArray()
            if (current !== bitmap) current.recycle()
            bitmap.recycle()
            return jpeg
        }
    }

    private fun fetchOrLoadTile(cacheDir: File, z: Int, x: Int, y: Int): Bitmap? {
        val file = File(cacheDir, "${z}_${x}_${y}.png")
        if (file.exists() && file.length() > 0L) {
            return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
        }
        return runCatching {
            val url = URL("https://tile.openstreetmap.org/$z/$x/$y.png")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                if (conn.responseCode in 200..299) {
                    val bytes = conn.inputStream.use { it.readBytes() }
                    file.writeBytes(bytes)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun trimCacheIfNeeded(cacheDir: File) {
        val files = cacheDir.listFiles() ?: return
        if (files.size <= MAX_CACHE_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_CACHE_FILES)
            .forEach { it.delete() }
    }

    private fun chooseZoomForBounds(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        sizePx: Int
    ): Int {
        val target = sizePx * 0.72
        for (z in 16 downTo 10) {
            val spanX = kotlin.math.abs(lonToWorldX(maxLon, z) - lonToWorldX(minLon, z))
            val spanY = kotlin.math.abs(latToWorldY(minLat, z) - latToWorldY(maxLat, z))
            if (max(spanX, spanY) <= target) return z
        }
        return 10
    }

    private fun lonToWorldX(lon: Double, zoom: Int): Double {
        return ((lon + 180.0) / 360.0) * TILE_SIZE * (1 shl zoom)
    }

    private fun latToWorldY(lat: Double, zoom: Int): Double {
        val clamped = max(-85.0511, min(85.0511, lat))
        val rad = clamped * PI / 180.0
        return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * TILE_SIZE * (1 shl zoom)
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
}
