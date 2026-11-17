@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.READ_PROPERTIES_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.STATUS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.modeRequest
import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.propertiesRequest
import dev.bashforgo.walkingpad.lib.frames.speedRequest
import dev.bashforgo.walkingpad.lib.frames.startStopRequest
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.childLockFrame
import dev.bashforgo.walkingpad.lib.testing.countdownFrame
import dev.bashforgo.walkingpad.lib.testing.handrailDownFrame
import dev.bashforgo.walkingpad.lib.testing.handrailUpFrame
import dev.bashforgo.walkingpad.lib.testing.readyAutoFrame
import dev.bashforgo.walkingpad.lib.testing.readyManualFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.standbyFrame
import dev.bashforgo.walkingpad.lib.testing.startupTypeFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.unchecked.toggleStartStop
import dev.bashforgo.walkingpad.lib.unchecked.unchecked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ControlTest {
    @Test
    fun `start toggles when ready in manual mode`() = runTest {
        val peripheral = fakePeripheral(readyManualFrame)

        val reply = peripheral.withConnection { start() }

        assertEquals(Reply.Received(assertNotNull(parseStatus(readyManualFrame))), reply)
        assertEquals(frames(statusRequest, startStopRequest), peripheral.writtenFrames)
    }

    @Test
    fun `start does nothing in auto mode`() = runTest {
        val peripheral = fakePeripheral(readyAutoFrame)

        assertIs<Reply.NotSent>(peripheral.withConnection { start() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `stop toggles when running`() = runTest {
        val peripheral = fakePeripheral(statusFrame)

        peripheral.withConnection { stop() }

        assertEquals(frames(statusRequest, startStopRequest), peripheral.writtenFrames)
    }

    @Test
    fun `stop does nothing when ready`() = runTest {
        val peripheral = fakePeripheral(readyManualFrame)

        assertIs<Reply.NotSent>(peripheral.withConnection { stop() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `stop does nothing during the countdown`() = runTest {
        val peripheral = fakePeripheral(countdownFrame)

        assertIs<Reply.NotSent>(peripheral.withConnection { stop() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `start does nothing during the countdown`() = runTest {
        val peripheral = fakePeripheral(countdownFrame)

        assertIs<Reply.NotSent>(peripheral.withConnection { start() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `toggleStartStop starts when ready in manual mode`() = runTest {
        val peripheral = fakePeripheral(readyManualFrame)

        peripheral.withConnection { toggleStartStop() }

        assertEquals(frames(statusRequest, startStopRequest), peripheral.writtenFrames)
    }

    @Test
    fun `toggleStartStop stops when running`() = runTest {
        val peripheral = fakePeripheral(statusFrame)

        peripheral.withConnection { toggleStartStop() }

        assertEquals(frames(statusRequest, startStopRequest), peripheral.writtenFrames)
    }

    @Test
    fun `toggleStartStop does nothing in auto mode`() = runTest {
        val peripheral = fakePeripheral(readyAutoFrame)

        assertIs<Reply.NotSent>(peripheral.withConnection { toggleStartStop() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `unchecked toggleStartStop sends the toggle`() = runTest {
        val peripheral = fakePeripheral(readyAutoFrame)

        peripheral.withConnection { unchecked.toggleStartStop() }

        assertEquals(frames(startStopRequest), peripheral.writtenFrames)
    }

    @Test
    fun `powerOn leaves standby for manual mode`() = runTest {
        val peripheral = fakePeripheral(standbyFrame)

        peripheral.withConnection { powerOn() }

        assertEquals(frames(statusRequest, modeRequest(Mode.MANUAL)), peripheral.writtenFrames)
    }

    @Test
    fun `powerOn does nothing when on`() = runTest {
        val peripheral = fakePeripheral(readyManualFrame)

        assertIs<Reply.NotSent>(peripheral.withConnection { powerOn() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `powerOff does nothing in standby`() = runTest {
        val peripheral = fakePeripheral(standbyFrame)

        assertIs<Reply.NotSent>(peripheral.withConnection { powerOff() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `powerOff sends standby in child lock`() = runTest {
        val peripheral = fakePeripheral(childLockFrame)

        peripheral.withConnection { powerOff() }

        assertEquals(frames(statusRequest, modeRequest(Mode.STANDBY)), peripheral.writtenFrames)
    }

    @Test
    fun `powerOn does nothing in child lock`() = runTest {
        val peripheral = fakePeripheral(childLockFrame)

        assertIs<Reply.NotSent>(peripheral.withConnection { powerOn() })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `togglePower puts a running treadmill in standby`() = runTest {
        val peripheral = fakePeripheral(statusFrame)

        peripheral.withConnection { togglePower() }

        assertEquals(frames(statusRequest, modeRequest(Mode.STANDBY)), peripheral.writtenFrames)
    }

    @Test
    fun `togglePower takes a standby treadmill out of standby into manual mode`() = runTest {
        val peripheral = fakePeripheral(standbyFrame)

        peripheral.withConnection { togglePower() }

        assertEquals(frames(statusRequest, modeRequest(Mode.MANUAL)), peripheral.writtenFrames)
    }

    @Test
    fun `setMode sends standby whatever the workout`() = runTest {
        /** Ready with 190 s on the counters: a paused workout. */
        val peripheral = fakePeripheral(readyManualFrame)

        peripheral.withConnection { setMode(Mode.STANDBY) }

        assertEquals(frames(statusRequest, modeRequest(Mode.STANDBY)), peripheral.writtenFrames)
    }

    @Test
    fun `setMode sends auto whatever the workout with the handrail down`() = runTest {
        val peripheral = fakePeripheral(readyManualFrame, handrailDownFrame)

        peripheral.withConnection { setMode(Mode.AUTO) }

        assertEquals(
            frames(
                propertiesRequest(setOf(Property.HANDRAIL)),
                statusRequest,
                modeRequest(Mode.AUTO),
            ),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun `setMode sends only the reads when the handrail is up`() = runTest {
        val peripheral = fakePeripheral(readyManualFrame, handrailUpFrame)

        assertIs<Reply.NotSent>(peripheral.withConnection { setMode(Mode.AUTO) })
        assertEquals(
            frames(propertiesRequest(setOf(Property.HANDRAIL)), statusRequest),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun `setMode sends manual with the handrail up without a handrail read`() = runTest {
        val peripheral = fakePeripheral(readyAutoFrame, handrailUpFrame)

        peripheral.withConnection { setMode(Mode.MANUAL) }

        assertEquals(frames(statusRequest, modeRequest(Mode.MANUAL)), peripheral.writtenFrames)
    }

    @Test
    fun `setMode sends auto when the treadmill leaves the handrail out`() = runTest {
        val peripheral = fakePeripheral(readyManualFrame, startupTypeFrame)

        peripheral.withConnection { setMode(Mode.AUTO) }

        assertEquals(modeRequest(Mode.AUTO).frame.asList(), peripheral.writtenFrames.last())
    }

    @Test
    fun `setMode sends nothing in child lock`() = runTest {
        val peripheral = fakePeripheral(childLockFrame, handrailDownFrame)

        assertIs<Reply.NotSent>(peripheral.withConnection { setMode(Mode.MANUAL) })
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `setSpeed sends a speed within the limits`() = runTest {
        val peripheral = fakePeripheral(statusFrame)

        peripheral.withConnection { setSpeed(speedOf(5.0), Limits(speedOf(0.5), speedOf(6.0))) }

        assertEquals(frames(speedRequest(speedOf(5.0))), peripheral.writtenFrames)
    }

    @Test
    fun `setSpeed sends nothing outside the limits`() = runTest {
        val peripheral = fakePeripheral(statusFrame)

        assertFailsWith<IllegalArgumentException> {
            peripheral.withConnection { setSpeed(speedOf(0.4), Limits(speedOf(0.5), speedOf(6.0))) }
        }
        assertEquals(frames(), peripheral.writtenFrames)
    }

    /**
     * Answers every A2 frame, poll or control, with this status, as the treadmill does, and
     * every B1 read with [propertiesFrame].
     */
    private fun TestScope.fakePeripheral(
        statusFrame: ByteArray,
        propertiesFrame: ByteArray = handrailDownFrame,
    ) = FakePeripheral(backgroundScope.coroutineContext) { request ->
        when (request.command) {
            STATUS_COMMAND_BYTE -> listOf(statusFrame)
            READ_PROPERTIES_COMMAND_BYTE -> listOf(propertiesFrame)
            else -> emptyList()
        }
    }
}
