package com.oni3xe.cybrkeyboard.ime

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.InputStream

data class Crop(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

/**
 * Launcher wallpaper cropped to the keyboard and blurred off the main thread.
 * The platform background blur blurs the app behind the window, not a bitmap this
 * process draws, so the crop is blurred here. A miss falls back to the theme ground.
 */
object WallpaperPlate {
    const val MAX_EDGE = 480
    const val BLUR_RADIUS = 16

    fun shouldDraw(enabled: Boolean, uri: String?): Boolean = enabled && !uri.isNullOrBlank()

    fun cacheKey(uri: String, width: Int, height: Int, themeId: String): String =
        "$uri@$width" + "x$height#$themeId"

    /** Largest power of two that still keeps the decoded width at least [targetW]. */
    fun sampleSize(srcW: Int, targetW: Int): Int {
        if (srcW <= 0 || targetW <= 0) return 1
        var size = 1
        while (srcW / (size * 2) >= targetW && size < 32) size *= 2
        return size
    }

    /**
     * Bottom band of the source that fills [viewW] by [viewH] after scaling to the view width.
     * A source shorter than the view is used whole.
     */
    fun cropBottom(srcW: Int, srcH: Int, viewW: Int, viewH: Int): Crop {
        if (srcW <= 0 || srcH <= 0 || viewW <= 0 || viewH <= 0) {
            return Crop(0, 0, srcW.coerceAtLeast(0), srcH.coerceAtLeast(0))
        }
        val scale = viewW.toFloat() / srcW.toFloat()
        val band = (viewH / scale).toInt().coerceIn(1, srcH)
        return Crop(0, srcH - band, srcW, srcH)
    }

    /**
     * Decode, crop, and blur. [open] is called on this thread and may return null.
     * The returned bitmap is cached by [cacheKey]. Call off the main thread.
     */
    fun load(open: () -> InputStream?, uri: String, viewW: Int, viewH: Int, themeId: String): Bitmap? {
        if (!shouldDraw(true, uri) || viewW < 8 || viewH < 8) return null
        val key = cacheKey(uri, viewW, viewH, themeId)
        synchronized(cache) { cache[key]?.let { return it } }
        val bitmap = runCatching { decode(open, viewW, viewH) }.getOrNull() ?: return null
        synchronized(cache) {
            cache[key] = bitmap
            return bitmap
        }
    }

    private fun decode(open: () -> InputStream?, viewW: Int, viewH: Int): Bitmap? {
        val bytes = open()?.use { readCapped(it, WALLPAPER_MAX_BYTES) } ?: return null
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val targetW = viewW.coerceAtMost(MAX_EDGE).coerceAtLeast(1)
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, targetW) }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val crop = cropBottom(decoded.width, decoded.height, viewW, viewH)
        val cropped = Bitmap.createBitmap(decoded, crop.left, crop.top, crop.width, crop.height)
        if (cropped != decoded) decoded.recycle()
        val targetH = (viewH.toFloat() * targetW / viewW.toFloat()).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(cropped, targetW, targetH, true)
        if (scaled != cropped) cropped.recycle()
        val blurred = blur(scaled, BLUR_RADIUS)
        if (blurred != scaled) scaled.recycle()
        return blurred
    }

    /** A few recent plates (theme or size changes), least recently used dropped first. */
    private const val CACHE_MAX = 4

    private val cache = object : LinkedHashMap<String, Bitmap>(CACHE_MAX, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean = size > CACHE_MAX
    }

    internal fun blur(src: Bitmap, radius: Int): Bitmap {
        val r = radius.coerceIn(1, 24)
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val tmp = IntArray(pixels.size)
        box(pixels, tmp, w, h, r, horizontal = true)
        box(tmp, pixels, w, h, r, horizontal = false)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun box(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int, horizontal: Boolean) {
        val div = radius * 2 + 1
        if (horizontal) {
            for (y in 0 until h) {
                var a = 0
                var r = 0
                var g = 0
                var b = 0
                val row = y * w
                for (i in -radius..radius) {
                    val c = src[row + i.coerceIn(0, w - 1)]
                    a += c ushr 24 and 0xFF
                    r += c ushr 16 and 0xFF
                    g += c ushr 8 and 0xFF
                    b += c and 0xFF
                }
                for (x in 0 until w) {
                    dst[row + x] = (a / div shl 24) or (r / div shl 16) or (g / div shl 8) or (b / div)
                    val leave = src[row + (x - radius).coerceIn(0, w - 1)]
                    val enter = src[row + (x + radius + 1).coerceIn(0, w - 1)]
                    a += (enter ushr 24 and 0xFF) - (leave ushr 24 and 0xFF)
                    r += (enter ushr 16 and 0xFF) - (leave ushr 16 and 0xFF)
                    g += (enter ushr 8 and 0xFF) - (leave ushr 8 and 0xFF)
                    b += (enter and 0xFF) - (leave and 0xFF)
                }
            }
        } else {
            for (x in 0 until w) {
                var a = 0
                var r = 0
                var g = 0
                var b = 0
                for (i in -radius..radius) {
                    val c = src[i.coerceIn(0, h - 1) * w + x]
                    a += c ushr 24 and 0xFF
                    r += c ushr 16 and 0xFF
                    g += c ushr 8 and 0xFF
                    b += c and 0xFF
                }
                for (y in 0 until h) {
                    dst[y * w + x] = (a / div shl 24) or (r / div shl 16) or (g / div shl 8) or (b / div)
                    val leave = src[(y - radius).coerceIn(0, h - 1) * w + x]
                    val enter = src[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                    a += (enter ushr 24 and 0xFF) - (leave ushr 24 and 0xFF)
                    r += (enter ushr 16 and 0xFF) - (leave ushr 16 and 0xFF)
                    g += (enter ushr 8 and 0xFF) - (leave ushr 8 and 0xFF)
                    b += (enter and 0xFF) - (leave and 0xFF)
                }
            }
        }
    }
}

/** Largest wallpaper file read into memory. Bigger files are not drawn. */
internal const val WALLPAPER_MAX_BYTES = 8 * 1024 * 1024

/** Reads [stream] fully, or returns null once it passes [max] bytes. */
internal fun readCapped(stream: InputStream, max: Int): ByteArray? {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(8192)
    var total = 0
    while (true) {
        val n = stream.read(buf)
        if (n < 0) break
        total += n
        if (total > max) return null
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}
