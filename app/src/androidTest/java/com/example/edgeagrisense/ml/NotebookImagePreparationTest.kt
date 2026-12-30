package com.example.edgeagrisense.ml

import android.graphics.BitmapFactory
import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test

class NotebookImagePreparationTest {
    @Test
    fun savedCameraBitmapWithColorProfilePredictsBlight() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.context.assets.open("resize_fixtures/saved_blight_with_profile.png")
            .use { BitmapFactory.decodeStream(it) }!!
        val classifier = DiseaseClassifier(instrumentation.targetContext)
        try {
            val prediction = classifier.analyzeFrame(bitmap)
            Log.i("EASResizeTest", "profiled_saved_blight scores=${prediction.probabilities}")
            assertEquals("User-labelled blight regression", 0, prediction.index)
        } finally {
            classifier.close()
            bitmap.recycle()
        }
    }

    @Test
    fun resizeMatchesPillowAndFourClassRuntimeParity() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val assets = instrumentation.context.assets
        val fixtures = JSONArray(
            assets.open("resize_fixtures/expected.json").bufferedReader().use { it.readText() }
        )
        val classifier = DiseaseClassifier(instrumentation.targetContext)
        try {
            for (i in 0 until fixtures.length()) {
                val fixture = fixtures.getJSONObject(i)
                val name = fixture.getString("name")
                val bitmap = assets.open("resize_fixtures/$name.png").use { BitmapFactory.decodeStream(it) }!!
                try {
                    val expected = assets.open("resize_fixtures/$name.rgb").use { it.readBytes() }
                    val start = SystemClock.elapsedRealtime()
                    val actual = DiseaseClassifier.prepareRgb(bitmap)
                    Log.i("EASResizeTest", "$name preparation_ms=${SystemClock.elapsedRealtime() - start}")
                    assertFalse(bitmap.isRecycled)
                    assertArrayEquals("Pillow RGB parity: $name", expected, actual)
                    val prediction = classifier.analyzeFrame(bitmap)
                    val scores = fixture.getJSONArray("scores")
                    for (label in 0..3) {
                        assertEquals("Runtime parity $name class $label", scores.getDouble(label).toFloat(), prediction.probabilities[label], 2f / 256f)
                    }
                } finally {
                    bitmap.recycle()
                }
            }
        } finally {
            classifier.close()
        }
    }
}
