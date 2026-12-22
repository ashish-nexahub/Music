package com.aurawave.music.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.max

/**
 * Resolves and caches 512x512 album artwork byte arrays for Media3 MediaMetadata so Android's
 * MediaStyle Notification and Lock Screen always display rich artwork (embedded/MediaStore art when
 * present, or a deterministic studio-grade gradient emblem when a track has no cover image).
 */
object NotificationArtworkHelper {

    private const val TARGET_SIZE = 512
    private val cache = LruCache<String, ByteArray>(24)

    fun resolveArtworkData(
        context: Context,
        title: String,
        artist: String,
        album: String,
        audioUri: Uri?,
        albumArtUri: Uri?
    ): ByteArray {
        val key = "${albumArtUri ?: ""}|${audioUri ?: ""}|$title|$artist"
        cache.get(key)?.let { return it }

        val fromAlbumStore = albumArtUri?.let { uri ->
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    decodeAndResize(stream.readBytes())
                }
            }.getOrNull()
        }
        if (fromAlbumStore != null) {
            cache.put(key, fromAlbumStore)
            return fromAlbumStore
        }

        val fromEmbedded = audioUri?.let { uri ->
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, uri)
                mmr.embeddedPicture?.let { raw -> decodeAndResize(raw) }
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { mmr.release() }
            }
        }
        if (fromEmbedded != null) {
            cache.put(key, fromEmbedded)
            return fromEmbedded
        }

        val generated = generateStudioArtwork(title, artist, album)
        cache.put(key, generated)
        return generated
    }

    private fun decodeAndResize(rawBytes: ByteArray): ByteArray? {
        if (rawBytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val maxDim = max(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > TARGET_SIZE * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts) ?: return null
        val scaled = if (decoded.width > TARGET_SIZE || decoded.height > TARGET_SIZE) {
            val aspect = decoded.width.toFloat() / decoded.height.toFloat().coerceAtLeast(1f)
            val w = if (aspect >= 1f) TARGET_SIZE else (TARGET_SIZE * aspect).toInt().coerceAtLeast(1)
            val h = if (aspect >= 1f) (TARGET_SIZE / aspect).toInt().coerceAtLeast(1) else TARGET_SIZE
            Bitmap.createScaledBitmap(decoded, w, h, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
        scaled.recycle()
        return out.toByteArray()
    }

    private fun generateStudioArtwork(title: String, artist: String, album: String): ByteArray {
        val palettes = arrayOf(
            intArrayOf(Color.rgb(252, 43, 86), Color.rgb(176, 30, 148), Color.rgb(79, 53, 210)),
            intArrayOf(Color.rgb(255, 75, 108), Color.rgb(245, 106, 62), Color.rgb(138, 28, 124)),
            intArrayOf(Color.rgb(42, 102, 245), Color.rgb(92, 51, 224), Color.rgb(16, 185, 177)),
            intArrayOf(Color.rgb(142, 45, 226), Color.rgb(225, 48, 140), Color.rgb(55, 24, 98)),
            intArrayOf(Color.rgb(16, 168, 134), Color.rgb(25, 118, 210), Color.rgb(19, 41, 88)),
            intArrayOf(Color.rgb(219, 39, 119), Color.rgb(124, 58, 237), Color.rgb(30, 27, 75))
        )
        val seed = abs((title + "|" + artist + "|" + album).hashCode())
        val colors = palettes[seed % palettes.size]

        val bmp = Bitmap.createBitmap(TARGET_SIZE, TARGET_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = TARGET_SIZE.toFloat()

        // Base multi-stop studio gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, s, s,
                colors,
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, s, s, bgPaint)

        // Luminous depth bloom
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                s * 0.28f, s * 0.22f, s * 0.65f,
                Color.argb(115, 255, 255, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(s * 0.28f, s * 0.22f, s * 0.65f, glowPaint)

        // Translucent concentric glass acoustic rings
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(42, 255, 255, 255)
            strokeWidth = 2.5f
        }
        canvas.drawCircle(s * 0.5f, s * 0.5f, s * 0.36f, ringPaint)
        ringPaint.color = Color.argb(26, 255, 255, 255)
        canvas.drawCircle(s * 0.5f, s * 0.5f, s * 0.44f, ringPaint)

        // Centered liquid-glass beamed note emblem
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(242, 255, 255, 255)
            setShadowLayer(18f, 0f, 8f, Color.argb(95, 0, 0, 0))
        }
        val path = Path().apply {
            // Top angled beam + stems
            moveTo(s * 0.39f, s * 0.31f)
            lineTo(s * 0.67f, s * 0.25f)
            lineTo(s * 0.67f, s * 0.61f)
            lineTo(s * 0.625f, s * 0.61f)
            lineTo(s * 0.625f, s * 0.335f)
            lineTo(s * 0.435f, s * 0.375f)
            lineTo(s * 0.435f, s * 0.66f)
            lineTo(s * 0.39f, s * 0.66f)
            close()
        }
        canvas.drawPath(path, notePaint)
        canvas.drawOval(s * 0.285f, s * 0.605f, s * 0.435f, s * 0.725f, notePaint)
        canvas.drawOval(s * 0.52f, s * 0.555f, s * 0.67f, s * 0.675f, notePaint)

        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
        bmp.recycle()
        return out.toByteArray()
    }
}
