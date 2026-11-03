package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.STATUS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.modeRequest
import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.speedRequest
import dev.bashforgo.walkingpad.lib.frames.startStopRequest
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ControlTest {
    @Test
    fun startTogglesWhenReadyInManualMode() = runTest {
        val peripheral = fakePeripheral(readyManualReply)

        val reply = peripheral.withConnection { start() }

        assertEquals(Reply.Received(assertNotNull(parseStatus(readyManualReply))), reply)
        assertEquals(frames(statusRequest, startStopRequest), peripheral.writtenFrames)
    }

    @Test
    fun startDoesNothingInAutoMode() = runTest {
        val peripheral = fakePeripheral(readyAutoReply)

        assertIs<Reply.NotSent>(peripheral.withConnection { start() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun stopTogglesWhenRunning() = runTest {
        val peripheral = fakePeripheral(statusReply)

        peripheral.withConnection { stop() }

        assertEquals(frames(statusRequest, startStopRequest), peripheral.writtenFrames)
    }

    @Test
    fun stopDoesNothingWhenReady() = runTest {
        val peripheral = fakePeripheral(readyManualReply)

        assertIs<Reply.NotSent>(peripheral.withConnection { stop() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun stopDoesNothingDuringTheCountdown() = runTest {
        val peripheral = fakePeripheral(countdownReply)

        assertIs<Reply.NotSent>(peripheral.withConnection { stop() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun startDoesNothingDuringTheCountdown() = runTest {
        val peripheral = fakePeripheral(countdownReply)

        assertIs<Reply.NotSent>(peripheral.withConnection { start() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun toggleStartsWhenReadyInManualMode() = runTest {
        val peripheral = fakePeripheral(readyManualReply)

        peripheral.withConnection { toggleStartStop() }

        assertEquals(frames(statusRequest, startStopRequest), peripheral.writtenFrames)
    }

    @Test
    fun toggleStopsWhenRunning() = runTest {
        val peripheral = fakePeripheral(statusReply)

        peripheral.withConnection { toggleStartStop() }

        assertEquals(frames(statusRequest, startStopRequest), peripheral.writtenFrames)
    }

    @Test
    fun toggleDoesNothingInAutoMode() = runTest {
        val peripheral = fakePeripheral(readyAutoReply)

        assertIs<Reply.NotSent>(peripheral.withConnection { toggleStartStop() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun rawToggleSendsTheToggleUnchecked() = runTest {
        val peripheral = fakePeripheral(readyAutoReply)

        peripheral.withConnection { rawToggleStartStop() }

        assertEquals(frames(startStopRequest), peripheral.writtenFrames)
    }

    @Test
    fun powerOnWakesIntoManualMode() = runTest {
        val peripheral = fakePeripheral(standbyReply)

        peripheral.withConnection { powerOn() }

        assertEquals(frames(statusRequest, modeRequest(Mode.MANUAL)), peripheral.writtenFrames)
    }

    @Test
    fun powerOnDoesNothingWhenOn() = runTest {
        val peripheral = fakePeripheral(readyManualReply)

        assertIs<Reply.NotSent>(peripheral.withConnection { powerOn() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun powerOffDoesNothingInStandby() = runTest {
        val peripheral = fakePeripheral(standbyReply)

        assertIs<Reply.NotSent>(peripheral.withConnection { powerOff() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun togglePowerPutsARunningTreadmillInStandby() = runTest {
        val peripheral = fakePeripheral(statusReply)

        peripheral.withConnection { togglePower() }

        assertEquals(frames(statusRequest, modeRequest(Mode.STANDBY)), peripheral.writtenFrames)
    }

    @Test
    fun togglePowerWakesAStandbyTreadmillIntoManualMode() = runTest {
        val peripheral = fakePeripheral(standbyReply)

        peripheral.withConnection { togglePower() }

        assertEquals(frames(statusRequest, modeRequest(Mode.MANUAL)), peripheral.writtenFrames)
    }

    @Test
    fun setSafeSpeedSendsASpeedWithinTheLimits() = runTest {
        val peripheral = fakePeripheral(statusReply)

        peripheral.withConnection { setSafeSpeed(Speed(5.0), Limits(Speed(0.5), Speed(6.0))) }

        assertEquals(frames(speedRequest(Speed(5.0))), peripheral.writtenFrames)
    }

    @Test
    fun setSafeSpeedSendsNothingOutsideTheLimits() = runTest {
        val peripheral = fakePeripheral(statusReply)

        assertFailsWith<IllegalArgumentException> {
            peripheral.withConnection { setSafeSpeed(Speed(0.4), Limits(Speed(0.5), Speed(6.0))) }
        }
        assertEquals(frames(), peripheral.writtenFrames)
    }

    // Replies to every A2 frame, poll or control, with this status, as the treadmill does.
    private fun TestScope.fakePeripheral(status: ByteArray) =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request.command == STATUS_COMMAND_BYTE) listOf(status) else emptyList()
        }
}
