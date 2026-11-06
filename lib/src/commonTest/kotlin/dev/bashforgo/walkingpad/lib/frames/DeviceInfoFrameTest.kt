@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.bytes
import dev.bashforgo.walkingpad.lib.testing.deviceInfoFrame
import dev.bashforgo.walkingpad.lib.testing.recordIdFrame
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
            deviceInfoRequest(Instant.fromEpochSeconds(0x6AE3C803)).frame,
        )
    }

    @Test
    fun parsesInfoFrame() {
        assertEquals(
            DeviceInfo(
                model = "RI",
                sportSpeed = Speed(12.0),
                minimumSpeed = Speed(0.5),
                firmwareVersion = 9u,
                protocolVersion = 30u,
            ),
            parseDeviceInfo(deviceInfoFrame),
        )
    }

    @Test
    fun ignoresOtherFramesForInfo() {
        assertNull(parseDeviceInfo(recordIdFrame))
    }
}
