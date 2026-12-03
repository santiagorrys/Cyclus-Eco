package com.recicladoria.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.recicladoria.app.domain.Clase
import com.recicladoria.app.domain.Prediction

/**
 * Cambia esta bandera a `false` cuando conectes el modelo TensorFlow Lite real
 * para ocultar el panel de pruebas sin modificar la lógica principal.
 */
const val ENABLE_SIMULATION_MODE = false

@Composable
fun SimulationPanel(
    onSimulatePrediction: (Prediction) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
        border = BorderStroke(1.dp, Color(0xFFFFB300))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "MODO PRUEBA (simulación sin IA)",
                color = Color(0xFFE65100),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onSimulatePrediction(
                            Prediction(clase = Clase.PET, confianza = 0.92f, margen = 0.40f)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFECEFF1),
                        contentColor = Color(0xFF1C1C1C)
                    )
                ) {
                    Text("Simular PET seguro", fontSize = 12.sp)
                }

                Button(
                    onClick = {
                        onSimulatePrediction(
                            Prediction(clase = Clase.ORGANICO, confianza = 0.90f, margen = 0.35f)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2E7D32),
                        contentColor = Color.White
                    )
                ) {
                    Text("Simular Orgánico seguro", fontSize = 12.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onSimulatePrediction(
                            Prediction(clase = Clase.OTROS, confianza = 0.88f, margen = 0.30f)
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Simular Otros", fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = {
                        onSimulatePrediction(
                            Prediction(clase = Clase.PET, confianza = 0.55f, margen = 0.30f)
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Duda baja conf.", fontSize = 11.sp)
                }
            }

            OutlinedButton(
                onClick = {
                    onSimulatePrediction(
                        Prediction(clase = Clase.ORGANICO, confianza = 0.85f, margen = 0.10f)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Simular duda margen bajo (conf 0.85, margen 0.10)", fontSize = 11.sp)
            }
        }
    }
}