package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.Request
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

// Captured from the treadmill; the countdown one is the answer to a start/stop toggle.
private val readyManualReply = bytes("F8 A2 00 00 01 00 00 BE 00 00 0A 00 00 BF 00 00 00 00 2A FD")
private val readyAutoReply = bytes("F8 A2 00 00 00 00 00 AE 00 00 09 00 00 AF 00 00 00 00 08 FD")
private val standbyReply = bytes("F8 A2 04 00 02 00 00 00 00 00 00 00 00 00 00 00 00 00 A8 FD")
private val countdownReply = bytes("F8 A2 09 00 01 00 00 00 00 00 00 00 00 00 01 00 03 00 B0 FD")

class ControlTest {
    @Test
    fun startTogglesWhenReadyInManualMode() = runTest {
        val peripheral = treadmill(readyManualReply)

        val answer = peripheral.connected { start() }

        assertEquals(parseStatus(readyManualReply), answer)
        assertEquals(frames(statusRequest, startStopRequest), peripheral.requests())
    }

    @Test
    fun startDoesNothingInAutoMode() = runTest {
        val peripheral = treadmill(readyAutoReply)

        assertNull(peripheral.connected { start() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun stopTogglesWhenRunning() = runTest {
        val peripheral = treadmill(statusReply)

        peripheral.connected { stop() }

        assertEquals(frames(statusRequest, startStopRequest), peripheral.requests())
    }

    @Test
    fun stopDoesNothingWhenReady() = runTest {
        val peripheral = treadmill(readyManualReply)

        assertNull(peripheral.connected { stop() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun stopDoesNothingDuringTheCountdown() = runTest {
        val peripheral = treadmill(countdownReply)

        assertNull(peripheral.connected { stop() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun startDoesNothingDuringTheCountdown() = runTest {
        val peripheral = treadmill(countdownReply)

        assertNull(peripheral.connected { start() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun toggleStartsWhenReadyInManualMode() = runTest {
        val peripheral = treadmill(readyManualReply)

        peripheral.connected { toggleStartStop() }

        assertEquals(frames(statusRequest, startStopRequest), peripheral.requests())
    }

    @Test
    fun toggleStopsWhenRunning() = runTest {
        val peripheral = treadmill(statusReply)

        peripheral.connected { toggleStartStop() }

        assertEquals(frames(statusRequest, startStopRequest), peripheral.requests())
    }

    @Test
    fun toggleDoesNothingInAutoMode() = runTest {
        val peripheral = treadmill(readyAutoReply)

        assertNull(peripheral.connected { toggleStartStop() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun rawToggleSendsTheToggleUnchecked() = runTest {
        val peripheral = treadmill(readyAutoReply)

        peripheral.connected { rawToggleStartStop() }

        assertEquals(frames(startStopRequest), peripheral.requests())
    }

    @Test
    fun powerOnWakesIntoManualMode() = runTest {
        val peripheral = treadmill(standbyReply)

        peripheral.connected { powerOn() }

        assertEquals(frames(statusRequest, modeRequest(Mode.MANUAL)), peripheral.requests())
    }

    @Test
    fun powerOnDoesNothingWhenOn() = runTest {
        val peripheral = treadmill(readyManualReply)

        assertNull(peripheral.connected { powerOn() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun powerOffDoesNothingInStandby() = runTest {
        val peripheral = treadmill(standbyReply)

        assertNull(peripheral.connected { powerOff() })
        assertEquals(frames(statusRequest), peripheral.requests())
    }

    @Test
    fun togglePowerPutsARunningTreadmillInStandby() = runTest {
        val peripheral = treadmill(statusReply)

        peripheral.connected { togglePower() }

        assertEquals(frames(statusRequest, modeRequest(Mode.STANDBY)), peripheral.requests())
    }

    @Test
    fun togglePowerWakesAStandbyTreadmillIntoManualMode() = runTest {
        val peripheral = treadmill(standbyReply)

        peripheral.connected { togglePower() }

        assertEquals(frames(statusRequest, modeRequest(Mode.MANUAL)), peripheral.requests())
    }

    @Test
    fun setSafeSpeedSendsASpeedWithinTheLimits() = runTest {
        val peripheral = treadmill(statusReply)

        peripheral.connected { setSafeSpeed(Speed(5.0), Limits(Speed(0.5), Speed(6.0))) }

        assertEquals(frames(speedRequest(Speed(5.0))), peripheral.requests())
    }

    @Test
    fun setSafeSpeedSendsNothingOutsideTheLimits() = runTest {
        val peripheral = treadmill(statusReply)

        assertFailsWith<IllegalArgumentException> {
            peripheral.connected { setSafeSpeed(Speed(0.4), Limits(Speed(0.5), Speed(6.0))) }
        }
        assertEquals(frames(), peripheral.requests())
    }

    // Answers every A2 frame, poll or control, with this status, as the treadmill does.
    private fun TestScope.treadmill(status: ByteArray) =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request[1] == 0xA2.toByte()) listOf(status) else emptyList()
        }

    private suspend fun <T> FakePeripheral.connected(block: suspend WalkingPad.() -> T): T {
        val walkingPad = WalkingPad(this)
        return walkingPad.withConnection { walkingPad.block() }
    }

    private fun FakePeripheral.requests() = writes.map(ByteArray::asList)

    private fun frames(vararg requests: Request) = requests.map { it.frame.asList() }
}
