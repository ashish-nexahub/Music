package com.aurawave.music.ui.theme

import android.graphics.Bitmap
import android.graphics.Color
import com.aurawave.music.model.DynamicArtPalette
import com.aurawave.music.model.Song
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Extracts a primary vibrant accent color and secondary complementary glow tones from album art
 * (or deterministic track artwork palette) to power YouTube-inspired Ambient Light.
 */
object AlbumArtColorExtractor {

    fun extractForSong(song: Song?, bitmap: Bitmap?): DynamicArtPalette {
        if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
            return extract(bitmap)
        }
        return fallbackForSong(song)
    }

    fun fallbackForSong(song: Song?): DynamicArtPalette {
        val seed = abs((song?.title?.hashCode() ?: 0) + (song?.artist?.hashCode() ?: 0))
        return fallbackForSeed(seed)
    }

    fun fallbackForSeed(seed: Int): DynamicArtPalette {
        return when (abs(seed) % 4) {
            0 -> DynamicArtPalette(
                primaryHex = 0xFFFA234F,
                glowTopHex = 0xFF9333EA,
                glowMidHex = 0xFFFB7185,
                glowBottomHex = 0xFF220B17
            )
            1 -> DynamicArtPalette(
                primaryHex = 0xFFFF5E7E,
                glowTopHex = 0xFFFB7185,
                glowMidHex = 0xFFF43F5E,
                glowBottomHex = 0xFF2D0F18
            )
            2 -> DynamicArtPalette(
                primaryHex = 0xFF3B82F6,
                glowTopHex = 0xFF6366F1,
                glowMidHex = 0xFF06B6D4,
                glowBottomHex = 0xFF0F172A
            )
            else -> DynamicArtPalette(
                primaryHex = 0xFFEC4899,
                glowTopHex = 0xFFF59E0B,
                glowMidHex = 0xFFFB7185,
                glowBottomHex = 0xFF27121E
            )
        }
    }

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

        var secondBucket = -1
        var secondWeight = 0f
        for (i in 0 until 12) {
            val dist = minOf(abs(i - bestBucket), 12 - abs(i - bestBucket))
            if (dist >= 2 && hueWeights[i] > secondWeight) {
                secondWeight = hueWeights[i]
                secondBucket = i
            }
        }

        Color.colorToHSV(baseColor, hsv)
        // Brighten accent & secondary complementary glow for lush YouTube-style ambient halo
        val accentColor = Color.HSVToColor(
            floatArrayOf(hsv[0], max(hsv[1], 0.65f).coerceAtMost(0.92f), max(hsv[2], 0.85f))
        )
        val glowTop = if (secondBucket >= 0 && secondWeight > 0.3f) {
            val sw = hueWeights[secondBucket]
            val secRgb = Color.rgb(
                (hueR[secondBucket] / sw).roundToInt().coerceIn(0, 255),
                (hueG[secondBucket] / sw).roundToInt().coerceIn(0, 255),
                (hueB[secondBucket] / sw).roundToInt().coerceIn(0, 255)
            )
            val secHsv = FloatArray(3)
            Color.colorToHSV(secRgb, secHsv)
            Color.HSVToColor(
                floatArrayOf(secHsv[0], max(secHsv[1], 0.62f).coerceAtMost(0.92f), max(secHsv[2], 0.78f))
            )
        } else {
            Color.HSVToColor(
                floatArrayOf((hsv[0] + 28f) % 360f, (hsv[1] * 0.88f).coerceIn(0.50f, 0.90f), 0.74f)
            )
        }
        val glowMid = Color.HSVToColor(
            floatArrayOf((hsv[0] + 340f) % 360f, (hsv[1] * 0.82f).coerceIn(0.45f, 0.85f), 0.62f)
        )
        val glowBottom = Color.HSVToColor(
            floatArrayOf(hsv[0], 0.35f, 0.12f)
        )

        return DynamicArtPalette(
            primaryHex = (accentColor.toLong() and 0xFFFFFFFFL),
            glowTopHex = (glowTop.toLong() and 0xFFFFFFFFL),
            glowMidHex = (glowMid.toLong() and 0xFFFFFFFFL),
            glowBottomHex = (glowBottom.toLong() and 0xFFFFFFFFL)
        )
    }
}
