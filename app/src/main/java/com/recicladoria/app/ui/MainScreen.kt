package com.recicladoria.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.recicladoria.app.camera.CameraPreviewView
import com.recicladoria.app.comms.ConnectionState
import com.recicladoria.app.comms.Esp32Response
import com.recicladoria.app.comms.LogDirection
import com.recicladoria.app.comms.LogEntry
import com.recicladoria.app.domain.Prediction
import com.recicladoria.app.ml.WasteImageAnalyzer
import androidx.compose.material3.CircularProgressIndicator



enum class FeedbackTone(val background: Color, val content: Color) {
    NEUTRAL(Color(0xFFECEFF1), Color(0xFF263238)),
    SUCCESS(Color(0xFFE8F5E9), Color(0xFF1B5E20)),
    WARNING(Color(0xFFFFF3E0), Color(0xFFE65100)),
    INFO(Color(0xFFE3F2FD), Color(0xFF0D47A1))
}

data class UserFeedback(
    val title: String,
    val message: String,
    val tone: FeedbackTone
)

@Composable
fun MainScreen(
    analyzer: WasteImageAnalyzer,   // ← NUEVO (primero o donde prefieras)
    isScanning: Boolean,          // ← NUEVO
    onScanClick: () -> Unit,
    connectionState: ConnectionState,
    lastEsp32Response: Esp32Response?,
    logs: List<LogEntry>,
    feedback: UserFeedback,
    onPredictionReceived: (Prediction) -> Unit,
    onOpenStats: () -> Unit,
    onPing: () -> Unit,
    onClearLogs: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Indicador de estado WebSocket + acceso a Estadísticas y PING
            ConnectionStatusBar(
                connectionState = connectionState,
                onOpenStats = onOpenStats,
                onPing = onPing
            )

            // 2. Vista previa de cámara (CameraX)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (hasCameraPermission) {
                    CameraPreviewView(analyzer = analyzer, modifier = Modifier.fillMaxSize())
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Se requiere permiso de cámara para la vista previa.",
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = {
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        }) {
                            Text("Conceder permiso")
                        }
                    }
                }
            }

            // 2.5 Botón para iniciar el escaneo
            Button(
                onClick = onScanClick,
                enabled = !isScanning,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Escaneando...")
                } else {
                    Text(text = "Escanear")
                }
            }


            // 3. Tarjeta de retroalimentación + estado en vivo del ESP32
            FeedbackCard(
                feedback = feedback,
                lastEsp32Response = lastEsp32Response
            )

            // 4. Panel temporal de simulación (se mantiene igual)
            if (ENABLE_SIMULATION_MODE) {
                SimulationPanel(
                    onSimulatePrediction = onPredictionReceived
                )
            }

            // 5. Log técnico en pantalla (TX / RX JSON)
            LogPanel(
                logs = logs,
                onClearLogs = onClearLogs,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
            )
        }
    }
}

@Composable
private fun FeedbackCard(
    feedback: UserFeedback,
    lastEsp32Response: Esp32Response?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = feedback.tone.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = feedback.title,
                color = feedback.tone.content,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(
                text = feedback.message,
                color = feedback.tone.content,
                fontSize = 14.sp
            )

            lastEsp32Response?.let { response ->
                val espText = when (response) {
                    is Esp32Response.Ack -> {
                        val binLabel = if (response.bin == "WHITE") "Blanca" else "Verde"
                        "ESP32 (id ${response.id}) → Caneca $binLabel: ${response.status}"
                    }
                    is Esp32Response.Pong ->
                        "ESP32 (pong ${response.id}) → Estado: ${response.state}"
                    is Esp32Response.Error ->
                        "ESP32 → ERROR: ${response.code}"
                }

                val chipColor = when (response) {
                    is Esp32Response.Error -> Color(0xFFC62828)
                    is Esp32Response.Ack -> when (response.status) {
                        "OPENING", "OPENED" -> Color(0xFF1565C0)
                        "CLOSED" -> Color(0xFF2E7D32)
                        else -> Color(0xFF455A64)
                    }
                    is Esp32Response.Pong -> Color(0xFF455A64)
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = chipColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = espText,
                        color = chipColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatusBar(
    connectionState: ConnectionState,
    onOpenStats: () -> Unit,
    onPing: () -> Unit
) {
    val indicatorColor = when (connectionState) {
        ConnectionState.CONNECTED -> Color(0xFF2E7D32)
        ConnectionState.CONNECTING -> Color(0xFFF9A825)
        ConnectionState.DISCONNECTED -> Color(0xFFC62828)
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(indicatorColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = connectionState.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ws://192.168.4.1/ws",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onOpenStats) {
                    Text("Estadísticas", fontSize = 12.sp)
                }
                TextButton(
                    onClick = onPing,
                    enabled = connectionState == ConnectionState.CONNECTED
                ) {
                    Text("PING", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun LogPanel(
    logs: List<LogEntry>,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF121212))
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Log ESP32",
                color = Color(0xFFB0BEC5),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            TextButton(
                onClick = onClearLogs,
                modifier = Modifier.height(28.dp)
            ) {
                Text("Limpiar", fontSize = 11.sp, color = Color(0xFF90CAF9))
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items(logs) { entry ->
                val textColor = when (entry.direction) {
                    LogDirection.SENT -> Color(0xFF81D4FA)
                    LogDirection.RECEIVED -> Color(0xFFA5D6A7)
                    LogDirection.SYSTEM -> Color(0xFFFFE082)
                }
                Text(
                    text = "${entry.timestamp} [${entry.direction.tag}] ${entry.message}",
                    color = textColor,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }
        }
    }
}