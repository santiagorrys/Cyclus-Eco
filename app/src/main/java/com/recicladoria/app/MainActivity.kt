package com.recicladoria.app

import com.recicladoria.app.ml.WasteClassifier
import com.recicladoria.app.ml.WasteImageAnalyzer
import com.recicladoria.app.ml.toPrediction
import androidx.compose.runtime.LaunchedEffect
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.recicladoria.app.comms.BinType
import com.recicladoria.app.comms.Esp32WebSocketClient
import com.recicladoria.app.decision.DecisionEngine
import com.recicladoria.app.domain.Prediction
import com.recicladoria.app.domain.Resultado
import com.recicladoria.app.stats.AppDatabase
import com.recicladoria.app.stats.GlobalStatsUi
import com.recicladoria.app.stats.StatsRepository
import com.recicladoria.app.trivia.ActiveTriviaSession
import com.recicladoria.app.trivia.AnsweredQuestion
import com.recicladoria.app.trivia.SessionSummaryData
import com.recicladoria.app.trivia.TriviaRepository
import com.recicladoria.app.ui.FeedbackTone
import com.recicladoria.app.ui.MainScreen
import com.recicladoria.app.ui.SessionSummaryScreen
import com.recicladoria.app.ui.StatsScreen
import com.recicladoria.app.ui.TriviaScreen
import com.recicladoria.app.ui.UserFeedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private sealed class AppScreen {
    data object Main : AppScreen()
    data class Trivia(val session: ActiveTriviaSession) : AppScreen()
    data class Summary(val summary: SessionSummaryData) : AppScreen()
    data object Stats : AppScreen()
}

class MainActivity : ComponentActivity() {

    private lateinit var wsClient: Esp32WebSocketClient
    private lateinit var triviaRepository: TriviaRepository
    private lateinit var statsRepository: StatsRepository
    private val decisionEngine = DecisionEngine()
    private lateinit var classifier: WasteClassifier
    private lateinit var imageAnalyzer: WasteImageAnalyzer

    private var onStablePredictionCallback: ((Prediction) -> Unit)? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        wsClient = Esp32WebSocketClient()
        triviaRepository = TriviaRepository(applicationContext)
        statsRepository = StatsRepository(AppDatabase.getInstance(applicationContext).sessionDao())
        classifier = WasteClassifier(applicationContext)


        classifier = WasteClassifier(applicationContext)
        imageAnalyzer = WasteImageAnalyzer(
            classifier = classifier,
            onStablePrediction = { result ->
                runOnUiThread {
                    onStablePredictionCallback?.invoke(result.toPrediction())
                }
            }
        )



        setContent {
            MaterialTheme {
                val connectionState by wsClient.connectionState.collectAsState()
                val lastEsp32Response by wsClient.lastResponse.collectAsState()
                val logs by wsClient.logs.collectAsState()
                val globalStats by statsRepository.observeGlobalStats()
                    .collectAsState(initial = GlobalStatsUi())

                var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Main) }
                var pendingPetAnswers by remember { mutableStateOf<List<AnsweredQuestion>?>(null) }
                var showPetDialog by remember { mutableStateOf(false) }
                var isScanning by remember { mutableStateOf(false) }


                var mainFeedback by remember {
                    mutableStateOf(
                        UserFeedback(
                            title = "Listo para clasificar",
                            message = "Acerca un residuo o usa el panel de simulación para iniciar.",
                            tone = FeedbackTone.NEUTRAL
                        )
                    )
                }

                // Guarda la sesión en Room y muestra la pantalla de resumen
                fun finalizeAndSaveSession(
                    session: ActiveTriviaSession,
                    answers: List<AnsweredQuestion>,
                    binOpened: Boolean,
                    actionTitle: String,
                    actionMessage: String
                ) {
                    val correctCount = answers.count { it.isCorrect }
                    lifecycleScope.launch(Dispatchers.IO) {
                        statsRepository.recordSession(
                            category = session.aiClass,
                            totalQuestions = answers.size,
                            correctAnswers = correctCount
                        )
                    }

                    val summary = SessionSummaryData(
                        aiClass = session.aiClass,
                        answers = answers,
                        binOpened = binOpened,
                        binActionTitle = actionTitle,
                        binActionMessage = actionMessage,
                        tips = triviaRepository.buildTips(answers)
                    )

                    mainFeedback = UserFeedback(
                        title = actionTitle,
                        message = actionMessage,
                        tone = if (binOpened) FeedbackTone.SUCCESS else FeedbackTone.WARNING
                    )
                    currentScreen = AppScreen.Summary(summary)
                }

                // Punto de entrada de toda predicción (simulada hoy, TFLite mañana)
                fun handlePrediction(prediction: Prediction) {
                    isScanning = false
                    imageAnalyzer.setPaused(true)   // deja de analizar en cuanto hay una decisión
                    when (val resultado = decisionEngine.evaluate(prediction)) {
                        Resultado.DUDA -> {
                            mainFeedback = UserFeedback(
                                title = "Baja certeza",
                                message = "No estoy seguro, vuelve a intentarlo acercando bien el objeto",
                                tone = FeedbackTone.WARNING
                            )
                        }

                        Resultado.NO_ABRIR_OTROS -> {
                            mainFeedback = UserFeedback(
                                title = "Otro tipo de residuo",
                                message = "Esto va en otro contenedor (no es botella PET ni orgánico)",
                                tone = FeedbackTone.INFO
                            )
                        }

                        Resultado.ABRIR_VERDE,
                        Resultado.PEDIR_CONFIRMACION -> {
                            // Solo lanzamos la trivia cuando hay una decisión válida de abrir
                            val session = triviaRepository.buildSession(
                                aiClass = prediction.clase,
                                aiDecision = resultado
                            )
                            currentScreen = AppScreen.Trivia(session)
                        }
                    }

                }

                LaunchedEffect(currentScreen, isScanning) {
                    val debeAnalizar = currentScreen is AppScreen.Main && isScanning
                    imageAnalyzer.setPaused(!debeAnalizar)
                }


                // Conecta el modelo real (cámara) al mismo manejador que usaba el simulador
                LaunchedEffect(Unit) {
                    // Conecta el modelo real (cámara) al mismo manejador que usaba el simulador
                    onStablePredictionCallback = { prediction -> handlePrediction(prediction) }
                }

                when (val screen = currentScreen) {
                    AppScreen.Main -> {
                        MainScreen(
                            analyzer = imageAnalyzer,   // ← NUEVO
                            isScanning = isScanning,                       // ← NUEVO
                            onScanClick = { isScanning = true },
                            connectionState = connectionState,
                            lastEsp32Response = lastEsp32Response,
                            logs = logs,
                            feedback = mainFeedback,
                            onPredictionReceived = { handlePrediction(it) },
                            onOpenStats = { currentScreen = AppScreen.Stats },
                            onPing = { wsClient.sendPing() },
                            onClearLogs = { wsClient.clearLogs() }
                        )
                    }

                    is AppScreen.Trivia -> {
                        TriviaScreen(
                            session = screen.session,
                            showPetConfirmationDialog = showPetDialog,
                            onCompleteTrivia = { answers ->
                                // REGLA CLAVE: la apertura la decide la IA (session.aiDecision),
                                // NUNCA la respuesta elegida por el usuario en la trivia.
                                when (screen.session.aiDecision) {
                                    Resultado.ABRIR_VERDE -> {
                                        val sent = wsClient.sendOpen(BinType.GREEN)
                                        finalizeAndSaveSession(
                                            session = screen.session,
                                            answers = answers,
                                            binOpened = sent,
                                            actionTitle = if (sent) "Caneca verde abierta" else "Sin conexión con el ESP32",
                                            actionMessage = if (sent) {
                                                "¡Residuo orgánico! Deposítalo en la caneca verde"
                                            } else {
                                                "Trivia completada, pero el WebSocket no está conectado."
                                            }
                                        )
                                    }

                                    Resultado.PEDIR_CONFIRMACION -> {
                                        // Conserva la confirmación de PET ANTES de abrir la caneca blanca
                                        pendingPetAnswers = answers
                                        showPetDialog = true
                                    }

                                    Resultado.DUDA,
                                    Resultado.NO_ABRIR_OTROS -> {
                                        currentScreen = AppScreen.Main
                                    }
                                }
                            },
                            onPetConfirmedYes = {
                                showPetDialog = false
                                val answers = pendingPetAnswers.orEmpty()
                                pendingPetAnswers = null

                                val sent = wsClient.sendOpen(BinType.WHITE)
                                finalizeAndSaveSession(
                                    session = screen.session,
                                    answers = answers,
                                    binOpened = sent,
                                    actionTitle = if (sent) "Caneca blanca abierta" else "Sin conexión con el ESP32",
                                    actionMessage = if (sent) {
                                        "¡Deposita la botella en la caneca blanca!"
                                    } else {
                                        "Confirmaste PET, pero el WebSocket no está conectado."
                                    }
                                )
                            },
                            onPetConfirmedNo = {
                                showPetDialog = false
                                val answers = pendingPetAnswers.orEmpty()
                                pendingPetAnswers = null

                                finalizeAndSaveSession(
                                    session = screen.session,
                                    answers = answers,
                                    binOpened = false,
                                    actionTitle = "Caneca blanca no abierta",
                                    actionMessage = "Vacíala y escúrrela, luego intenta de nuevo"
                                )
                            },
                            onCancelTrivia = {
                                showPetDialog = false
                                pendingPetAnswers = null
                                currentScreen = AppScreen.Main
                            }
                        )
                    }

                    is AppScreen.Summary -> {
                        SessionSummaryScreen(
                            summary = screen.summary,
                            lastEsp32Response = lastEsp32Response,
                            onBackToMain = { currentScreen = AppScreen.Main },
                            onOpenStats = { currentScreen = AppScreen.Stats }
                        )
                    }

                    AppScreen.Stats -> {
                        StatsScreen(
                            stats = globalStats,
                            onBack = { currentScreen = AppScreen.Main },
                            onClearStats = {
                                lifecycleScope.launch(Dispatchers.IO) {
                                    statsRepository.clearAllStats()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        wsClient.connect()
    }

    override fun onStop() {
        super.onStop()
        wsClient.disconnect()
    }

    override fun onDestroy() {
        wsClient.release()
        classifier.close()
        super.onDestroy()
    }
}