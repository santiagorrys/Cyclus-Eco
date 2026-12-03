package com.recicladoria.app.ml

import com.recicladoria.app.domain.Clase
import com.recicladoria.app.domain.Prediction

/**
 * Convierte el PredictionResult del modelo (clase como String)
 * en el Prediction del dominio (clase como enum) que espera DecisionEngine.
 */
fun PredictionResult.toPrediction(): Prediction {
    val claseEnum = when (clase.trim().uppercase()) {
        "PET" -> Clase.PET
        "ORGANICO" -> Clase.ORGANICO
        else -> Clase.OTROS   // cualquier otra etiqueta cae en OTROS (seguro por defecto)
    }
    return Prediction(
        clase = claseEnum,
        confianza = confianza.coerceIn(0f, 1f),
        margen = margen.coerceIn(0f, 1f)
    )
}
