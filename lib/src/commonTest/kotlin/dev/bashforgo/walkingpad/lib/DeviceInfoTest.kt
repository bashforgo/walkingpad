@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.DEVICE_INFO_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.deviceInfoFrame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.runTest

class DeviceInfoTest {
    @Test
    fun `asks whatever the status, polling nothing first`() = runTest {
        val peripheral = FakePeripheral(backgroundScope.coroutineContext) { request ->
            val isDeviceInfoRequest = request.command == DEVICE_INFO_COMMAND_BYTE
            if (isDeviceInfoRequest) listOf(deviceInfoFrame) else emptyList()
        }

        assertEquals(
            Reply.Received(assertNotNull(parseDeviceInfo(deviceInfoFrame))),
            peripheral.withConnection { deviceInfo() },
        )
        assertEquals(listOf(DEVICE_INFO_COMMAND_BYTE), peripheral.writes.map(ByteArray::command))
    }
}
