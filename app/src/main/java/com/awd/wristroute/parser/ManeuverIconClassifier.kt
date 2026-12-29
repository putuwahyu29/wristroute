package com.awd.wristroute.parser

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.Canvas
import com.awd.wristroute.model.TurnDirection
import kotlin.math.abs

/**
 * Lightweight zero-dependency maneuver icon classifier.
 * Used only as a fallback when Google Maps omits explicit turn wording
 * (common in newer Live Updates notification layouts).
 */
object ManeuverIconClassifier {

    private const val GRID_SIZE = 16

    fun classifyDrawable(drawable: Drawable): TurnDirection? {
        return runCatching {
            val bmp = Bitmap.createBitmap(GRID_SIZE * 2, GRID_SIZE * 2, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            val result = classifyBitmap(bmp)
            bmp.recycle()
            result
        }.getOrNull()
    }

    fun classifyBitmap(bitmap: Bitmap): TurnDirection? {
        return runCatching {
            val scaled = if (bitmap.width != GRID_SIZE || bitmap.height != GRID_SIZE) {
                Bitmap.createScaledBitmap(bitmap, GRID_SIZE, GRID_SIZE, true)
            } else {
                bitmap
            }
            val pixels = IntArray(GRID_SIZE * GRID_SIZE)
            scaled.getPixels(pixels, 0, GRID_SIZE, 0, 0, GRID_SIZE, GRID_SIZE)
            if (scaled !== bitmap) scaled.recycle()

            val grid = pixelsToMask(pixels, GRID_SIZE) ?: return@runCatching null
            classifyGrid(grid)
        }.getOrNull()
    }

    internal fun pixelsToMask(pixels: IntArray, size: Int): Array<BooleanArray>? {
        if (pixels.size != size * size) return null

        // Check if icon uses alpha transparency first (standard vector maneuver icons)
        var transparentCount = 0
        for (px in pixels) {
            if (Color.alpha(px) < 40) transparentCount++
        }

        val grid = Array(size) { BooleanArray(size) }
        var activeCount = 0

        if (transparentCount >= (size * size) / 5) {
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val alpha = Color.alpha(pixels[y * size + x])
                    if (alpha >= 110) {
                        grid[y][x] = true
                        activeCount++
                    }
                }
            }
        } else {
            // Solid badge background: compare luminance contrast against corner average
            val corners = listOf(
                pixels[0],
                pixels[size - 1],
                pixels[(size - 1) * size],
                pixels[size * size - 1]
            )
            val bgLum = corners.map { luminance(it) }.average()
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val lum = luminance(pixels[y * size + x])
                    if (abs(lum - bgLum) >= 75.0) {
                        grid[y][x] = true
                        activeCount++
                    }
                }
            }
        }

        val total = size * size
        if (activeCount < (total * 0.06).toInt() || activeCount > (total * 0.80).toInt()) {
            return null
        }
        return grid
    }

    /**
     * Pure-Kotlin geometry classifier on a square boolean mask.
     * Distinguishes LEFT, RIGHT, STRAIGHT, ROUNDABOUT, and U-TURN reliably
     * without heavy ML models or template tables.
     */
    fun classifyGrid(grid: Array<BooleanArray>): TurnDirection? {
        val h = grid.size
        if (h < 8) return null
        val w = grid[0].size
        if (w < 8) return null

        var minX = w
        var maxX = -1
        var minY = h
        var maxY = -1
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (grid[y][x]) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        val bw = maxX - minX + 1
        val bh = maxY - minY + 1
        if (bw < 4 || bh < 4) return null

        var topLeft = 0
        var topRight = 0
        var botLeft = 0
        var botRight = 0
        var topCount = 0
        var topXSum = 0.0
        var botCount = 0
        var botXSum = 0.0
        var centerVoid = 0
        var centerTotal = 0

        val midY = minY + bh * 0.45
        val botStartY = minY + bh * 0.58
        val midX = (minX + maxX) / 2.0

        val cMinX = minX + (bw * 0.30).toInt()
        val cMaxX = minX + (bw * 0.70).toInt()
        val cMinY = minY + (bh * 0.30).toInt()
        val cMaxY = minY + (bh * 0.65).toInt()

        var topRowMin = w
        var topRowMax = -1
        var botRowMin = w
        var botRowMax = -1

        for (y in minY..maxY) {
            for (x in minX..maxX) {
                val on = grid[y][x]
                if (x in cMinX..cMaxX && y in cMinY..cMaxY) {
                    centerTotal++
                    if (!on) centerVoid++
                }
                if (!on) continue

                if (y <= midY) {
                    topCount++
                    topXSum += x
                    if (x < midX) topLeft++ else if (x > midX) topRight++
                    if (x < topRowMin) topRowMin = x
                    if (x > topRowMax) topRowMax = x
                }
                if (y >= botStartY) {
                    botCount++
                    botXSum += x
                    if (x < midX) botLeft++ else if (x > midX) botRight++
                    if (x < botRowMin) botRowMin = x
                    if (x > botRowMax) botRowMax = x
                }
            }
        }

        if (topCount == 0 || botCount == 0) return null

        val topCentroid = (topXSum / topCount - midX) / bw
        val botCentroid = (botXSum / botCount - midX) / bw
        val topSpan = if (topRowMax >= topRowMin) (topRowMax - topRowMin + 1).toDouble() / bw else 0.0
        val botSpan = if (botRowMax >= botRowMin) (botRowMax - botRowMin + 1).toDouble() / bw else 0.0
        val centerVoidRatio = if (centerTotal > 0) centerVoid.toDouble() / centerTotal else 0.0

        // Detect hollow ring shapes (roundabout)
        val hasSymmetricSides = abs(topLeft - topRight) <= (topCount * 0.28).toInt() + 1 &&
            abs(botLeft - botRight) <= (botCount * 0.28).toInt() + 1
        if (centerVoidRatio >= 0.55 && hasSymmetricSides && topSpan >= 0.65 && botSpan >= 0.45) {
            return TurnDirection.ROUNDABOUT
        }

        // Detect U-turns: wide arch at top with two separate vertical legs below
        val hasLeftBot = botLeft >= 2
        val hasRightBot = botRight >= 2
        val bottomGap = hasGapInCenter(grid, minX, maxX, (botStartY).toInt().coerceAtMost(maxY), maxY)
        if (topSpan >= 0.72 && hasLeftBot && hasRightBot && bottomGap && centerVoidRatio >= 0.35) {
            return if (botRight > botLeft) TurnDirection.U_TURN_LEFT else TurnDirection.U_TURN_RIGHT
        }

        // Detect left / right turn arrows: top leans strongly away from shaft side
        val horizShift = topCentroid - botCentroid
        if (horizShift <= -0.16 && topLeft > topRight) {
            return TurnDirection.LEFT
        }
        if (horizShift >= 0.16 && topRight > topLeft) {
            return TurnDirection.RIGHT
        }

        // Also catch T/L-shaped left/right icons where top sits heavily on one half
        if (topCentroid <= -0.18 && topLeft > topRight + 2) {
            return TurnDirection.LEFT
        }
        if (topCentroid >= 0.18 && topRight > topLeft + 2) {
            return TurnDirection.RIGHT
        }

        // Symmetric upward arrow (wider upper head over narrower bottom shaft)
        if (abs(topCentroid) <= 0.15 && topSpan >= botSpan + 0.15) {
            return TurnDirection.STRAIGHT
        }

        return null
    }

    private fun hasGapInCenter(
        grid: Array<BooleanArray>,
        minX: Int,
        maxX: Int,
        startY: Int,
        endY: Int
    ): Boolean {
        val bw = maxX - minX + 1
        val midColStart = minX + (bw * 0.38).toInt()
        val midColEnd = minX + (bw * 0.62).toInt()
        var voidCount = 0
        var total = 0
        for (y in startY..endY) {
            for (x in midColStart..midColEnd) {
                total++
                if (!grid[y][x]) voidCount++
            }
        }
        return total > 0 && voidCount.toDouble() / total >= 0.65
    }

    private fun luminance(color: Int): Double {
        return 0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)
    }
}
