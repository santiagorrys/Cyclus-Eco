package com.recicladoria.app.decision

import com.recicladoria.app.domain.Prediction

/**
 * Filtro de estabilidad temporal para flujos continuos de frames (uso futuro con TFLite).
 *
 * Acumula predicciones consecutivas de la misma clase y solo emite una predicción
 * consolidada cuando se alcanzan [requiredConsecutive] frames iguales seguidos
 * cuya confianza promedio supera [minAverageConfidence].
 *
 * Flujo futuro con IA:
 *   CameraX (ImageAnalysis) -> TFLite -> TemporalStabilityFilter.push() -> DecisionEngine.evaluate()
 */
class TemporalStabilityFilter(
    private val requiredConsecutive: Int = DEFAULT_CONSECUTIVE_FRAMES,
    private val minAverageConfidence: Float = DecisionThresholds.MIN_CONFIDENCE
) {
    companion object {
        const val DEFAULT_CONSECUTIVE_FRAMES = 5
    }

    init {
        require(requiredConsecutive >= 1) { "requiredConsecutive debe ser >= 1" }
    }

    private val consecutiveWindow = mutableListOf<Prediction>()

    /**
     * Registra una nueva predicción de frame.
     * @return Una [Prediction] consolidada (con confianza y margen promedio) cuando la racha
     *         es estable y supera el umbral; o `null` si aún no se confirma.
     */
    fun push(prediction: Prediction): Prediction? {
        // Si cambia la clase detectada, se reinicia la racha
        if (consecutiveWindow.isNotEmpty() && consecutiveWindow.last().clase != prediction.clase) {
            consecutiveWindow.clear()
        }

        consecutiveWindow.add(prediction)

        // Mantiene una ventana deslizante exacta de tamaño N
        if (consecutiveWindow.size > requiredConsecutive) {
            consecutiveWindow.removeAt(0)
        }

        if (consecutiveWindow.size < requiredConsecutive) {
            return null
        }

        val avgConfidence = consecutiveWindow.map { it.confianza }.average().toFloat()
        val avgMargin = consecutiveWindow.map { it.margen }.average().toFloat()

        if (avgConfidence >= minAverageConfidence) {
            val confirmed = Prediction(
                clase = prediction.clase,
                confianza = avgConfidence.coerceIn(0f, 1f),
                margen = avgMargin.coerceIn(0f, 1f)
            )
            // Limpia la ventana para evitar disparos repetidos en frames inmediatos
            consecutiveWindow.clear()
            return confirmed
        }

        return null
    }

    /**
     * Reinicia el historial (útil tras abrir una caneca o cancelar un diálogo).
     */
    fun reset() {
        consecutiveWindow.clear()
    }
}