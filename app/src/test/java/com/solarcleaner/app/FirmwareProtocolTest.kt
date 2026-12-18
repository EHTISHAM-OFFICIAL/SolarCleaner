package com.solarcleaner.app

import com.solarcleaner.app.data.remote.Esp32Exception
import com.solarcleaner.app.data.remote.parseAckJson
import com.solarcleaner.app.data.remote.parseStatusJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Uses the exact JSON strings produced by the user's ESP32 sketch. */
class FirmwareProtocolTest {
    private val idle =
        """{"connected":true,"Machine":"IDLE","Motor":"STOPPED","Pump":false,"LeftLimit":false,"RightLimit":false}"""
    private val startAck =
        """{"success":true,"connected":true,"Machine":"CLEANING","Motor":"RUNNING","Pump":false,"LeftLimit":false,"RightLimit":false}"""

    @Test
    fun parsesFirmwareStatus() {
        val s = parseStatusJson(idle)
        assertTrue(s.connected)
        assertEquals("IDLE", s.machine)
        assertEquals("STOPPED", s.motor)
        assertFalse(s.pump)
        assertFalse(s.leftLimit)
        assertFalse(s.rightLimit)
    }

    @Test
    fun parsesLowercaseKeysFromOriginalBrief() {
        val s = parseStatusJson("""{"connected":true,"motor":"stopped","pump":true,"leftLimit":false,"rightLimit":true,"machine":"idle"}""")
        assertTrue(s.pump)
        assertTrue(s.rightLimit)
    }

    @Test
    fun commandAck_carriesNewState() {
        val ack = parseAckJson(startAck, 200)
        assertEquals(200, ack.code)
        assertNotNull(ack.status)
        assertEquals("RUNNING", ack.status!!.motor)
        assertEquals("CLEANING", ack.status!!.machine)
    }

    @Test
    fun commandWithoutSuccessTrue_isNotConfirmed() {
        try {
            parseAckJson("""{"success":false}""", 200)
            fail("should not be confirmed")
        } catch (e: Esp32Exception) {
            assertTrue(e.message!!.contains("did not confirm"))
        }
    }

    @Test
    fun emptyCommandBody_isNotConfirmed() {
        try {
            parseAckJson("", 200)
            fail("should not be confirmed")
        } catch (e: Esp32Exception) {
            // expected
        }
    }
}
