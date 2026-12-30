package com.example.edgeagrisense.ml

import kotlin.math.roundToInt

/** TFLite affine quantization: real = (signedByte - zeroPoint) * scale. */
internal class Int8Quantization(private val scale: Float, private val zeroPoint: Int) {
    init {
        require(scale.isFinite() && scale > 0f)
        require(zeroPoint in -128..127)
    }

    fun quantize(value: Float): Byte =
        (value / scale + zeroPoint).roundToInt().coerceIn(-128, 127).toByte()

    fun dequantize(value: Byte): Float = (value.toInt() - zeroPoint) * scale
}
