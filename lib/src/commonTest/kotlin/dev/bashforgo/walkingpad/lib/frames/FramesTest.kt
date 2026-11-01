package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.bytes
import dev.bashforgo.walkingpad.lib.infoReply
import dev.bashforgo.walkingpad.lib.recordId
import dev.bashforgo.walkingpad.lib.splitReply
import dev.bashforgo.walkingpad.lib.timeReply
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class FramesTest {
    @Test
    fun splitsFramesSharingANotification() = runTest {
        assertFrames(listOf(infoReply, recordId, timeReply), infoReply + recordId, timeReply)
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
        val corrupt = infoReply.copyOf().also { frame -> frame[18] = (frame[18] + 1).toByte() }
        assertFrames(listOf(timeReply), corrupt, timeReply)
    }

    @Test
    fun skipsBytesBeforeAFrame() = runTest {
        assertFrames(listOf(timeReply), bytes("00 FD 12") + timeReply)
    }

    private suspend fun assertFrames(expected: List<ByteArray>, vararg notifications: ByteArray) {
        assertEquals(
            expected.map(ByteArray::toList),
            flowOf(*notifications).frames().toList().map(ByteArray::toList)
        )
    }
}
