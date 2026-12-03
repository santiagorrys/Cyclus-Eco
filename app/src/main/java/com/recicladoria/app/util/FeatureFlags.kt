package com.recicladoria.app.util

import com.recicladoria.app.BuildConfig

object FeatureFlags {
    // Cambia a `true` temporalmente solo si necesitas depurar sin cámara/modelo
    private const val FORCE_SIMULATION_IN_DEBUG = false

    val showSimulationPanel: Boolean
        get() = BuildConfig.DEBUG && FORCE_SIMULATION_IN_DEBUG
}
