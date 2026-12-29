package com.awd.wristroute.wear.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Pure Compose vector turn arrows — crisp at any watch DPI with zero icon-library APK bloat.
 */
@Composable
fun WearTurnArrowCanvas(
    direction: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = size.minDimension * 0.14f
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (direction) {
            "STRAIGHT" -> {
                drawLine(color, Offset(w * 0.5f, h * 0.84f), Offset(w * 0.5f, h * 0.18f), strokeW, StrokeCap.Round)
                val head = Path().apply {
                    moveTo(w * 0.24f, h * 0.42f)
                    lineTo(w * 0.5f, h * 0.16f)
                    lineTo(w * 0.76f, h * 0.42f)
                }
                drawPath(head, color, style = stroke)
            }
            "LEFT" -> {
                val shaft = Path().apply {
                    moveTo(w * 0.72f, h * 0.84f)
                    lineTo(w * 0.72f, h * 0.42f)
                    lineTo(w * 0.20f, h * 0.42f)
                }
                val head = Path().apply {
                    moveTo(w * 0.40f, h * 0.22f)
                    lineTo(w * 0.18f, h * 0.42f)
                    lineTo(w * 0.40f, h * 0.62f)
                }
                drawPath(shaft, color, style = stroke)
                drawPath(head, color, style = stroke)
            }
            "RIGHT" -> {
                val shaft = Path().apply {
                    moveTo(w * 0.28f, h * 0.84f)
                    lineTo(w * 0.28f, h * 0.42f)
                    lineTo(w * 0.80f, h * 0.42f)
                }
                val head = Path().apply {
                    moveTo(w * 0.60f, h * 0.22f)
                    lineTo(w * 0.82f, h * 0.42f)
                    lineTo(w * 0.60f, h * 0.62f)
                }
                drawPath(shaft, color, style = stroke)
                drawPath(head, color, style = stroke)
            }
            "SLIGHT_LEFT", "KEEP_LEFT" -> {
                drawLine(color, Offset(w * 0.72f, h * 0.82f), Offset(w * 0.26f, h * 0.24f), strokeW, StrokeCap.Round)
                val head = Path().apply {
                    moveTo(w * 0.22f, h * 0.50f)
                    lineTo(w * 0.24f, h * 0.22f)
                    lineTo(w * 0.52f, h * 0.24f)
                }
                drawPath(head, color, style = stroke)
            }
            "SLIGHT_RIGHT", "KEEP_RIGHT" -> {
                drawLine(color, Offset(w * 0.28f, h * 0.82f), Offset(w * 0.74f, h * 0.24f), strokeW, StrokeCap.Round)
                val head = Path().apply {
                    moveTo(w * 0.48f, h * 0.24f)
                    lineTo(w * 0.76f, h * 0.22f)
                    lineTo(w * 0.78f, h * 0.50f)
                }
                drawPath(head, color, style = stroke)
            }
            "SHARP_LEFT" -> {
                drawLine(color, Offset(w * 0.78f, h * 0.20f), Offset(w * 0.24f, h * 0.74f), strokeW, StrokeCap.Round)
                val head = Path().apply {
                    moveTo(w * 0.22f, h * 0.44f)
                    lineTo(w * 0.22f, h * 0.76f)
                    lineTo(w * 0.54f, h * 0.76f)
                }
                drawPath(head, color, style = stroke)
            }
            "SHARP_RIGHT" -> {
                drawLine(color, Offset(w * 0.22f, h * 0.20f), Offset(w * 0.76f, h * 0.74f), strokeW, StrokeCap.Round)
                val head = Path().apply {
                    moveTo(w * 0.78f, h * 0.44f)
                    lineTo(w * 0.78f, h * 0.76f)
                    lineTo(w * 0.46f, h * 0.76f)
                }
                drawPath(head, color, style = stroke)
            }
            "U_TURN_LEFT" -> {
                val uPath = Path().apply {
                    moveTo(w * 0.74f, h * 0.84f)
                    lineTo(w * 0.74f, h * 0.36f)
                    quadraticTo(w * 0.74f, h * 0.16f, w * 0.50f, h * 0.16f)
                    quadraticTo(w * 0.28f, h * 0.16f, w * 0.28f, h * 0.36f)
                    lineTo(w * 0.28f, h * 0.76f)
                }
                val head = Path().apply {
                    moveTo(w * 0.14f, h * 0.58f)
                    lineTo(w * 0.28f, h * 0.78f)
                    lineTo(w * 0.42f, h * 0.58f)
                }
                drawPath(uPath, color, style = stroke)
                drawPath(head, color, style = stroke)
            }
            "U_TURN_RIGHT" -> {
                val uPath = Path().apply {
                    moveTo(w * 0.26f, h * 0.84f)
                    lineTo(w * 0.26f, h * 0.36f)
                    quadraticTo(w * 0.26f, h * 0.16f, w * 0.50f, h * 0.16f)
                    quadraticTo(w * 0.72f, h * 0.16f, w * 0.72f, h * 0.36f)
                    lineTo(w * 0.72f, h * 0.76f)
                }
                val head = Path().apply {
                    moveTo(w * 0.58f, h * 0.58f)
                    lineTo(w * 0.72f, h * 0.78f)
                    lineTo(w * 0.86f, h * 0.58f)
                }
                drawPath(uPath, color, style = stroke)
                drawPath(head, color, style = stroke)
            }
            "ROUNDABOUT" -> {
                drawCircle(color, radius = size.minDimension * 0.28f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawLine(color, Offset(w * 0.5f, h * 0.78f), Offset(w * 0.5f, h * 0.90f), strokeW, StrokeCap.Round)
            }
            "ARRIVE" -> {
                drawCircle(color, radius = size.minDimension * 0.26f, center = Offset(w * 0.5f, h * 0.42f), style = stroke)
                drawCircle(color, radius = size.minDimension * 0.09f, center = Offset(w * 0.5f, h * 0.42f))
                drawLine(color, Offset(w * 0.5f, h * 0.68f), Offset(w * 0.5f, h * 0.86f), strokeW, StrokeCap.Round)
            }
            else -> {
                drawLine(color, Offset(w * 0.5f, h * 0.84f), Offset(w * 0.5f, h * 0.18f), strokeW, StrokeCap.Round)
                val head = Path().apply {
                    moveTo(w * 0.24f, h * 0.42f)
                    lineTo(w * 0.5f, h * 0.16f)
                    lineTo(w * 0.76f, h * 0.42f)
                }
                drawPath(head, color, style = stroke)
            }
        }
    }
}
