package com.recicladoria.app.ml

import android.os.SystemClock

class TemporalStabilityFilter(
    private val requiredConsecutiveFrames: Int = 5,
    private val minMeanConfidence: Float = 0.80f,
    private val cooldownMs: Long = 3_000L
) {
    private val window = ArrayDeque<PredictionResult>(requiredConsecutiveFrames)
    private var lastEmissionElapsedMs: Long = 0L

    /**
     * Evalúa la predicción del frame actual.
     * Devuelve un PredictionResult consolidado (con confianza y margen promedio)
     * únicamente cuando se cumple la estabilidad temporal; en caso contrario, null.
     */
    @Synchronized
    fun push(result: PredictionResult): PredictionResult? {
        val now = SystemClock.elapsedRealtime()
        if (lastEmissionElapsedMs != 0L && (now - lastEmissionElapsedMs) < cooldownMs) {
            return null
        }

        // Si cambió la clase respecto al frame anterior, se reinicia la racha
        if (window.isNotEmpty() && window.last().clase != result.clase) {
            window.clear()
        }

        window.addLast(result)
        if (window.size > requiredConsecutiveFrames) {
            window.removeFirst()
        }

        if (window.size < requiredConsecutiveFrames) {
            return null
        }

        val meanConfidence = window.map { it.confianza }.average().toFloat()
        if (meanConfidence < minMeanConfidence) {
            // Mantiene la ventana deslizante: el próximo frame de la misma clase
            // desplazará al más antiguo y volverá a evaluar el promedio.
            return null
        }

        val meanMargin = window.map { it.margen }.average().toFloat()

        // Promedia también el mapa de probabilidades por clase para diagnóstico
        val meanProbs = result.probabilidades.keys.associateWith { label ->
            window.map { it.probabilidades[label] ?: 0f }.average().toFloat()
        }

        window.clear()
        lastEmissionElapsedMs = now

        return PredictionResult(
            clase = result.clase,
            confianza = meanConfidence,
            margen = meanMargin,
            probabilidades = meanProbs,
            timestampMs = result.timestampMs
        )
    }

    /**
     * Limpia la racha acumulada y el cooldown (útil al cerrar la trivia y volver a escanear).
     */
    @Synchronized
    fun reset() {
        window.clear()
        lastEmissionElapsedMs = 0L
    }
}