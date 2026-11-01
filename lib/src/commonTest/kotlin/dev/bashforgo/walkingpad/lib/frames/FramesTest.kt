package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.bytes
import dev.bashforgo.walkingpad.lib.infoReply
import dev.bashforgo.walkingpad.lib.recordId
import dev.bashforgo.walkingpad.lib.splitReply
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class FramesTest {
    // Captured from the treadmill, right after the info reply and record ID.
    private val time = bytes("F8 B2 03 0D 02 48 0C FD")

    @Test
    fun splitsFramesSharingANotification() = runTest {
        assertFrames(listOf(infoReply, recordId, time), infoReply + recordId, time)
    }

    @Test
    fun splitsAReplyWithAnEndByteInsideAValue() = runTest {
        assertFrames(splitReply, splitReply.reduce(ByteArray::plus))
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
            expected.map(ByteArray::toList),
            flowOf(*notifications).frames().toList().map(ByteArray::toList)
        )
    }
}
