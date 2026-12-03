package com.recicladoria.app.domain

enum class Clase {
    PET,
    ORGANICO,
    OTROS
}

/**
 * Representa una predicción de clasificación (simulada hoy, TFLite en el futuro).
 * @param clase Clase más probable detectada.
 * @param confianza Probabilidad de la clase ganadora (0.0 a 1.0).
 * @param margen Diferencia de confianza respecto a la segunda clase más probable (0.0 a 1.0).
 */
data class Prediction(
    val clase: Clase,
    val confianza: Float,
    val margen: Float
) {
    init {
        require(confianza in 0.0f..1.0f) {
            "La confianza debe estar entre 0.0 y 1.0 (recibido: $confianza)"
        }
        require(margen in 0.0f..1.0f) {
            "El margen debe estar entre 0.0 y 1.0 (recibido: $margen)"
        }
    }
}

enum class Resultado {
    DUDA,
    NO_ABRIR_OTROS,
    ABRIR_VERDE,
    PEDIR_CONFIRMACION
}