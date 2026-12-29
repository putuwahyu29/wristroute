package com.awd.wristroute.wear.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
 * Ultra-lightweight standalone OpenStreetMap tile loader for Wear OS watches
 * (no osmdroid bloat). Renders real street map tiles around the watch's own GPS
 * fix using a bounded cache inside `cacheDir/osm_tiles`.
 */
object WearOsmTileLoader {

    private const val TILE_SIZE = 256
    private const val MAX_CACHE_FILES = 40
    private const val USER_AGENT = "WristRouteWear/1.0.1 (Wear OS Standalone Map)"

    suspend fun loadMapAround(
        context: Context,
        point: WatchGeoPoint,
        zoom: Int = 15,
        sizePx: Int = 280
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.parseColor("#08122B"))

            val cx = ((point.longitude + 180.0) / 360.0) * TILE_SIZE * (1 shl zoom)
            val clampedLat = max(-85.0511, min(85.0511, point.latitude))
            val rad = clampedLat * PI / 180.0
            val cy = (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * TILE_SIZE * (1 shl zoom)

            val topLeftX = cx - sizePx / 2.0
            val topLeftY = cy - sizePx / 2.0

            val minTx = floor(topLeftX / TILE_SIZE).toInt()
            val maxTx = floor((topLeftX + sizePx) / TILE_SIZE).toInt()
            val minTy = floor(topLeftY / TILE_SIZE).toInt()
            val maxTy = floor((topLeftY + sizePx) / TILE_SIZE).toInt()
            val maxIdx = (1 shl zoom) - 1

            val darkPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(
                    ColorMatrix(
                        floatArrayOf(
                            -0.88f, 0f, 0f, 0f, 228f,
                            0f, -0.86f, 0f, 0f, 232f,
                            0f, 0f, -0.82f, 0f, 228f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }

            val cacheDir = File(context.cacheDir, "osm_tiles").apply { mkdirs() }
            var drewAny = false

            for (tx in minTx..maxTx) {
                for (ty in minTy..maxTy) {
                    if (ty < 0 || ty > maxIdx) continue
                    val wx = ((tx % (maxIdx + 1)) + (maxIdx + 1)) % (maxIdx + 1)
                    val tile = fetchTile(cacheDir, zoom, wx, ty)
                    if (tile != null) {
                        canvas.drawBitmap(
                            tile,
                            (tx * TILE_SIZE - topLeftX).toFloat(),
                            (ty * TILE_SIZE - topLeftY).toFloat(),
                            darkPaint
                        )
                        tile.recycle()
                        drewAny = true
                    }
                }
            }

            if (!drewAny) {
                bitmap.recycle()
                return@runCatching null
            }

            // Draw current watch GPS dot cleanly in center
            val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22D3EE") }
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, 9f, dot)
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, 9f, ring)

            val files = cacheDir.listFiles()
            if (files != null && files.size > MAX_CACHE_FILES) {
                files.sortedBy { it.lastModified() }
                    .take(files.size - MAX_CACHE_FILES)
                    .forEach { it.delete() }
            }
            bitmap
        }.getOrNull()
    }

    private fun fetchTile(cacheDir: File, z: Int, x: Int, y: Int): Bitmap? {
        val file = File(cacheDir, "${z}_${x}_${y}.png")
        if (file.exists() && file.length() > 0L) {
            return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
        }
        return runCatching {
            val conn = (URL("https://tile.openstreetmap.org/$z/$x/$y.png").openConnection() as HttpURLConnection).apply {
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
}
