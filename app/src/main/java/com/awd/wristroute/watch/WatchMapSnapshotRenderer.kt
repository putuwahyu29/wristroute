package com.awd.wristroute.watch

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.awd.wristroute.gpx.GeoPoint
import com.awd.wristroute.gpx.GpxRoute
import java.io.ByteArrayOutputStream

/**
 * Renders a lightweight circular-friendly 280x280 PNG route snapshot on the phone
 * so Bluetooth P2P transfer over Huawei Wear Engine stays tiny (~6-15 KB per frame).
 */
object WatchMapSnapshotRenderer {

    private const val SIZE_PX = 280

    fun renderPng(
        route: GpxRoute?,
        focusPoint: GeoPoint? = null,
        sizePx: Int = SIZE_PX
    ): ByteArray {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Matte charcoal OLED background
        canvas.drawColor(Color.parseColor("#08122B"))

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#16264F")
            strokeWidth = 1.5f
        }
        val step = sizePx / 6f
        for (i in 1 until 6) {
            val pos = i * step
            canvas.drawLine(pos, 0f, pos, sizePx.toFloat(), gridPaint)
            canvas.drawLine(0f, pos, sizePx.toFloat(), pos, gridPaint)
        }

        val rawPoints = route?.trackPoints.orEmpty()
        val points = if (rawPoints.size > 250) {
            val step = (rawPoints.size - 1).toDouble() / 249.0
            List(250) { idx -> rawPoints[(idx * step).toInt().coerceIn(0, rawPoints.lastIndex)] }
        } else {
            rawPoints
        }
        if (points.size >= 2) {
            val pad = sizePx * 0.16f
            val drawW = sizePx - pad * 2f
            val drawH = sizePx - pad * 2f

            val minLat = points.minOf { it.latitude }
            val maxLat = points.maxOf { it.latitude }
            val minLon = points.minOf { it.longitude }
            val maxLon = points.maxOf { it.longitude }

            val latSpan = (maxLat - minLat).coerceAtLeast(1e-5)
            val lonSpan = (maxLon - minLon).coerceAtLeast(1e-5)
            val scale = minOf(drawW / lonSpan.toFloat(), drawH / latSpan.toFloat())

            val offsetX = pad + (drawW - lonSpan.toFloat() * scale) / 2f
            val offsetY = pad + (drawH - latSpan.toFloat() * scale) / 2f

            fun mapX(lon: Double) = offsetX + (lon - minLon).toFloat() * scale
            fun mapY(lat: Double) = offsetY + (maxLat - lat).toFloat() * scale

            val path = Path().apply {
                moveTo(mapX(points.first().longitude), mapY(points.first().latitude))
                for (i in 1 until points.size) {
                    lineTo(mapX(points[i].longitude), mapY(points[i].latitude))
                }
            }

            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DCF0F2EE")
                style = Paint.Style.STROKE
                strokeWidth = 12f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#22D3EE")
                style = Paint.Style.STROKE
                strokeWidth = 7f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, glowPaint)
            canvas.drawPath(path, routePaint)

            val startPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#38BDF8") }
            val endPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EF4444") }
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }

            val sx = mapX(points.first().longitude)
            val sy = mapY(points.first().latitude)
            val ex = mapX(points.last().longitude)
            val ey = mapY(points.last().latitude)

            canvas.drawCircle(sx, sy, 9f, startPaint)
            canvas.drawCircle(sx, sy, 9f, ringPaint)
            canvas.drawCircle(ex, ey, 9f, endPaint)
            canvas.drawCircle(ex, ey, 9f, ringPaint)
        } else if (focusPoint != null) {
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22D3EE") }
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, 10f, dotPaint)
        }

        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 90, stream)
        bitmap.recycle()
        return stream.toByteArray()
    }
}
