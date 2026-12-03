package com.recicladoria.app.ml

import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import java.util.concurrent.atomic.AtomicBoolean

class WasteImageAnalyzer(
    private val classifier: WasteClassifier,
    private val stabilityFilter: TemporalStabilityFilter = TemporalStabilityFilter(),
    private val minFrameIntervalMs: Long = 250L, // 250 ms = 4 FPS (3-5 FPS: 200..333 ms)
    private val onRawPrediction: ((PredictionResult) -> Unit)? = null,
    private val onStablePrediction: (PredictionResult) -> Unit
) : ImageAnalysis.Analyzer {

    private var lastAnalyzedTimestampMs: Long = 0L
    private val isPaused = AtomicBoolean(false)

    /**
     * Pausa el análisis mientras la trivia o la apertura de caneca está activa.
     */
    fun setPaused(paused: Boolean) {
        val changed = isPaused.getAndSet(paused) != paused
        if (changed && !paused) {
            stabilityFilter.reset()
        }
    }

    override fun analyze(imageProxy: ImageProxy) {
        try {
            if (isPaused.get()) return

            val now = SystemClock.elapsedRealtime()
            if (now - lastAnalyzedTimestampMs < minFrameIntervalMs) {
                return
            }
            lastAnalyzedTimestampMs = now

            // Requiere CameraX 1.3+ (imageProxy.toBitmap())
            val rawBitmap = imageProxy.toBitmap()
            val rotatedBitmap = rotateIfNeeded(rawBitmap, imageProxy.imageInfo.rotationDegrees)

            try {
                val framePrediction = classifier.classify(rotatedBitmap) ?: return
                onRawPrediction?.invoke(framePrediction)

                val stablePrediction = stabilityFilter.push(framePrediction)
                if (stablePrediction != null) {
                    onStablePrediction(stablePrediction)
                }
            } finally {
                if (rotatedBitmap !== rawBitmap) {
                    rotatedBitmap.recycle()
                }
                rawBitmap.recycle()
            }
        } finally {
            // Obligatorio en CameraX para desbloquear el siguiente frame
            imageProxy.close()
        }
    }

    private fun rotateIfNeeded(bitmap: Bitmap, rotationDegrees: Int): Bitmap {
        if (rotationDegrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}