package dev.bashforgo.walkingpad.lib

import kotlin.test.Test
import kotlin.test.assertEquals

class ReplyTest {
    private val notSent = Reply.NotSent("Not sent")

    @Test
    fun `map transforms a received value`() {
        assertEquals(Reply.Received(2), Reply.Received(1).map { value -> value + 1 })
    }

    @Test
    fun `mapNotNull is no reply for null`() {
        assertEquals(Reply.NoReply, Reply.Received(1).mapNotNull { null })
    }

    @Test
    fun `then passes any other reply on without calling next`() {
        val replies = listOf(notSent, Reply.NoReply, Reply.Disconnected)

        assertEquals(replies, replies.map { reply -> reply.then<Int, Int> { error("Called") } })
    }
}
