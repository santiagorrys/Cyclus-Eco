package com.recicladoria.app.ml

data class PredictionResult(
    val clase: String,          // Ej: "PET", "ORGANICO", "OTROS"
    val confianza: Float,       // Probabilidad más alta [0f, 1f]
    val margen: Float,          // top1 - top2 [0f, 1f]
    val probabilidades: Map<String, Float> = emptyMap(),
    val timestampMs: Long = System.currentTimeMillis()
)