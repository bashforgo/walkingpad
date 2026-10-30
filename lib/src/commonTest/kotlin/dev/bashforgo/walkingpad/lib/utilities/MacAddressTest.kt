package dev.bashforgo.walkingpad.lib.utilities

import com.juul.kable.ManufacturerData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MacAddressTest {
    @Test
    fun readsMacFromScannedManufacturerData() {
        assertEquals(
            "82:20:00:7E:57:ED",
            macAddress(ManufacturerData(0x2082, byteArrayOf(0x00, 0x7E, 0x57, 0xED.toByte())))
        )
    }

    @Test
    fun ignoresManufacturerDataOfOtherLength() {
        assertNull(macAddress(ManufacturerData(0x2082, byteArrayOf(0x00, 0x03))))
    }
}
