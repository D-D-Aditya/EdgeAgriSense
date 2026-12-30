package com.example.edgeagrisense.ml

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class DiseaseClassifierTest {
    @Test
    fun bundledFourClassModelMatchesNotebookInt8Contract() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bytes = context.assets.open(DiseaseClassifier.DEFAULT_MODEL_ASSET).use { it.readBytes() }
        val buffer = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).put(bytes)
        buffer.rewind()
        Interpreter(buffer).use { model ->
            val input = model.getInputTensor(0)
            val output = model.getOutputTensor(0)
            assertEquals(DataType.INT8, input.dataType())
            assertArrayEquals(intArrayOf(1, 224, 224, 3), input.shape())
            assertEquals(1f, input.quantizationParams().scale, 0f)
            assertEquals(-128, input.quantizationParams().zeroPoint)
            assertEquals(DataType.INT8, output.dataType())
            assertArrayEquals(intArrayOf(1, 4), output.shape())
            assertEquals(1f / 256f, output.quantizationParams().scale, 0f)
            assertEquals(-128, output.quantizationParams().zeroPoint)
        }
    }

    @Test
    fun wholeImageResizePreservesCallerAndHandlesRectangularInputs() {
        for ((width, height) in listOf(600 to 200, 200 to 600, 601 to 200)) {
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.GREEN)
            try {
                val rgb = DiseaseClassifier.prepareRgb(bitmap)
                assertFalse(bitmap.isRecycled)
                assertEquals(224 * 224 * 3, rgb.size)
                for (i in rgb.indices step 3) {
                    assertEquals(0, rgb[i].toInt() and 255)
                    assertEquals(255, rgb[i + 1].toInt() and 255)
                    assertEquals(0, rgb[i + 2].toInt() and 255)
                }
            } finally {
                bitmap.recycle()
            }
        }
    }

    @Test
    fun repeatedFourClassInferencePreservesSquareCaller() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val classifier = DiseaseClassifier(context)
        val bitmap = Bitmap.createBitmap(224, 224, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.rgb(40, 150, 60))
        try {
            val a = classifier.analyzeFrame(bitmap)
            val b = classifier.analyzeFrame(bitmap)
            assertEquals(a, b)
            assertFalse(bitmap.isRecycled)
            assertEquals(4, a.probabilities.size)
            assertEquals(1f, a.probabilities.sum(), 4f / 256f)
            val directory = File(context.filesDir, "scan_diagnostic")
            assertEquals(224 * 224 * 3, File(directory, "model_input.rgb").length().toInt())
            val report = org.json.JSONObject(File(directory, "scores.json").readText())
            assertEquals(a.index, classifier.labels.indexOfFirst { it.displayName == report.getString("highest_score_class") })
        } finally {
            classifier.close()
            bitmap.recycle()
        }
    }
}
