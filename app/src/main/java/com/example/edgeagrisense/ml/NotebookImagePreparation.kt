package com.example.edgeagrisense.ml

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * RGB whole-image separable antialiased bilinear resize matching the 4-class training Pillow path,
 * plus 1:1 crop/downsampling utilities for UI previews and saved thumbnails.
 * Algorithm reference: https://github.com/python-pillow/Pillow/blob/main/src/libImaging/Resample.c
 */
internal object NotebookImagePreparation {
    private const val PRECISION = 22
    private const val UNIT = 1 shl PRECISION
    private const val HALF = UNIT / 2

    private data class Tap(val start: Int, val weights: IntArray)

    private fun taps(source: Int, target: Int): Array<Tap> {
        val scale = source.toDouble() / target
        val filterScale = max(1.0, scale)
        val inverseScale = 1.0 / filterScale
        return Array(target) { output ->
            val center = (output + 0.5) * scale
            val first = max(0, (center - filterScale + 0.5).toInt())
            val end = min(source, (center + filterScale + 0.5).toInt())
            val weights = DoubleArray(end - first) { index ->
                max(0.0, 1.0 - abs((index + first - center + 0.5) * inverseScale))
            }
            val total = weights.sum()
            Tap(first, IntArray(weights.size) { (weights[it] / total * UNIT + 0.5).toInt() })
        }
    }

    fun prepareRgb(bitmap: Bitmap, size: Int): ByteArray {
        require(size > 0 && bitmap.width > 0 && bitmap.height > 0)
        // Pillow processes the vertical pass first when that saves more work.
        val transpose = bitmap.height - size > 0 && bitmap.height - size > (bitmap.width - size) * 2
        val sourceWidth = if (transpose) bitmap.height else bitmap.width
        val sourceHeight = if (transpose) bitmap.width else bitmap.height
        val rgb = ByteArray(size * size * 3)
        val row = IntArray(sourceWidth)
        if (sourceWidth == size && sourceHeight == size) {
            for (y in 0 until sourceHeight) {
                if (transpose) bitmap.getPixels(row, 0, 1, y, 0, 1, sourceWidth)
                else bitmap.getPixels(row, 0, sourceWidth, 0, y, sourceWidth, 1)
                for (x in row.indices) {
                    val offset = (if (transpose) x * size + y else y * size + x) * 3
                    rgb[offset] = (row[x] ushr 16).toByte()
                    rgb[offset + 1] = (row[x] ushr 8).toByte()
                    rgb[offset + 2] = row[x].toByte()
                }
            }
            return rgb
        }
        val horizontalFilters = taps(sourceWidth, size)
        val verticalFilters = taps(sourceHeight, size)
        val horizontal = IntArray(sourceHeight * size)
        for (y in 0 until sourceHeight) {
            if (transpose) bitmap.getPixels(row, 0, 1, y, 0, 1, sourceWidth)
            else bitmap.getPixels(row, 0, sourceWidth, 0, y, sourceWidth, 1)
            for (x in 0 until size) {
                val tap = horizontalFilters[x]
                var r = HALF.toLong()
                var g = HALF.toLong()
                var b = HALF.toLong()
                for (k in tap.weights.indices) {
                    val pixel = row[tap.start + k]
                    val w = tap.weights[k].toLong()
                    r += ((pixel ushr 16) and 255) * w
                    g += ((pixel ushr 8) and 255) * w
                    b += (pixel and 255) * w
                }
                horizontal[y * size + x] = (255 shl 24) or
                    ((r shr PRECISION).toInt().coerceIn(0, 255) shl 16) or
                    ((g shr PRECISION).toInt().coerceIn(0, 255) shl 8) or
                    (b shr PRECISION).toInt().coerceIn(0, 255)
            }
        }
        for (y in 0 until size) {
            val tap = verticalFilters[y]
            for (x in 0 until size) {
                var r = HALF.toLong()
                var g = HALF.toLong()
                var b = HALF.toLong()
                for (k in tap.weights.indices) {
                    val pixel = horizontal[(tap.start + k) * size + x]
                    val w = tap.weights[k].toLong()
                    r += ((pixel ushr 16) and 255) * w
                    g += ((pixel ushr 8) and 255) * w
                    b += (pixel and 255) * w
                }
                val offset = (if (transpose) x * size + y else y * size + x) * 3
                rgb[offset] = (r shr PRECISION).toInt().coerceIn(0, 255).toByte()
                rgb[offset + 1] = (g shr PRECISION).toInt().coerceIn(0, 255).toByte()
                rgb[offset + 2] = (b shr PRECISION).toInt().coerceIn(0, 255).toByte()
            }
        }
        return rgb
    }

    /** Creates an independent center-square Bitmap for display and local scan history thumbnails. */
    fun cropCenterSquare(bitmap: Bitmap): Bitmap {
        val side = min(bitmap.width, bitmap.height)
        val left = (bitmap.width - side) / 2
        val top = (bitmap.height - side) / 2
        val cropped = Bitmap.createBitmap(bitmap, left, top, side, side)
        return if (cropped === bitmap) bitmap.copy(Bitmap.Config.ARGB_8888, false) else cropped
    }

    /** Downscales a square bitmap for UI preview so 3000px+ captures don't hold ~36 MB in Compose state. */
    fun downsampleForPreview(squareBitmap: Bitmap, maxDim: Int = 1024): Bitmap {
        if (squareBitmap.width <= maxDim && squareBitmap.height <= maxDim) {
            return squareBitmap
        }
        val scaled = Bitmap.createScaledBitmap(squareBitmap, maxDim, maxDim, true)
        if (scaled !== squareBitmap) {
            squareBitmap.recycle()
        }
        return scaled
    }
}
