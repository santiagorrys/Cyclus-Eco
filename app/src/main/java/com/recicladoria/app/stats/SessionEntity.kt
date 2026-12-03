package com.recicladoria.app.stats

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trivia_sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val timestampMillis: Long,
    val totalQuestions: Int,
    val correctAnswers: Int,
    val wrongAnswers: Int,
    val category: String // "PET", "ORGANICO" o "OTROS"
)