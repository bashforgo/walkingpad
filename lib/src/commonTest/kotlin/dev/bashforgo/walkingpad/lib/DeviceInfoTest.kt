package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.DEVICE_INFO_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.STATUS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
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
    fun asksWhileTheBeltRuns() = runTest {
        val peripheral = fakePeripheral(statusReply)

        val deviceInfo = peripheral.withConnection { deviceInfo() }

        assertEquals(Reply.Received(assertNotNull(parseDeviceInfo(infoReply))), deviceInfo)
        assertEquals(
            listOf(STATUS_COMMAND_BYTE, DEVICE_INFO_COMMAND_BYTE),
            peripheral.writes.map(ByteArray::command),
        )
    }

    @Test
    fun asksWithNoWorkoutToEnd() = runTest {
        assertEquals(
            Reply.Received(assertNotNull(parseDeviceInfo(infoReply))),
            fakePeripheral(standbyReply).withConnection { deviceInfo() },
        )
    }

    @Test
    fun sendsOnlyThePollWhenItWouldEndTheWorkout() = runTest {
        // Ready with 190 s on the counters: a paused workout.
        val peripheral = fakePeripheral(readyManualReply)

        assertIs<Reply.NotSent>(peripheral.withConnection { deviceInfo() })
        assertEquals(listOf(STATUS_COMMAND_BYTE), peripheral.writes.map(ByteArray::command))
    }

    @Test
    fun uncheckedAsksWhateverTheStatus() = runTest {
        val peripheral = fakePeripheral(readyManualReply)

        assertEquals(
            Reply.Received(assertNotNull(parseDeviceInfo(infoReply))),
            peripheral.withConnection { unchecked.deviceInfo() },
        )
        assertEquals(listOf(DEVICE_INFO_COMMAND_BYTE), peripheral.writes.map(ByteArray::command))
    }

    // Replies to status polls with [status] and to device info requests with the device info.
    private fun TestScope.fakePeripheral(status: ByteArray) =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            when (request.command) {
                STATUS_COMMAND_BYTE -> listOf(status)
                DEVICE_INFO_COMMAND_BYTE -> listOf(infoReply)
                else -> emptyList()
            }
        }
}
