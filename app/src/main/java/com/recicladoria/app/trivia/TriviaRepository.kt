package com.recicladoria.app.trivia

import android.content.Context
import com.recicladoria.app.domain.Clase
import com.recicladoria.app.domain.Resultado
import org.json.JSONArray

class TriviaRepository(private val context: Context) {

    companion object {
        const val HYPOTHETICAL_QUESTIONS_PER_SESSION = 3
        private const val TRIVIA_ASSET_FILE = "trivia.json"
    }

    private val questionBank: List<TriviaQuestion> by lazy { loadQuestionsFromAssets() }

    private fun loadQuestionsFromAssets(): List<TriviaQuestion> {
        val rawJson = context.assets.open(TRIVIA_ASSET_FILE)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

        val jsonArray = JSONArray(rawJson)
        val result = mutableListOf<TriviaQuestion>()

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            val optionsArray = obj.getJSONArray("opciones")
            val options = List(optionsArray.length()) { idx -> optionsArray.getString(idx) }

            result.add(
                TriviaQuestion(
                    enunciado = obj.getString("enunciado"),
                    opciones = options,
                    indiceCorrecta = obj.getInt("indiceCorrecta"),
                    explicacion = obj.getString("explicacion"),
                    categoria = obj.optString("categoria", "GENERAL"),
                    esContextual = false
                )
            )
        }
        return result
    }

    /**
     * Construye una sesión de trivia (2–3 preguntas hipotéticas + pregunta final contextual).
     */
    fun buildSession(aiClass: Clase, aiDecision: Resultado): ActiveTriviaSession {
        val hypothetical = questionBank
            .shuffled()
            .take(HYPOTHETICAL_QUESTIONS_PER_SESSION.coerceAtMost(questionBank.size))

        val contextualQuestion = buildContextualQuestion(aiClass)

        return ActiveTriviaSession(
            aiClass = aiClass,
            aiDecision = aiDecision,
            questions = hypothetical + contextualQuestion
        )
    }

    private fun buildContextualQuestion(aiClass: Clase): TriviaQuestion {
        val correctIndex = when (aiClass) {
            Clase.PET -> 0
            Clase.ORGANICO -> 1
            Clase.OTROS -> 2
        }

        val targetBinLabel = when (aiClass) {
            Clase.PET -> "la caneca blanca (botella PET)"
            Clase.ORGANICO -> "la caneca verde (residuos orgánicos)"
            Clase.OTROS -> "otro contenedor (no es PET ni orgánico)"
        }

        return TriviaQuestion(
            enunciado = "¿Dónde crees que va este objeto que escaneaste?",
            opciones = listOf(
                "Caneca blanca (PET)",
                "Caneca verde (Orgánico)",
                "Otro contenedor"
            ),
            indiceCorrecta = correctIndex,
            explicacion = "Este objeto corresponde a $targetBinLabel.",
            categoria = aiClass.name,
            esContextual = true
        )
    }

    /**
     * Genera consejos concretos a partir de los errores del usuario en la sesión.
     */
    fun buildTips(answers: List<AnsweredQuestion>): List<String> {
        val missed = answers.filter { !it.isCorrect }
        if (missed.isEmpty()) {
            return listOf(
                "¡Excelente trabajo! Dominaste tanto los casos prácticos como la clasificación del objeto escaneado.",
                "Recuerda siempre verificar que las botellas PET estén vacías y escurridas antes de depositarlas."
            )
        }

        val tips = linkedSetOf<String>()
        missed.forEach { item ->
            when (item.question.categoria.uppercase()) {
                "PET" -> tips.add("Caneca blanca (PET): asegúrate de vaciar, enjuagar y escurrir cada botella para no contaminar el reciclaje.")
                "ORGANICO" -> tips.add("Caneca verde (Orgánico): destínala solo a restos vegetales, cáscaras y residuos biodegradables sin plásticos.")
                "OTROS" -> tips.add("Otro contenedor: papel engrasado, empaques metalizados y desechables usados no van ni en blanca ni en verde.")
                else -> tips.add(item.question.explicacion)
            }
        }
        return tips.toList()
    }
}