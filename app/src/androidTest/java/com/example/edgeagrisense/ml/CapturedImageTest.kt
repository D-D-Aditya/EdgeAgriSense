package com.example.edgeagrisense.ml

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import org.junit.Assert.*
import org.junit.Test

class CapturedImageTest {
    @Test
    fun viewportCropIsAppliedBeforeClockwiseCameraRotation() {
        val source = Bitmap.createBitmap(4, 2, Bitmap.Config.ARGB_8888)
        source.setPixel(1, 0, Color.RED)
        source.setPixel(2, 0, Color.GREEN)
        source.setPixel(1, 1, Color.BLUE)
        source.setPixel(2, 1, Color.YELLOW)
        val result = source.uprightCrop(Rect(1, 0, 3, 2), 90)
        try {
            assertEquals(2, result.width)
            assertEquals(2, result.height)
            assertEquals(Color.BLUE, result.getPixel(0, 0))
            assertEquals(Color.RED, result.getPixel(1, 0))
            assertEquals(Color.YELLOW, result.getPixel(0, 1))
            assertEquals(Color.GREEN, result.getPixel(1, 1))
        } finally {
            source.recycle()
            result.recycle()
        }
    }

    @Test
    fun untransformedCaptureHasIndependentOwnership() {
        val source = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        val result = source.uprightCrop(Rect(0, 0, 2, 2), 0)
        source.recycle()
        try {
            assertFalse(result.isRecycled)
            assertEquals(2, result.width)
        } finally {
            result.recycle()
        }
    }
}
