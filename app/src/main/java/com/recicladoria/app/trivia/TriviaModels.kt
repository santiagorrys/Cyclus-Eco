package com.recicladoria.app.trivia

import com.recicladoria.app.domain.Clase
import com.recicladoria.app.domain.Resultado

data class TriviaQuestion(
    val enunciado: String,
    val opciones: List<String>,
    val indiceCorrecta: Int,
    val explicacion: String,
    val categoria: String = "GENERAL",
    val esContextual: Boolean = false
)

data class AnsweredQuestion(
    val question: TriviaQuestion,
    val selectedIndex: Int
) {
    val isCorrect: Boolean
        get() = selectedIndex == question.indiceCorrecta

    val correctOptionText: String
        get() = question.opciones.getOrElse(question.indiceCorrecta) { "" }

    val selectedOptionText: String
        get() = question.opciones.getOrElse(selectedIndex) { "" }
}

/**
 * Sesión activa de trivia.
 * Nota crítica: [aiDecision] y [aiClass] provienen SIEMPRE de DecisionEngine/IA
 * y jamás se modifican con las respuestas del usuario.
 */
data class ActiveTriviaSession(
    val aiClass: Clase,
    val aiDecision: Resultado,
    val questions: List<TriviaQuestion>
)

data class SessionSummaryData(
    val aiClass: Clase,
    val answers: List<AnsweredQuestion>,
    val binOpened: Boolean,
    val binActionTitle: String,
    val binActionMessage: String,
    val tips: List<String>
) {
    val totalQuestions: Int get() = answers.size
    val correctCount: Int get() = answers.count { it.isCorrect }
    val wrongCount: Int get() = answers.count { !it.isCorrect }
    val missedQuestions: List<AnsweredQuestion> get() = answers.filter { !it.isCorrect }
}