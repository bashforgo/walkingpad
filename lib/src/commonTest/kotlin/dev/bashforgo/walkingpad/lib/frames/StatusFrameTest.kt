@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.bytes
import dev.bashforgo.walkingpad.lib.testing.calibrationStartFrame
import dev.bashforgo.walkingpad.lib.testing.childLockFrame
import dev.bashforgo.walkingpad.lib.testing.childLockStandbyFrame
import dev.bashforgo.walkingpad.lib.testing.childLockWakeFrame
import dev.bashforgo.walkingpad.lib.testing.cooldownFrame
import dev.bashforgo.walkingpad.lib.testing.deviceInfoFrame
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
    fun statusRequestIsTheReadOnlyPoll() {
        assertContentEquals(bytes("F7 A2 00 00 A2 FD"), statusRequest.frame)
    }

    @Test
    fun parsesStatusFrame() {
        assertEquals(
            Status(
                beltState = BeltState.RUNNING,
                speed = Speed(4.0),
                mode = Mode.MANUAL,
                time = 1900.seconds,
                distance = Distance(2100u),
                numberOfSteps = 2864u,
                errorCode = ErrorCode.NONE,
                remoteKey = RemoteKey.NONE,
            ),
            parseStatus(statusFrame),
        )
    }

    @Test
    fun readsBeltStateFFAsSafetyPinOut() {
        assertEquals(BeltState.SAFETY_PIN_OUT, statusWith(STATUS_BELT_STATE, 0xFF).beltState)
    }

    @Test
    fun readsBeltState11AsSafetyPinOut() {
        assertEquals(BeltState.SAFETY_PIN_OUT, statusWith(STATUS_BELT_STATE, 11).beltState)
    }

    @Test
    fun readsTheErrorCodeAsTheConsoleNumbersIt() {
        assertEquals(ErrorCode.LOW_VOLTAGE, statusWith(STATUS_ERROR_CODE, 4).errorCode)
    }

    @Test
    fun readsAnErrorCodeOutsideTheManualAsUnknown() {
        assertEquals(ErrorCode.UNKNOWN, statusWith(STATUS_ERROR_CODE, 0xE0).errorCode)
    }

    @Test
    fun readsCountdownStep() {
        assertEquals(BeltState.COUNTDOWN_2, statusWith(STATUS_BELT_STATE, 8).beltState)
    }

    @Test
    fun readsCooldownAsCountdownWithFrozenCounters() {
        assertEquals(
            Status(
                beltState = BeltState.COUNTDOWN_1,
                speed = Speed(0.0),
                mode = Mode.MANUAL,
                time = 7205.seconds,
                distance = Distance(7370u),
                numberOfSteps = 10239u,
                errorCode = ErrorCode.NONE,
                remoteKey = RemoteKey.NONE,
            ),
            parseStatus(cooldownFrame),
        )
    }

    @Test
    fun readsUnknownBeltState() {
        assertEquals(BeltState.UNKNOWN, statusWith(STATUS_BELT_STATE, 12).beltState)
    }

    @Test
    fun readsCalibrationMode() {
        assertEquals(Mode.CALIBRATION, parseStatus(calibrationStartFrame)?.mode)
    }

    @Test
    fun readsChildLockMode() {
        assertEquals(Mode.CHILD_LOCK, parseStatus(childLockFrame)?.mode)
    }

    @Test
    fun readsStandbyFromChildLockAndTheWakeBackIntoIt() {
        assertEquals(Mode.STANDBY, parseStatus(childLockStandbyFrame)?.mode)
        assertEquals(Mode.CHILD_LOCK, parseStatus(childLockWakeFrame)?.mode)
    }

    @Test
    fun readsUnknownMode() {
        assertEquals(Mode.UNKNOWN, statusWith(STATUS_MODE, 6).mode)
    }

    @Test
    fun readsLongPressModeKey() {
        assertEquals(RemoteKey.LONG_PRESS_MODE, statusWith(STATUS_REMOTE_KEY, 0x81).remoteKey)
    }

    @Test
    fun readsCalibrationKey() {
        assertEquals(RemoteKey.CALIBRATION, parseStatus(calibrationStartFrame)?.remoteKey)
    }

    @Test
    fun readsUnknownRemoteKey() {
        assertEquals(RemoteKey.UNKNOWN, statusWith(STATUS_REMOTE_KEY, 5).remoteKey)
    }

    @Test
    fun ignoresOtherFramesForStatus() {
        assertNull(parseStatus(deviceInfoFrame))
    }

    private fun statusWith(index: Int, value: Int): Status {
        val frame = statusFrame.copyOf().also { copy -> copy[index] = value.toByte() }
        return assertNotNull(parseStatus(frame))
    }
}
