package dev.bashforgo.walkingpad.treadmill

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class DeviceInfoFrameTest {
    @Test
    fun deviceInfoRequestCarriesUtcSecondsAndChecksum() {
        assertContentEquals(
            bytes("F7 A5 6A E3 C8 03 00 00 BD FD"),
            deviceInfoRequest(Instant.fromEpochSeconds(0x6AE3C803))
        )
    }

    @Test
    fun parsesInfoReply() {
        assertEquals(
            DeviceInfo(
                model = "RI",
                sportSpeed = Speed(12.0),
                minimumSpeed = Speed(0.5),
                firmwareVersion = 9u,
                protocolVersion = 30u
            ),
            parseDeviceInfo(infoReply)
        )
    }

    @Test
    fun ignoresOtherFramesForInfo() {
        assertNull(parseDeviceInfo(recordId))
    }
}
