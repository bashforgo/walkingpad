@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.bytes
import dev.bashforgo.walkingpad.lib.testing.deviceInfoFrame
import dev.bashforgo.walkingpad.lib.testing.recordIdFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class DeviceInfoFrameTest {
    @Test
    fun `deviceInfoRequest carries UTC seconds and the checksum`() {
        assertContentEquals(
            bytes("F7 A5 6A E3 C8 03 00 00 BD FD"),
            deviceInfoRequest(Instant.fromEpochSeconds(0x6AE3C803)).frame,
        )
    }

    @Test
    fun `parses the device info frame`() {
        assertEquals(
            DeviceInfo(
                model = "RI",
                maximumSpeed = speedOf(12.0),
                minimumSpeed = speedOf(0.5),
                firmwareVersion = 9u,
                protocolVersion = 30u,
            ),
            parseDeviceInfo(deviceInfoFrame),
        )
    }

    @Test
    fun `ignores other frames for device info`() {
        assertNull(parseDeviceInfo(recordIdFrame))
    }
}
