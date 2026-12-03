package com.recicladoria.app.stats

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class GlobalAggregates(
    val totalSessions: Int,
    val totalQuestions: Int,
    val totalCorrect: Int,
    val totalWrong: Int
)

data class CategoryAggregates(
    val category: String,
    val sessions: Int,
    val totalQuestions: Int,
    val totalCorrect: Int
)

@Dao
interface SessionDao {

    @Insert
    suspend fun insertSession(session: SessionEntity)

    @Query(
        """
        SELECT
            COUNT(*) AS totalSessions,
            COALESCE(SUM(totalQuestions), 0) AS totalQuestions,
            COALESCE(SUM(correctAnswers), 0) AS totalCorrect,
            COALESCE(SUM(wrongAnswers), 0) AS totalWrong
        FROM trivia_sessions
        """
    )
    fun observeGlobalAggregates(): Flow<GlobalAggregates>

    @Query(
        """
        SELECT
            category,
            COUNT(*) AS sessions,
            COALESCE(SUM(totalQuestions), 0) AS totalQuestions,
            COALESCE(SUM(correctAnswers), 0) AS totalCorrect
        FROM trivia_sessions
        GROUP BY category
        """
    )
    fun observeCategoryAggregates(): Flow<List<CategoryAggregates>>

    @Query("DELETE FROM trivia_sessions")
    suspend fun clearAll()
}