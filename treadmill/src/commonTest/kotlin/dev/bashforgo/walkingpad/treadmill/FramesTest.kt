package dev.bashforgo.walkingpad.treadmill

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

private const val STATUS_BELT_STATE = 2
private const val STATUS_MODE = 4
private const val STATUS_REMOTE_KEY = 16

class FramesTest {
    // Captured from the treadmill: its reply to the info request, followed by a B2 frame.
    private val infoReply = bytes("F8 A5 4D 52 49 15 08 78 05 00 00 00 00 1C 9D 09 1E 7D 84 FD")
    private val recordId = bytes("F8 B2 05 19 6A E3 C5 BC 9E FD")
    private val time = bytes("F8 B2 03 0D 02 48 0C FD")

    // Captured from the treadmill, running in manual mode.
    private val statusReply = bytes("F8 A2 01 28 01 00 07 6C 00 00 D2 00 0B 30 00 00 00 00 4C FD")

    @Test
    fun deviceInfoRequestCarriesUtcSecondsAndChecksum() {
        assertContentEquals(
            bytes("F7 A5 6A E3 C8 03 00 00 BD FD"),
            deviceInfoRequest(Instant.fromEpochSeconds(0x6AE3C803))
        )
    }

    @Test
    fun parsesInfoReply() {
        assertEquals(
            DeviceInfo(
                model = "RI",
                sportSpeed = Speed(12.0),
                minimumSpeed = Speed(0.5),
                firmwareVersion = 9,
                protocolVersion = 30
            ),
            parseDeviceInfo(infoReply)
        )
    }

    @Test
    fun ignoresOtherFramesForInfo() {
        assertNull(parseDeviceInfo(recordId))
    }

    @Test
    fun statusRequestIsTheReadOnlyPoll() {
        assertContentEquals(bytes("F7 A2 00 00 A2 FD"), statusRequest)
    }

    @Test
    fun parsesStatusReply() {
        assertEquals(
            Status(
                beltState = BeltState.RUNNING,
                speed = Speed(4.0),
                mode = Mode.MANUAL,
                time = 1900.seconds,
                distanceMeters = 2100,
                steps = 2864,
                errorCode = 0,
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
    fun readsUnknownMode() {
        assertEquals(Mode.UNKNOWN, statusWith(STATUS_MODE, 4).mode)
    }

    @Test
    fun readsLongPressModeKey() {
        assertEquals(RemoteKey.LONG_PRESS_MODE, statusWith(STATUS_REMOTE_KEY, 0x81).remoteKey)
    }

    @Test
    fun readsUnknownRemoteKey() {
        assertEquals(RemoteKey.UNKNOWN, statusWith(STATUS_REMOTE_KEY, 5).remoteKey)
    }

    @Test
    fun ignoresOtherFramesForStatus() {
        assertNull(parseStatus(infoReply))
    }

    @Test
    fun splitsFramesSharingANotification() = runTest {
        assertFrames(listOf(infoReply, recordId, time), infoReply + recordId, time)
    }

    @Test
    fun joinsAFrameSplitAcrossNotifications() = runTest {
        assertFrames(listOf(infoReply), infoReply.copyOfRange(0, 7), infoReply.copyOfRange(7, 20))
    }

    @Test
    fun skipsAFrameWithBadChecksum() = runTest {
        val corrupt = infoReply.copyOf().also { it[18] = (it[18] + 1).toByte() }
        assertFrames(listOf(time), corrupt, time)
    }

    @Test
    fun skipsBytesBeforeAFrame() = runTest {
        assertFrames(listOf(time), bytes("00 FD 12") + time)
    }

    private suspend fun assertFrames(expected: List<ByteArray>, vararg notifications: ByteArray) {
        assertEquals(
            expected.map { it.toList() },
            flowOf(*notifications).frames().toList().map { it.toList() }
        )
    }

    private fun statusWith(index: Int, value: Int): Status {
        val frame = statusReply.copyOf().also { it[index] = value.toByte() }
        return assertNotNull(parseStatus(frame))
    }

    private fun bytes(hex: String): ByteArray =
        hex.split(" ").map { it.toInt(16).toByte() }.toByteArray()
}
