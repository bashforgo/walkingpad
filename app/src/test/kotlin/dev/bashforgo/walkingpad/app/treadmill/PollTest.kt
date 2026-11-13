package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.Reply
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class PollTest {
    @Test
    fun `skips a read with no reply and ends when disconnected`() = runTest {
        val replies = mutableListOf(
            Reply.NoReply,
            Reply.Received(1),
            Reply.Received(2),
            Reply.Disconnected,
        )

        assertEquals(listOf(1, 2), poll(1.seconds) { replies.removeFirst() }.toList())
    }
}
