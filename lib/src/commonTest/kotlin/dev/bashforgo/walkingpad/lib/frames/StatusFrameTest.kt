@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.bytes
import dev.bashforgo.walkingpad.lib.testing.calibrationStartFrame
import dev.bashforgo.walkingpad.lib.testing.childLockFrame
import dev.bashforgo.walkingpad.lib.testing.childLockPowerOnFrame
import dev.bashforgo.walkingpad.lib.testing.childLockStandbyFrame
import dev.bashforgo.walkingpad.lib.testing.cooldownFrame
import dev.bashforgo.walkingpad.lib.testing.deviceInfoFrame
import dev.bashforgo.walkingpad.lib.testing.rampDownStoppedFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

private const val STATUS_BELT_STATE = 2
private const val STATUS_MODE = 4
private const val STATUS_ERROR_CODE = 15
private const val STATUS_REMOTE_KEY = 16

class StatusFrameTest {
    @Test
    fun `statusRequest is the read-only poll`() {
        assertContentEquals(bytes("F7 A2 00 00 A2 FD"), statusRequest.frame)
    }

    @Test
    fun `parses the status frame`() {
        assertEquals(
            Status(
                beltState = BeltState.RUNNING,
                speed = speedOf(4.0),
                mode = Mode.MANUAL,
                duration = 1900.seconds,
                distance = Distance(210u),
                numberOfSteps = 2864u,
                errorCode = ErrorCode.NONE,
                remoteKey = RemoteKey.NONE,
            ),
            parseStatus(statusFrame),
        )
    }

    @Test
    fun `reads belt state FF as safety pin out`() {
        assertEquals(BeltState.SAFETY_PIN_OUT, statusWith(STATUS_BELT_STATE, 0xFF).beltState)
    }

    @Test
    fun `reads belt state 11 as safety pin out`() {
        assertEquals(BeltState.SAFETY_PIN_OUT, statusWith(STATUS_BELT_STATE, 11).beltState)
    }

    @Test
    fun `reads the error code as the panel numbers it`() {
        assertEquals(ErrorCode.LOW_VOLTAGE, statusWith(STATUS_ERROR_CODE, 4).errorCode)
    }

    @Test
    fun `reads an error code outside the manual as unknown`() {
        assertEquals(ErrorCode.UNKNOWN, statusWith(STATUS_ERROR_CODE, 0xE0).errorCode)
    }

    @Test
    fun `reads a countdown step`() {
        assertEquals(BeltState.COUNTDOWN_2, statusWith(STATUS_BELT_STATE, 8).beltState)
    }

    @Test
    fun `reads the cooldown as a countdown with frozen counters`() {
        assertEquals(
            Status(
                beltState = BeltState.COUNTDOWN_1,
                speed = speedOf(0.0),
                mode = Mode.MANUAL,
                duration = 7205.seconds,
                distance = Distance(737u),
                numberOfSteps = 10239u,
                errorCode = ErrorCode.NONE,
                remoteKey = RemoteKey.NONE,
            ),
            parseStatus(cooldownFrame),
        )
    }

    @Test
    fun `reads a ramp-down's last step as stopped with the belt still moving`() {
        val status = parseStatus(rampDownStoppedFrame)

        assertEquals(BeltState.STOPPED, status?.beltState)
        assertEquals(speedOf(0.8), status?.speed)
    }

    @Test
    fun `reads belt state 02 as PAUSED`() {
        assertEquals(BeltState.PAUSED, statusWith(STATUS_BELT_STATE, 2).beltState)
    }

    @Test
    fun `reads an unknown belt state`() {
        assertEquals(BeltState.UNKNOWN, statusWith(STATUS_BELT_STATE, 12).beltState)
    }

    @Test
    fun `reads the calibration mode`() {
        assertEquals(Mode.CALIBRATION, parseStatus(calibrationStartFrame)?.mode)
    }

    @Test
    fun `reads the child lock mode`() {
        assertEquals(Mode.CHILD_LOCK, parseStatus(childLockFrame)?.mode)
    }

    @Test
    fun `reads standby from child lock and leaving standby back into it`() {
        assertEquals(Mode.STANDBY, parseStatus(childLockStandbyFrame)?.mode)
        assertEquals(Mode.CHILD_LOCK, parseStatus(childLockPowerOnFrame)?.mode)
    }

    @Test
    fun `reads an unknown mode`() {
        assertEquals(Mode.UNKNOWN, statusWith(STATUS_MODE, 6).mode)
    }

    @Test
    fun `reads the long-press mode key`() {
        assertEquals(RemoteKey.LONG_PRESS_MODE, statusWith(STATUS_REMOTE_KEY, 0x81).remoteKey)
    }

    @Test
    fun `reads the calibration key`() {
        assertEquals(RemoteKey.CALIBRATION, parseStatus(calibrationStartFrame)?.remoteKey)
    }

    @Test
    fun `reads an unknown remote key`() {
        assertEquals(RemoteKey.UNKNOWN, statusWith(STATUS_REMOTE_KEY, 5).remoteKey)
    }

    @Test
    fun `ignores other frames for status`() {
        assertNull(parseStatus(deviceInfoFrame))
    }

    private fun statusWith(index: Int, value: Int): Status {
        val frame = statusFrame.copyOf().also { copy -> copy[index] = value.toByte() }
        return assertNotNull(parseStatus(frame))
    }
}
