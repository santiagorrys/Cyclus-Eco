package com.recicladoria.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.recicladoria.app.domain.Clase
import com.recicladoria.app.trivia.ActiveTriviaSession
import com.recicladoria.app.trivia.AnsweredQuestion

@Composable
fun TriviaScreen(
    session: ActiveTriviaSession,
    showPetConfirmationDialog: Boolean,
    onPetConfirmedYes: () -> Unit,
    onPetConfirmedNo: () -> Unit,
    onCompleteTrivia: (List<AnsweredQuestion>) -> Unit,
    onCancelTrivia: () -> Unit
) {
    var currentIndex by remember(session) { mutableIntStateOf(0) }
    var selectedOption by remember(session, currentIndex) { mutableStateOf<Int?>(null) }
    val answers = remember(session) { mutableStateListOf<AnsweredQuestion>() }

    val totalQuestions = session.questions.size
    val currentQuestion = session.questions[currentIndex]
    val progress = (currentIndex + 1).toFloat() / totalQuestions.toFloat()

    // Diálogo de confirmación PET (se muestra DESPUÉS de la pregunta contextual y ANTES de abrir la blanca)
    if (showPetConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { /* Obligamos a elegir Sí o No para decidir la apertura */ },
            title = { Text("Confirmación antes de abrir") },
            text = { Text("Parece una botella PET. ¿Está vacía, limpia y escurrida?") },
            confirmButton = {
                Button(onClick = onPetConfirmedYes) {
                    Text("Sí")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onPetConfirmedNo) {
                    Text("No")
                }
            }
        )
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Encabezado y progreso
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (currentQuestion.esContextual) "Pregunta final" else "Trivia de reciclaje",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pregunta ${currentIndex + 1} de $totalQuestions",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(onClick = onCancelTrivia) {
                    Text("Cancelar")
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = Color(0xFF2E7D32),
                trackColor = Color(0xFFE0E0E0)
            )

            // Transición animada de tarjeta de pregunta
            AnimatedContent(
                targetState = currentIndex,
                transitionSpec = {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 3 } + fadeOut())
                },
                label = "trivia_question_transition"
            ) { questionIdx ->
                val question = session.questions[questionIdx]
                val hasAnswered = selectedOption != null
                val isCorrect = selectedOption == question.indiceCorrecta

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Tarjeta de enunciado
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (question.esContextual) {
                                Color(0xFFE8F5E9)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            if (question.esContextual) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF2E7D32)
                                ) {
                                    Text(
                                        text = "SOBRE TU OBJETO ESCANEADO",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            Text(
                                text = question.enunciado,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 23.sp
                            )
                        }
                    }

                    // Opciones de respuesta
                    question.opciones.forEachIndexed { optionIdx, optionText ->
                        val isSelected = selectedOption == optionIdx
                        val isCorrectOption = optionIdx == question.indiceCorrecta

                        val containerColor = when {
                            !hasAnswered -> MaterialTheme.colorScheme.surface
                            isCorrectOption -> Color(0xFFE8F5E9)
                            isSelected && !isCorrectOption -> Color(0xFFFFEBEE)
                            else -> MaterialTheme.colorScheme.surface
                        }

                        val borderColor = when {
                            !hasAnswered -> MaterialTheme.colorScheme.outlineVariant
                            isCorrectOption -> Color(0xFF2E7D32)
                            isSelected && !isCorrectOption -> Color(0xFFC62828)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }

                        Card(
                            onClick = {
                                if (!hasAnswered) {
                                    selectedOption = optionIdx
                                    answers.add(AnsweredQuestion(question, optionIdx))
                                }
                            },
                            enabled = !hasAnswered,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = containerColor,
                                disabledContainerColor = containerColor
                            ),
                            border = BorderStroke(
                                width = if (hasAnswered && (isCorrectOption || isSelected)) 2.dp else 1.dp,
                                color = borderColor
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = optionText,
                                    modifier = Modifier.weight(1f),
                                    color = Color(0xFF1C1C1C),
                                    fontSize = 15.sp,
                                    fontWeight = if (hasAnswered && isCorrectOption) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    }
                                )

                                if (hasAnswered && isCorrectOption) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Correcto",
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else if (hasAnswered && isSelected && !isCorrectOption) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Incorrecto",
                                        tint = Color(0xFFC62828),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Retroalimentación inmediata
                    AnimatedVisibility(visible = hasAnswered) {
                        val correctBinName = when (session.aiClass) {
                            Clase.PET -> "caneca blanca"
                            Clase.ORGANICO -> "caneca verde"
                            Clase.OTROS -> "otro contenedor"
                        }

                        val feedbackTitle = when {
                            isCorrect -> "¡Correcto!"
                            question.esContextual -> "Incorrecto, en realidad va en $correctBinName"
                            else -> "Incorrecto"
                        }

                        val feedbackBg = if (isCorrect) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                        val feedbackFg = if (isCorrect) Color(0xFF1B5E20) else Color(0xFFB71C1C)

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = feedbackBg)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = if (isCorrect) Icons.Filled.CheckCircle else Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = feedbackFg,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = feedbackTitle,
                                        color = feedbackFg,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = question.explicacion,
                                        color = feedbackFg,
                                        fontSize = 13.sp
                                    )
                                    if (question.esContextual) {
                                        Text(
                                            text = "La apertura de la caneca siempre la determina la clasificación del sistema.",
                                            color = feedbackFg.copy(alpha = 0.85f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Botón de avance
                    if (hasAnswered) {
                        val isLast = currentIndex == totalQuestions - 1
                        Button(
                            onClick = {
                                if (!isLast) {
                                    currentIndex++
                                } else {
                                    onCompleteTrivia(answers.toList())
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isLast) "Continuar y abrir caneca" else "Siguiente pregunta",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}