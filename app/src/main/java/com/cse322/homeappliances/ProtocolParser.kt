package com.cse322.homeappliances

/**
 * Parsed messages received from the TM4C123GH6PM board over HC-05 Bluetooth (9600 baud ASCII lines).
 * Compatible with both STATUS? formats (LAMP:1 / PLUG:1 and ACK:LAMP:1 / ACK:PLUG:1).
 */
sealed class BoardMessage {
    data class Temperature(val celsius: Float) : BoardMessage()
    data class Door(val isOpen: Boolean) : BoardMessage()
    data class Alarm(val isActive: Boolean) : BoardMessage()
    data class LampState(val isOn: Boolean, val isAck: Boolean) : BoardMessage()
    data class PlugState(val isOn: Boolean, val isAck: Boolean) : BoardMessage()
    data class Motion(val detected: Boolean) : BoardMessage()
    data class AutoLampState(val isEnabled: Boolean, val isAck: Boolean) : BoardMessage()
    data class LimitAck(val limitC: Int) : BoardMessage()
    data class Unknown(val raw: String) : BoardMessage()
}

object ProtocolParser {
    fun parse(rawLine: String): BoardMessage {
        val line = rawLine.trim()
        if (line.isEmpty()) return BoardMessage.Unknown(rawLine)

        return when {
            line.startsWith("TEMP:") -> {
                val value = line.removePrefix("TEMP:").trim().toFloatOrNull()
                if (value != null) BoardMessage.Temperature(value) else BoardMessage.Unknown(line)
            }
            line == "DOOR:OPEN" -> BoardMessage.Door(isOpen = true)
            line == "DOOR:CLOSED" -> BoardMessage.Door(isOpen = false)
            line == "ALARM:1" -> BoardMessage.Alarm(isActive = true)
            line == "ALARM:0" -> BoardMessage.Alarm(isActive = false)
            line == "LAMP:1" -> BoardMessage.LampState(isOn = true, isAck = false)
            line == "LAMP:0" -> BoardMessage.LampState(isOn = false, isAck = false)
            line == "ACK:LAMP:1" -> BoardMessage.LampState(isOn = true, isAck = true)
            line == "ACK:LAMP:0" -> BoardMessage.LampState(isOn = false, isAck = true)
            line == "PLUG:1" -> BoardMessage.PlugState(isOn = true, isAck = false)
            line == "PLUG:0" -> BoardMessage.PlugState(isOn = false, isAck = false)
            line == "ACK:PLUG:1" -> BoardMessage.PlugState(isOn = true, isAck = true)
            line == "ACK:PLUG:0" -> BoardMessage.PlugState(isOn = false, isAck = true)
            line == "MOTION:1" -> BoardMessage.Motion(detected = true)
            line == "MOTION:0" -> BoardMessage.Motion(detected = false)
            line == "AUTOLAMP:1" -> BoardMessage.AutoLampState(isEnabled = true, isAck = false)
            line == "AUTOLAMP:0" -> BoardMessage.AutoLampState(isEnabled = false, isAck = false)
            line == "ACK:AUTOLAMP:1" -> BoardMessage.AutoLampState(isEnabled = true, isAck = true)
            line == "ACK:AUTOLAMP:0" -> BoardMessage.AutoLampState(isEnabled = false, isAck = true)
            line.startsWith("ACK:LIMIT:") -> {
                val value = line.removePrefix("ACK:LIMIT:").trim().toIntOrNull()
                if (value != null) BoardMessage.LimitAck(value) else BoardMessage.Unknown(line)
            }
            else -> BoardMessage.Unknown(line)
        }
    }
}
