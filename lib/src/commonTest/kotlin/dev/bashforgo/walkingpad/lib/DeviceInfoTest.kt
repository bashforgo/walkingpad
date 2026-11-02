package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.DEVICE_INFO_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.DeviceInfoResult
import dev.bashforgo.walkingpad.lib.model.Distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class DeviceInfoTest {
    // Captured while walking.
    private val running = assertNotNull(parseStatus(statusReply))

    @Test
    fun asksWhileTheStatusKeepsTheWorkout() = runTest {
        val peripheral = fakePeripheral()

        val deviceInfo = peripheral.withConnection { deviceInfo(running) }

        assertEquals(
            DeviceInfoResult.Received(assertNotNull(parseDeviceInfo(infoReply))),
            deviceInfo
        )
        assertEquals(listOf(DEVICE_INFO_COMMAND_BYTE), peripheral.writes.map(ByteArray::command))
    }

    @Test
    fun asksWithNoWorkoutToEnd() = runTest {
        val noWorkout = running.copy(
            beltState = BeltState.READY,
            time = Duration.ZERO,
            distance = Distance(0u),
            numberOfSteps = 0u
        )

        assertEquals(
            DeviceInfoResult.Received(assertNotNull(parseDeviceInfo(infoReply))),
            fakePeripheral().withConnection { deviceInfo(noWorkout) }
        )
    }

    @Test
    fun refusesAndSendsNothingWhenItWouldEndTheWorkout() = runTest {
        val peripheral = fakePeripheral()
        val paused = running.copy(beltState = BeltState.READY, time = 10.minutes)

        assertEquals(
            DeviceInfoResult.WouldEndWorkout,
            peripheral.withConnection { deviceInfo(paused) }
        )
        assertTrue(peripheral.writes.isEmpty())
    }

    @Test
    fun rawAsksWhateverTheStatus() = runTest {
        val peripheral = fakePeripheral()

        assertEquals(parseDeviceInfo(infoReply), peripheral.withConnection { rawDeviceInfo() })
    }

    private fun TestScope.fakePeripheral() =
        FakePeripheral(backgroundScope.coroutineContext) { listOf(infoReply) }
}
