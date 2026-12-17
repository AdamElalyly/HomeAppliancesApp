package com.cse322.homeappliances

import org.junit.Assert.assertEquals
import org.junit.Test

class ProtocolParserTest {

    @Test
    fun parsesTemperatureAndAlarm() {
        assertEquals(BoardMessage.Temperature(27.5f), ProtocolParser.parse("TEMP:27.5\n"))
        assertEquals(BoardMessage.Alarm(true), ProtocolParser.parse("ALARM:1\r\n"))
        assertEquals(BoardMessage.Alarm(false), ProtocolParser.parse("ALARM:0"))
    }

    @Test
    fun parsesDoorAndRelayStates() {
        assertEquals(BoardMessage.Door(true), ProtocolParser.parse("DOOR:OPEN"))
        assertEquals(BoardMessage.Door(false), ProtocolParser.parse("DOOR:CLOSED"))
        assertEquals(BoardMessage.LampState(isOn = true, isAck = true), ProtocolParser.parse("ACK:LAMP:1"))
        assertEquals(BoardMessage.LampState(isOn = false, isAck = false), ProtocolParser.parse("LAMP:0"))
        assertEquals(BoardMessage.PlugState(isOn = true, isAck = false), ProtocolParser.parse("PLUG:1"))
        assertEquals(BoardMessage.PlugState(isOn = false, isAck = true), ProtocolParser.parse("ACK:PLUG:0"))
        assertEquals(BoardMessage.LimitAck(35), ProtocolParser.parse("ACK:LIMIT:35"))
    }

    @Test
    fun parsesPirMotionAndAutoLamp() {
        assertEquals(BoardMessage.Motion(true), ProtocolParser.parse("MOTION:1\n"))
        assertEquals(BoardMessage.Motion(false), ProtocolParser.parse("MOTION:0"))
        assertEquals(BoardMessage.AutoLampState(isEnabled = true, isAck = true), ProtocolParser.parse("ACK:AUTOLAMP:1"))
        assertEquals(BoardMessage.AutoLampState(isEnabled = false, isAck = true), ProtocolParser.parse("ACK:AUTOLAMP:0"))
        assertEquals(BoardMessage.AutoLampState(isEnabled = true, isAck = false), ProtocolParser.parse("AUTOLAMP:1"))
    }
}
