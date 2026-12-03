package com.recicladoria.app.stats

import com.recicladoria.app.domain.Clase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class CategoryStatsUi(
    val clase: Clase,
    val displayName: String,
    val sessions: Int,
    val totalQuestions: Int,
    val totalCorrect: Int
) {
    val accuracyPercent: Float
        get() = if (totalQuestions > 0) (totalCorrect * 100f / totalQuestions) else 0f
}

data class GlobalStatsUi(
    val totalSessions: Int = 0,
    val totalQuestions: Int = 0,
    val totalCorrect: Int = 0,
    val totalWrong: Int = 0,
    val byCategory: List<CategoryStatsUi> = emptyList()
) {
    val globalAccuracyPercent: Float
        get() = if (totalQuestions > 0) (totalCorrect * 100f / totalQuestions) else 0f
}

class StatsRepository(private val dao: SessionDao) {

    fun observeGlobalStats(): Flow<GlobalStatsUi> {
        return combine(
            dao.observeGlobalAggregates(),
            dao.observeCategoryAggregates()
        ) { global, categories ->
            val byName = categories.associateBy { it.category }

            val orderedCategories = listOf(
                Clase.PET to "PET (Caneca blanca)",
                Clase.ORGANICO to "Orgánico (Caneca verde)"
            ).map { (clase, label) ->
                val row = byName[clase.name]
                CategoryStatsUi(
                    clase = clase,
                    displayName = label,
                    sessions = row?.sessions ?: 0,
                    totalQuestions = row?.totalQuestions ?: 0,
                    totalCorrect = row?.totalCorrect ?: 0
                )
            }

            GlobalStatsUi(
                totalSessions = global.totalSessions,
                totalQuestions = global.totalQuestions,
                totalCorrect = global.totalCorrect,
                totalWrong = global.totalWrong,
                byCategory = orderedCategories
            )
        }
    }

    suspend fun recordSession(
        category: Clase,
        totalQuestions: Int,
        correctAnswers: Int
    ) {
        val wrongAnswers = (totalQuestions - correctAnswers).coerceAtLeast(0)
        dao.insertSession(
            SessionEntity(
                timestampMillis = System.currentTimeMillis(),
                totalQuestions = totalQuestions,
                correctAnswers = correctAnswers,
                wrongAnswers = wrongAnswers,
                category = category.name
            )
        )
    }

    suspend fun clearAllStats() {
        dao.clearAll()
    }
}