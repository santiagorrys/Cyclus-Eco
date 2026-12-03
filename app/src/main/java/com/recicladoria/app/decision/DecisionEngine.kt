package com.recicladoria.app.decision

import com.recicladoria.app.domain.Clase
import com.recicladoria.app.domain.Prediction
import com.recicladoria.app.domain.Resultado

object DecisionThresholds {
    const val MIN_CONFIDENCE: Float = 0.80f
    const val MIN_MARGIN: Float = 0.20f
}

class DecisionEngine(
    private val minConfidence: Float = DecisionThresholds.MIN_CONFIDENCE,
    private val minMargin: Float = DecisionThresholds.MIN_MARGIN

) {
    /**
     * Evalúa una predicción aplicando las reglas de negocio en orden estricto.
     */
    fun evaluate(prediction: Prediction): Resultado {
        // 1. Umbrales de seguridad
        if (prediction.confianza < minConfidence || prediction.margen < minMargin) {
            return Resultado.DUDA
        }

        // 2, 3 y 4. Reglas por clase
        return when (prediction.clase) {
            Clase.OTROS -> Resultado.NO_ABRIR_OTROS
            Clase.ORGANICO -> Resultado.ABRIR_VERDE
            Clase.PET -> Resultado.PEDIR_CONFIRMACION
        }
    }
}