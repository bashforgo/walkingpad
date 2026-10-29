package dev.bashforgo.walkingpad.treadmill

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class FramesTest {
    // Captured from the treadmill: its reply to the info request, followed by a B2 frame.
    private val infoReply = bytes("F8 A5 4D 52 49 15 08 78 05 00 00 00 00 1C 9D 09 1E 7D 84 FD")
    private val recordId = bytes("F8 B2 05 19 6A E3 C5 BC 9E FD")
    private val time = bytes("F8 B2 03 0D 02 48 0C FD")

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

    private fun bytes(hex: String): ByteArray =
        hex.split(" ").map { it.toInt(16).toByte() }.toByteArray()
}
