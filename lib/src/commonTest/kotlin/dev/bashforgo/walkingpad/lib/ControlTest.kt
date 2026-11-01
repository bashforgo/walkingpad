package dev.bashforgo.walkingpad.lib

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
import kotlin.test.assertNull
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ControlTest {
    @Test
    fun startTogglesWhenReadyInManualMode() = runTest {
        val peripheral = fakePeripheral(readyManualReply)

        val answer = peripheral.withConnection { start() }

        assertEquals(parseStatus(readyManualReply), answer)
        assertEquals(frames(statusRequest, startStopRequest), peripheral.requests())
    }

    @Test
    fun startDoesNothingInAutoMode() = runTest {
        val peripheral = fakePeripheral(readyAutoReply)

        assertNull(peripheral.withConnection { start() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun stopTogglesWhenRunning() = runTest {
        val peripheral = fakePeripheral(statusReply)

        peripheral.withConnection { stop() }

        assertEquals(frames(statusRequest, startStopRequest), peripheral.requests())
    }

    @Test
    fun stopDoesNothingWhenReady() = runTest {
        val peripheral = fakePeripheral(readyManualReply)

        assertNull(peripheral.withConnection { stop() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun stopDoesNothingDuringTheCountdown() = runTest {
        val peripheral = fakePeripheral(countdownReply)

        assertNull(peripheral.withConnection { stop() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun startDoesNothingDuringTheCountdown() = runTest {
        val peripheral = fakePeripheral(countdownReply)

        assertNull(peripheral.withConnection { start() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun toggleStartsWhenReadyInManualMode() = runTest {
        val peripheral = fakePeripheral(readyManualReply)

        peripheral.withConnection { toggleStartStop() }

        assertEquals(frames(statusRequest, startStopRequest), peripheral.requests())
    }

    @Test
    fun toggleStopsWhenRunning() = runTest {
        val peripheral = fakePeripheral(statusReply)

        peripheral.withConnection { toggleStartStop() }

        assertEquals(frames(statusRequest, startStopRequest), peripheral.requests())
    }

    @Test
    fun toggleDoesNothingInAutoMode() = runTest {
        val peripheral = fakePeripheral(readyAutoReply)

        assertNull(peripheral.withConnection { toggleStartStop() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun rawToggleSendsTheToggleUnchecked() = runTest {
        val peripheral = fakePeripheral(readyAutoReply)

        peripheral.withConnection { rawToggleStartStop() }

        assertEquals(frames(startStopRequest), peripheral.requests())
    }

    @Test
    fun powerOnWakesIntoManualMode() = runTest {
        val peripheral = fakePeripheral(standbyReply)

        peripheral.withConnection { powerOn() }

        assertEquals(frames(statusRequest, modeRequest(Mode.MANUAL)), peripheral.requests())
    }

    @Test
    fun powerOnDoesNothingWhenOn() = runTest {
        val peripheral = fakePeripheral(readyManualReply)

        assertNull(peripheral.withConnection { powerOn() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun powerOffDoesNothingInStandby() = runTest {
        val peripheral = fakePeripheral(standbyReply)

        assertNull(peripheral.withConnection { powerOff() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun togglePowerPutsARunningTreadmillInStandby() = runTest {
        val peripheral = fakePeripheral(statusReply)

        peripheral.withConnection { togglePower() }

        assertEquals(frames(statusRequest, modeRequest(Mode.STANDBY)), peripheral.requests())
    }

    @Test
    fun togglePowerWakesAStandbyTreadmillIntoManualMode() = runTest {
        val peripheral = fakePeripheral(standbyReply)

        peripheral.withConnection { togglePower() }

        assertEquals(frames(statusRequest, modeRequest(Mode.MANUAL)), peripheral.requests())
    }

    @Test
    fun setSafeSpeedSendsASpeedWithinTheLimits() = runTest {
        val peripheral = fakePeripheral(statusReply)

        peripheral.withConnection { setSafeSpeed(Speed(5.0), Limits(Speed(0.5), Speed(6.0))) }

        assertEquals(frames(speedRequest(Speed(5.0))), peripheral.requests())
    }

    @Test
    fun setSafeSpeedSendsNothingOutsideTheLimits() = runTest {
        val peripheral = fakePeripheral(statusReply)

        assertFailsWith<IllegalArgumentException> {
            peripheral.withConnection { setSafeSpeed(Speed(0.4), Limits(Speed(0.5), Speed(6.0))) }
        }
        assertEquals(frames(), peripheral.requests())
    }

    // Answers every A2 frame, poll or control, with this status, as the treadmill does.
    private fun TestScope.fakePeripheral(status: ByteArray) =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request[1] == 0xA2.toByte()) listOf(status) else emptyList()
        }
}
