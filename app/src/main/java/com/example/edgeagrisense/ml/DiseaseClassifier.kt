package com.example.edgeagrisense.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.SystemClock
import android.util.Log
import com.example.edgeagrisense.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.abs

/**
 * On-device TFLite classifier supporting both Float32 and signed INT8 models.
 * Labels and tensor shapes are validated from assets/labels.json and TFLite tensor metadata.
 */
class DiseaseClassifier(
    context: Context,
    private val modelAssetName: String = DEFAULT_MODEL_ASSET,
    labelsAssetName: String = DEFAULT_LABELS_ASSET
) {
    private val diagnosticDirectory = File(context.filesDir, "scan_diagnostic")
    private val interpreter: Interpreter
    private val inputType: DataType
    private val outputType: DataType
    private val inputQuantization: Int8Quantization?
    private val outputQuantization: Int8Quantization?
    val labels: List<LabelEntry>

    init {
        val loadedLabels = loadLabels(context, labelsAssetName)
        labels = loadedLabels

        val modelBuffer = context.assets.openFd(modelAssetName).use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).use { stream ->
                stream.channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    descriptor.startOffset,
                    descriptor.declaredLength
                )
            }
        }

        interpreter = Interpreter(modelBuffer, Interpreter.Options().apply { numThreads = 2 })
        try {
            val input = interpreter.getInputTensor(0)
            val output = interpreter.getOutputTensor(0)
            inputType = input.dataType()
            outputType = output.dataType()

            require(inputType == DataType.FLOAT32 || inputType == DataType.INT8) {
                "Unsupported input tensor type: $inputType"
            }
            require(outputType == DataType.FLOAT32 || outputType == DataType.INT8) {
                "Unsupported output tensor type: $outputType"
            }
            require(input.shape().contentEquals(intArrayOf(1, SIZE, SIZE, 3))) {
                "Unexpected input tensor shape: ${input.shape().contentToString()}"
            }
            require(output.shape().contentEquals(intArrayOf(1, labels.size))) {
                "Model output ${output.shape().contentToString()} does not match ${labels.size} labels"
            }

            inputQuantization = if (inputType == DataType.INT8) {
                input.quantizationParams().let { Int8Quantization(it.scale, it.zeroPoint) }
            } else null

            outputQuantization = if (outputType == DataType.INT8) {
                output.quantizationParams().let { Int8Quantization(it.scale, it.zeroPoint) }
            } else null
        } catch (error: Exception) {
            interpreter.close()
            throw error
        }
    }

    @Synchronized
    fun analyzeFrame(bitmap: Bitmap): Prediction {
        val startMs = SystemClock.elapsedRealtime()
        val rgb = prepareRgb(bitmap)
        val prediction = analyzePreparedRgb(rgb, startMs)
        if (BuildConfig.DEBUG) {
            saveDebugDiagnostic(bitmap, rgb, prediction)
        }
        return prediction
    }

    @Synchronized
    internal fun analyzePreparedRgb(rgb: ByteArray, startMs: Long = SystemClock.elapsedRealtime()): Prediction {
        require(rgb.size == SIZE * SIZE * 3)
        val probabilities: List<Float> = when (inputType) {
            DataType.FLOAT32 -> runFloatInference(rgb)
            DataType.INT8 -> runInt8Inference(rgb)
            else -> error("Unsupported tensor type: $inputType")
        }

        require(probabilities.all { it.isFinite() && it in -0.001f..1.001f } && abs(probabilities.sum() - 1f) < 0.03f) {
            "Invalid probability distribution: $probabilities"
        }
        val clamped = probabilities.map { it.coerceIn(0f, 1f) }
        val index = clamped.indices.maxBy { clamped[it] }
        val elapsedMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(0L)
        return Prediction(
            index = index,
            confidence = clamped[index],
            probabilities = clamped,
            labels = labels,
            inferenceTimeMs = elapsedMs
        )
    }

    private fun runFloatInference(rgb: ByteArray): List<Float> {
        val input = ByteBuffer.allocateDirect(rgb.size * 4).order(ByteOrder.nativeOrder())
        // Exported graphs embed MobileNetV2 preprocess_input; external input remains RGB 0..255.
        for (value in rgb) input.putFloat((value.toInt() and 255).toFloat())
        input.rewind()
        val output = Array(1) { FloatArray(labels.size) }
        interpreter.run(input, output)
        return output[0].toList()
    }

    private fun runInt8Inference(rgb: ByteArray): List<Float> {
        val inQuant = requireNotNull(inputQuantization)
        val outQuant = requireNotNull(outputQuantization)
        val input = ByteBuffer.allocateDirect(rgb.size).order(ByteOrder.nativeOrder())
        for (value in rgb) {
            input.put(inQuant.quantize((value.toInt() and 255).toFloat()))
        }
        input.rewind()
        val output = Array(1) { ByteArray(labels.size) }
        interpreter.run(input, output)
        return output[0].map { outQuant.dequantize(it) }
    }

    private fun saveDebugDiagnostic(bitmap: Bitmap, rgb: ByteArray, prediction: Prediction) {
        try {
            diagnosticDirectory.mkdirs()
            File(diagnosticDirectory, "captured_crop.png").outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            val pixels = IntArray(SIZE * SIZE)
            for (i in pixels.indices) {
                pixels[i] = Color.rgb(
                    rgb[i * 3].toInt() and 255,
                    rgb[i * 3 + 1].toInt() and 255,
                    rgb[i * 3 + 2].toInt() and 255
                )
            }
            val prepared = Bitmap.createBitmap(pixels, SIZE, SIZE, Bitmap.Config.ARGB_8888)
            try {
                File(diagnosticDirectory, "model_input.png").outputStream().use {
                    prepared.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            } finally {
                prepared.recycle()
            }
            File(diagnosticDirectory, "model_input.rgb").writeBytes(rgb)
            val report = JSONObject()
                .put("created_epoch_ms", System.currentTimeMillis())
                .put("capture_width", bitmap.width)
                .put("capture_height", bitmap.height)
                .put("input_width", SIZE)
                .put("input_height", SIZE)
                .put("model_asset", modelAssetName)
                .put("labels", JSONArray(labels.map { it.displayName }))
                .put("probabilities", JSONArray(prediction.probabilities))
                .put("highest_score_class", labels[prediction.index].displayName)
                .put("resampling", "notebook-compatible antialiased bilinear")
            File(diagnosticDirectory, "scores.json").writeText(report.toString(2))
        } catch (error: Exception) {
            Log.w("DiseaseClassifier", "Could not save debug diagnostic", error)
        }
    }

    @Synchronized
    fun close() = interpreter.close()

    data class LabelEntry(
        val id: Int,
        val folder: String,
        val displayName: String
    )

    data class Prediction(
        val index: Int,
        val confidence: Float,
        val probabilities: List<Float>,
        val labels: List<LabelEntry> = emptyList(),
        val inferenceTimeMs: Long = 0L
    ) {
        val labelId: Int
            get() = labels.getOrNull(index)?.id ?: index

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Prediction) return false
            return index == other.index &&
                confidence == other.confidence &&
                probabilities == other.probabilities &&
                labels == other.labels
        }

        override fun hashCode(): Int {
            var result = index
            result = 31 * result + confidence.hashCode()
            result = 31 * result + probabilities.hashCode()
            result = 31 * result + labels.hashCode()
            return result
        }
    }

    companion object {
        const val SIZE = 224
        const val DEFAULT_MODEL_ASSET = "eas_mobilenet_quant.tflite"
        const val DEFAULT_LABELS_ASSET = "labels.json"
        val LABELS = listOf("Bacterial leaf blight", "Brown spot", "Leaf smut", "healthy")

        internal fun prepareRgb(bitmap: Bitmap): ByteArray =
            NotebookImagePreparation.prepareRgb(bitmap, SIZE)

        private fun loadLabels(context: Context, assetName: String): List<LabelEntry> {
            val json = context.assets.open(assetName).bufferedReader().use { it.readText() }
            val array = JSONArray(json)
            require(array.length() > 0) { "labels.json must contain at least one class" }
            return List(array.length()) { index ->
                val obj = array.getJSONObject(index)
                val id = obj.getInt("id")
                require(id == index) { "Expected sequential label id $index, got $id" }
                LabelEntry(
                    id = id,
                    folder = obj.optString("folder", obj.getString("display_name")),
                    displayName = obj.getString("display_name")
                )
            }
        }
    }
}
