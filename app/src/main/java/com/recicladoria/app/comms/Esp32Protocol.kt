package com.recicladoria.app.comms

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class BinType(val wireValue: String, val displayName: String) {
    WHITE("WHITE", "Caneca blanca"),
    GREEN("GREEN", "Caneca verde")
}

enum class ConnectionState(val label: String) {
    DISCONNECTED("Desconectado"),
    CONNECTING("Conectando..."),
    CONNECTED("Conectado")
}

enum class LogDirection(val tag: String) {
    SENT("TX"),
    RECEIVED("RX"),
    SYSTEM("SYS")
}

data class LogEntry(
    val timestamp: String,
    val direction: LogDirection,
    val message: String
) {
    companion object {
        fun now(direction: LogDirection, message: String): LogEntry {
            val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            return LogEntry(
                timestamp = sdf.format(Date()),
                direction = direction,
                message = message
            )
        }
    }
}

sealed class Esp32Response {
    data class Ack(val id: Int, val status: String, val bin: String) : Esp32Response()
    data class Pong(val id: Int, val state: String) : Esp32Response()
    data class Error(val code: String) : Esp32Response()
}

object Esp32Protocol {

    fun buildOpenCommand(bin: BinType, id: Int): String {
        return JSONObject().apply {
            put("cmd", "OPEN")
            put("bin", bin.wireValue)
            put("id", id)
        }.toString()
    }

    fun buildPingCommand(id: Int): String {
        return JSONObject().apply {
            put("cmd", "PING")
            put("id", id)
        }.toString()
    }

    fun parseResponse(rawJson: String): Esp32Response? {
        return try {
            val json = JSONObject(rawJson)
            when {
                json.has("ack") -> Esp32Response.Ack(
                    id = json.optInt("ack", -1),
                    status = json.optString("status", ""),
                    bin = json.optString("bin", "")
                )
                json.has("pong") -> Esp32Response.Pong(
                    id = json.optInt("pong", -1),
                    state = json.optString("state", "")
                )
                json.optString("event") == "ERROR" -> Esp32Response.Error(
                    code = json.optString("code", "UNKNOWN")
                )
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }
}