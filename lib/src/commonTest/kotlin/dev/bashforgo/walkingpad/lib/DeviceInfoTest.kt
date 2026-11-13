@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.DEVICE_INFO_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.STATUS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.deviceInfoFrame
import dev.bashforgo.walkingpad.lib.testing.readyManualFrame
import dev.bashforgo.walkingpad.lib.testing.standbyFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.unchecked.deviceInfo
import dev.bashforgo.walkingpad.lib.unchecked.unchecked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class DeviceInfoTest {
    @Test
    fun `asks while the belt runs`() = runTest {
        val peripheral = fakePeripheral(statusFrame)

        val deviceInfo = peripheral.withConnection { deviceInfo() }

        assertEquals(Reply.Received(assertNotNull(parseDeviceInfo(deviceInfoFrame))), deviceInfo)
        assertEquals(
            listOf(STATUS_COMMAND_BYTE, DEVICE_INFO_COMMAND_BYTE),
            peripheral.writes.map(ByteArray::command),
        )
    }

    @Test
    fun `asks with no workout to end`() = runTest {
        assertEquals(
            Reply.Received(assertNotNull(parseDeviceInfo(deviceInfoFrame))),
            fakePeripheral(standbyFrame).withConnection { deviceInfo() },
        )
    }

    @Test
    fun `sends only the poll when it would end the workout`() = runTest {
        /** Ready with 190 s on the counters: a paused workout. */
        val peripheral = fakePeripheral(readyManualFrame)

        assertIs<Reply.NotSent>(peripheral.withConnection { deviceInfo() })
        assertEquals(listOf(STATUS_COMMAND_BYTE), peripheral.writes.map(ByteArray::command))
    }

    @Test
    fun `unchecked asks whatever the status`() = runTest {
        val peripheral = fakePeripheral(readyManualFrame)

        assertEquals(
            Reply.Received(assertNotNull(parseDeviceInfo(deviceInfoFrame))),
            peripheral.withConnection { unchecked.deviceInfo() },
        )
        assertEquals(listOf(DEVICE_INFO_COMMAND_BYTE), peripheral.writes.map(ByteArray::command))
    }

    /**
     * Replies to status polls with [statusFrame] and to device info requests with the device info.
     */
    private fun TestScope.fakePeripheral(statusFrame: ByteArray) =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            when (request.command) {
                STATUS_COMMAND_BYTE -> listOf(statusFrame)
                DEVICE_INFO_COMMAND_BYTE -> listOf(deviceInfoFrame)
                else -> emptyList()
            }
        }
}
