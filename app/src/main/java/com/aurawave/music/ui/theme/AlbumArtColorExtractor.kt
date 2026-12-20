package com.aurawave.music.ui.theme

import android.graphics.Bitmap
import android.graphics.Color
import com.aurawave.music.model.DynamicArtPalette
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Extracts a vibrant accent color and deep atmospheric gradient colors from album art
 * without external dependencies so Now Playing and adaptive themes respond to each track.
 */
object AlbumArtColorExtractor {

    fun extract(bitmap: Bitmap?): DynamicArtPalette {
        if (bitmap == null || bitmap.width == 0 || bitmap.height == 0) {
            return DynamicArtPalette()
        }
        val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        val pixels = IntArray(24 * 24)
        scaled.getPixels(pixels, 0, 24, 0, 0, 24, 24)
        if (scaled !== bitmap) scaled.recycle()
        return extractFromPixels(pixels)
    }

    fun extractFromPixels(pixels: IntArray): DynamicArtPalette {
        if (pixels.isEmpty()) return DynamicArtPalette()

        // 12 hue buckets (each 30 deg)
        val hueWeights = FloatArray(12)
        val hueR = FloatArray(12)
        val hueG = FloatArray(12)
        val hueB = FloatArray(12)
        val hsv = FloatArray(3)

        var totalR = 0f
        var totalG = 0f
        var totalB = 0f
        var count = 0

        for (pixel in pixels) {
            val a = (pixel ushr 24) and 0xFF
            if (a < 128) continue
            val r = (pixel ushr 16) and 0xFF
            val g = (pixel ushr 8) and 0xFF
            val b = pixel and 0xFF
            Color.RGBToHSV(r, g, b, hsv)

            totalR += r
            totalG += g
            totalB += b
            count++

            val sat = hsv[1]
            val valBright = hsv[2]
            if (sat > 0.22f && valBright > 0.18f && valBright < 0.96f) {
                val bucket = ((hsv[0] / 30f).toInt()).coerceIn(0, 11)
                val weight = sat * (0.4f + valBright)
                hueWeights[bucket] += weight
                hueR[bucket] += r * weight
                hueG[bucket] += g * weight
                hueB[bucket] += b * weight
            }
        }

        if (count == 0) return DynamicArtPalette()

        var bestBucket = -1
        var bestWeight = 0f
        for (i in 0 until 12) {
            if (hueWeights[i] > bestWeight) {
                bestWeight = hueWeights[i]
                bestBucket = i
            }
        }

        val baseColor = if (bestBucket >= 0 && bestWeight > 0.5f) {
            val w = hueWeights[bestBucket]
            Color.rgb(
                (hueR[bestBucket] / w).roundToInt().coerceIn(0, 255),
                (hueG[bestBucket] / w).roundToInt().coerceIn(0, 255),
                (hueB[bestBucket] / w).roundToInt().coerceIn(0, 255)
            )
        } else {
            // Neutral cover -> default SONA indigo
            return DynamicArtPalette()
        }

        Color.colorToHSV(baseColor, hsv)
        // Brighten accent for crisp interactive buttons on dark surfaces
        val accentColor = Color.HSVToColor(
            floatArrayOf(hsv[0], max(hsv[1], 0.65f).coerceAtMost(0.92f), max(hsv[2], 0.85f))
        )
        val glowTop = Color.HSVToColor(
            floatArrayOf(hsv[0], (hsv[1] * 0.85f).coerceIn(0.45f, 0.85f), 0.48f)
        )
        val glowMid = Color.HSVToColor(
            floatArrayOf(hsv[0], (hsv[1] * 0.78f).coerceIn(0.40f, 0.78f), 0.24f)
        )
        val glowBottom = Color.HSVToColor(
            floatArrayOf(hsv[0], 0.35f, 0.08f)
        )

        return DynamicArtPalette(
            primaryHex = (accentColor.toLong() and 0xFFFFFFFFL),
            glowTopHex = (glowTop.toLong() and 0xFFFFFFFFL),
            glowMidHex = (glowMid.toLong() and 0xFFFFFFFFL),
            glowBottomHex = (glowBottom.toLong() and 0xFFFFFFFFL)
        )
    }
}
