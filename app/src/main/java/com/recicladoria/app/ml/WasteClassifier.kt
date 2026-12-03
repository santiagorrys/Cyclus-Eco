package com.recicladoria.app.ml

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.exp

class WasteClassifier(
    context: Context,
    modelAssetPath: String = "modelo.tflite",
    labelsAssetPath: String = "labels.txt",
    numThreads: Int = 4
) : Closeable {

    companion object {
        private const val INPUT_SIZE = 224
        private const val PIXEL_CHANNELS = 3
        private const val BYTES_PER_FLOAT = 4
        private const val NORM_FACTOR = 127.5f
    }

    private val interpreter: Interpreter
    private val labels: List<String>

    // Buffers reutilizables para evitar asignaciones en cada frame
    private val inputBuffer: ByteBuffer = ByteBuffer
        .allocateDirect(1 * INPUT_SIZE * INPUT_SIZE * PIXEL_CHANNELS * BYTES_PER_FLOAT)
        .order(ByteOrder.nativeOrder())

    private val pixelBuffer = IntArray(INPUT_SIZE * INPUT_SIZE)

    @Volatile
    private var isClosed = false

    init {
        val options = Interpreter.Options().apply {
            setNumThreads(numThreads)
            setUseXNNPACK(true)
        }
        interpreter = Interpreter(loadModelFile(context, modelAssetPath), options)
        labels = loadLabels(context, labelsAssetPath)

        require(labels.isNotEmpty()) { "El archivo $labelsAssetPath está vacío." }
    }

    private fun loadModelFile(context: Context, assetPath: String): MappedByteBuffer {
        context.assets.openFd(assetPath).use { fileDescriptor ->
            FileInputStream(fileDescriptor.fileDescriptor).use { inputStream ->
                val fileChannel = inputStream.channel
                return fileChannel.map(
                    FileChannel.MapMode.READ_ONLY,
                    fileDescriptor.startOffset,
                    fileDescriptor.declaredLength
                )
            }
        }
    }

    private fun loadLabels(context: Context, assetPath: String): List<String> {
        return context.assets.open(assetPath).bufferedReader().useLines { lines ->
            lines.map { it.trim() }
                .filter { it.isNotEmpty() }
                .toList()
        }
    }

    /**
     * Recibe un Bitmap ya rotado correctamente, aplica:
     * 1) Recorte central cuadrado
     * 2) Redimensionado a 224x224
     * 3) Normalización RGB a [-1, 1]: (pixel / 127.5f) - 1.0f
     */
    @Synchronized
    fun classify(frameBitmap: Bitmap): PredictionResult? {
        if (isClosed) return null

        val cropped = centerCropSquare(frameBitmap)
        val resized = if (cropped.width == INPUT_SIZE && cropped.height == INPUT_SIZE) {
            cropped
        } else {
            Bitmap.createScaledBitmap(cropped, INPUT_SIZE, INPUT_SIZE, true)
        }

        try {
            fillInputBuffer(resized)

            val outputShape = interpreter.getOutputTensor(0).shape()
            val numClasses = outputShape.last()
            val output = Array(1) { FloatArray(numClasses) }

            interpreter.run(inputBuffer, output)

            val probs = ensureProbabilities(output[0])
            return buildPredictionResult(probs)
        } finally {
            if (resized !== cropped && resized !== frameBitmap) {
                resized.recycle()
            }
            if (cropped !== frameBitmap) {
                cropped.recycle()
            }
        }
    }

    private fun centerCropSquare(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        if (width == height) return source

        val side = minOf(width, height)
        val xOffset = (width - side) / 2
        val yOffset = (height - side) / 2
        return Bitmap.createBitmap(source, xOffset, yOffset, side, side)
    }

    private fun fillInputBuffer(bitmap224: Bitmap) {
        inputBuffer.rewind()
        bitmap224.getPixels(pixelBuffer, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)

        for (pixel in pixelBuffer) {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF

            // Normalización MobileNetV2: rango exacto [-1.0f, 1.0f]
            inputBuffer.putFloat((r / NORM_FACTOR) - 1.0f)
            inputBuffer.putFloat((g / NORM_FACTOR) - 1.0f)
            inputBuffer.putFloat((b / NORM_FACTOR) - 1.0f)
        }
    }

    /**
     * Si el modelo ya termina en Softmax, devuelve el vector tal cual.
     * Si exportó logits sin activar, aplica Softmax automáticamente.
     */
    private fun ensureProbabilities(raw: FloatArray): FloatArray {
        val sum = raw.sum()
        val allInUnitRange = raw.all { it in 0f..1f }
        if (allInUnitRange && sum in 0.98f..1.02f) {
            return raw
        }

        val maxLogit = raw.maxOrNull() ?: 0f
        val exps = FloatArray(raw.size) { i -> exp((raw[i] - maxLogit).toDouble()).toFloat() }
        val expSum = exps.sum().coerceAtLeast(1e-7f)
        return FloatArray(raw.size) { i -> exps[i] / expSum }
    }

    private fun buildPredictionResult(probs: FloatArray): PredictionResult {
        val count = minOf(probs.size, labels.size)
        val rankedIndices = (0 until count).sortedByDescending { probs[it] }

        val top1Idx = rankedIndices[0]
        val top1Prob = probs[top1Idx]
        val top2Prob = if (rankedIndices.size > 1) probs[rankedIndices[1]] else 0f
        val margen = (top1Prob - top2Prob).coerceAtLeast(0f)

        val probMap = buildMap(count) {
            for (i in 0 until count) {
                put(labels[i], probs[i])
            }
        }

        return PredictionResult(
            clase = labels[top1Idx],
            confianza = top1Prob,
            margen = margen,
            probabilidades = probMap
        )
    }

    @Synchronized
    override fun close() {
        if (!isClosed) {
            isClosed = true
            interpreter.close()
        }
    }
}