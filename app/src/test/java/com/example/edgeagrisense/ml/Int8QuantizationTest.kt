package com.example.edgeagrisense.ml

import org.junit.Assert.*
import org.junit.Test

class Int8QuantizationTest {
    @Test
    fun rgbUsesTheSignedInputZeroPoint() {
        val input = Int8Quantization(1f, -128)
        assertArrayEquals(
            byteArrayOf(-128, -1, 0, 127),
            listOf(0f, 127f, 128f, 255f).map(input::quantize).toByteArray()
        )
        for (pixel in 0..255) {
            assertEquals(pixel.toFloat(), input.dequantize(input.quantize(pixel.toFloat())), 0f)
        }
    }

    @Test
    fun highConfidenceClassMustNotLoseToNegativeOutputBytes() {
        val output = Int8Quantization(1f / 256f, -128)
        val bytes = byteArrayOf(-119, 102, -119, -120)
        val scores = bytes.map(output::dequantize)
        assertEquals(1, scores.indices.maxBy { scores[it] })
        assertEquals(230f / 256f, scores[1], 0f)
        assertEquals(0f, output.dequantize((-128).toByte()), 0f)
        assertEquals(255f / 256f, output.dequantize(127), 0f)
    }

    @Test
    fun conversionUsesMetadataAndClampsInsteadOfWrapping() {
        val quantization = Int8Quantization(0.5f, -3)
        assertEquals(17.toByte(), quantization.quantize(10f))
        assertEquals(10f, quantization.dequantize(17), 0f)
        assertEquals((-128).toByte(), quantization.quantize(-1000f))
        assertEquals(127.toByte(), quantization.quantize(1000f))
    }
}
