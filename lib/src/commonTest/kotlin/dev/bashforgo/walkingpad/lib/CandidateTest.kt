package dev.bashforgo.walkingpad.lib

import com.juul.kable.ManufacturerData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CandidateTest {
    @Test
    fun `reads the MAC from scanned manufacturer data`() {
        assertEquals(
            "82:20:00:7E:57:ED",
            macAddress(ManufacturerData(0x2082, byteArrayOf(0x00, 0x7E, 0x57, 0xED.toByte()))),
        )
    }

    @Test
    fun `ignores manufacturer data of another length`() {
        assertNull(macAddress(ManufacturerData(0x2082, byteArrayOf(0x00, 0x03))))
    }
}
