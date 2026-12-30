package com.example.edgeagrisense.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Rect
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.exifinterface.media.ExifInterface
import kotlin.math.max

/** toBitmap does not apply the CameraX viewport crop or rotation metadata. */
internal fun ImageProxy.toUprightCroppedBitmap(): Bitmap {
    val raw = toBitmap()
    try {
        return raw.uprightCrop(cropRect, imageInfo.rotationDegrees)
    } finally {
        raw.recycle()
    }
}

internal fun Bitmap.uprightCrop(rect: Rect, rotationDegrees: Int): Bitmap {
    val transform = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
    val upright = Bitmap.createBitmap(this, rect.left, rect.top, rect.width(), rect.height(), transform, true)
    // Return a separate image even when createBitmap reused the original.
    return if (upright === this) copy(Bitmap.Config.ARGB_8888, false) else upright
}

/** Loads a user-selected gallery image, normalizes EXIF orientation, and keeps memory bounded. */
internal object GalleryImageLoader {
    private const val MAX_DECODE_DIMENSION = 2048

    fun loadUprightBitmap(context: Context, uri: Uri): Bitmap {
        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Unsupported gallery image" }

        var sampleSize = 1
        val maxSide = max(bounds.outWidth, bounds.outHeight)
        while (maxSide / (sampleSize * 2) >= MAX_DECODE_DIMENSION) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: error("Could not decode gallery image")

        val matrix = exifMatrix(orientation)
        if (matrix.isIdentity) {
            return decoded
        }
        return try {
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (rotated !== decoded) decoded.recycle()
            rotated
        } catch (e: Exception) {
            decoded.recycle()
            throw e
        }
    }

    private fun exifMatrix(orientation: Int): Matrix = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                postRotate(90f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                postRotate(270f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
        }
    }
}
