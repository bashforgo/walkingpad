@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.bytes
import dev.bashforgo.walkingpad.lib.testing.deviceInfoFrame
import dev.bashforgo.walkingpad.lib.testing.durationFrame
import dev.bashforgo.walkingpad.lib.testing.recordIdFrame
import dev.bashforgo.walkingpad.lib.testing.splitFrames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class FramesTest {
    @Test
    fun `splits frames sharing a notification`() = runTest {
        assertFrames(
            listOf(deviceInfoFrame, recordIdFrame, durationFrame),
            deviceInfoFrame + recordIdFrame,
            durationFrame,
        )
    }

    @Test
    fun `splits a frame with an end byte inside a value`() = runTest {
        assertFrames(splitFrames, splitFrames.reduce(ByteArray::plus))
    }

    @Test
    fun `joins a frame split across notifications`() = runTest {
        assertFrames(
            listOf(deviceInfoFrame),
            deviceInfoFrame.copyOfRange(0, 7),
            deviceInfoFrame.copyOfRange(7, 20),
        )
    }

    @Test
    fun `skips a frame with a bad checksum`() = runTest {
        val corrupt = deviceInfoFrame.copyOf().also { frame ->
            frame[18] = (frame[18] + 1).toByte()
        }
        assertFrames(listOf(durationFrame), corrupt, durationFrame)
    }

    @Test
    fun `drops a frame cut off after its start byte`() = runTest {
        /** Captured on Android at the default MTU: a B2 frame, then the start of one cut off. */
        val cutOff = bytes("F8 B2 0E 02 00 00 0B 00 00 09 13 00 19 6A E9 2C 0F 90 FD F8")
        val status = bytes("F8 A2 00 00 01 00 00 31 00 00 00 00 00 05 00 00 00 00 D9 FD")

        assertFrames(listOf(cutOff.copyOfRange(0, 19), status), cutOff, status)
    }

    @Test
    fun `skips bytes before a frame`() = runTest {
        assertFrames(listOf(durationFrame), bytes("00 FD 12") + durationFrame)
    }

    private suspend fun assertFrames(expected: List<ByteArray>, vararg notifications: ByteArray) {
        assertEquals(
            expected.map(ByteArray::toList),
            flowOf(*notifications).frames().toList().map(ByteArray::toList),
        )
    }
}
