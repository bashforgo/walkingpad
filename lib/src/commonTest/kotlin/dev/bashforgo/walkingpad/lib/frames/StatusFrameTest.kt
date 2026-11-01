package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.bytes
import dev.bashforgo.walkingpad.lib.infoReply
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.statusReply
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

private const val STATUS_BELT_STATE = 2
private const val STATUS_MODE = 4
private const val STATUS_REMOTE_KEY = 16

// Captured from the treadmill: the answer to starting the calibration, and a poll reply while
// the child lock is on.
private val calibrationStartReply =
    bytes("F8 A2 09 00 04 00 00 00 00 00 00 00 00 00 01 00 11 00 C1 FD")
private val childLockReply = bytes("F8 A2 00 00 05 00 00 00 00 00 00 00 00 00 01 00 00 00 A8 FD")

class StatusFrameTest {
    @Test
    fun statusRequestIsTheReadOnlyPoll() {
        assertContentEquals(bytes("F7 A2 00 00 A2 FD"), statusRequest.frame)
    }

    @Test
    fun parsesStatusReply() {
        assertEquals(
            Status(
                beltState = BeltState.RUNNING,
                speed = Speed(4.0),
                mode = Mode.MANUAL,
                time = 1900.seconds,
                distance = Distance(2100u),
                steps = 2864u,
                errorCode = 0u,
                remoteKey = RemoteKey.NONE
            ),
            parseStatus(statusReply)
        )
    }

    @Test
    fun readsBeltStateFFAsLockOff() {
        assertEquals(BeltState.LOCK_OFF, statusWith(STATUS_BELT_STATE, 0xFF).beltState)
    }

    @Test
    fun readsCountdownStep() {
        assertEquals(BeltState.COUNTDOWN_2, statusWith(STATUS_BELT_STATE, 8).beltState)
    }

    @Test
    fun readsUnknownBeltState() {
        assertEquals(BeltState.UNKNOWN, statusWith(STATUS_BELT_STATE, 12).beltState)
    }

    @Test
    fun readsCalibrationMode() {
        assertEquals(Mode.CALIBRATION, parseStatus(calibrationStartReply)?.mode)
    }

    @Test
    fun readsChildLockMode() {
        assertEquals(Mode.CHILD_LOCK, parseStatus(childLockReply)?.mode)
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
        assertEquals(RemoteKey.CALIBRATION, parseStatus(calibrationStartReply)?.remoteKey)
    }

    @Test
    fun readsUnknownRemoteKey() {
        assertEquals(RemoteKey.UNKNOWN, statusWith(STATUS_REMOTE_KEY, 5).remoteKey)
    }

    @Test
    fun ignoresOtherFramesForStatus() {
        assertNull(parseStatus(infoReply))
    }

    private fun statusWith(index: Int, value: Int): Status {
        val frame = statusReply.copyOf().also { it[index] = value.toByte() }
        return assertNotNull(parseStatus(frame))
    }
}
