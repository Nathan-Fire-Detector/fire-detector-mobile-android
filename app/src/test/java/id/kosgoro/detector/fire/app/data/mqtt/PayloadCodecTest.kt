package id.kosgoro.detector.fire.app.data.mqtt

import id.kosgoro.detector.fire.app.domain.model.AlarmLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PayloadCodecTest {

    @Test
    fun `parses telemetry payload`() {
        val telemetry = PayloadCodec.telemetry(
            """{"v":1,"ts":123,"temp_c":31.4,"smoke_ppm":907,"smoke_raw":3757,
               "flame":false,"flame_raw":3094,"alarm":"warning","fan":true,"rssi":-85}""",
        )

        assertNotNull(telemetry)
        assertEquals(123L, telemetry!!.timestamp)
        assertEquals(AlarmLevel.WARNING, telemetry.alarm)
        assertEquals(31.4f, telemetry.temperatureC!!, 0.01f)
        assertEquals(907f, telemetry.smokePpm, 0.01f)
        assertTrue(telemetry.fan)
        assertFalse(telemetry.flame)
    }

    @Test
    fun `invalid json returns null`() {
        assertNull(PayloadCodec.telemetry("not-json"))
        assertNull(PayloadCodec.alarmEvent("{"))
    }

    @Test
    fun `unavailable temperature becomes null`() {
        val telemetry = PayloadCodec.telemetry("""{"temp_c":-127.0}""")
        assertNotNull(telemetry)
        assertNull(telemetry!!.temperatureC)
    }

    @Test
    fun `parses alarm event with reasons`() {
        val event = PayloadCodec.alarmEvent(
            """{"v":1,"ts":10,"level":"fire","reasons":["smoke","flame"],
               "temp_c":61.2,"smoke_ppm":1400,"flame":true}""",
        )

        assertNotNull(event)
        assertEquals(AlarmLevel.FIRE, event!!.level)
        assertEquals(listOf("smoke", "flame"), event.reasons)
        assertTrue(event.flame)
    }

    @Test
    fun `parses fan state and status`() {
        val fan = PayloadCodec.fanState("""{"v":1,"ts":5,"fan":true,"source":"auto"}""")
        assertNotNull(fan)
        assertTrue(fan!!.fan)
        assertEquals("auto", fan.source)

        val status = PayloadCodec.deviceStatus("""{"v":1,"online":false}""")
        assertNotNull(status)
        assertFalse(status!!.online)
    }
}
