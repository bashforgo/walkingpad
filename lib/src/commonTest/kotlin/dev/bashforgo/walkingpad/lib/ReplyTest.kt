package dev.bashforgo.walkingpad.lib

import kotlin.test.Test
import kotlin.test.assertEquals

class ReplyTest {
    private val notSent = Reply.NotSent("Not sent")

    @Test
    fun mapTransformsAReceivedValue() {
        assertEquals(Reply.Received(2), Reply.Received(1).map { value -> value + 1 })
    }

    @Test
    fun mapNotNullIsNoReplyForNull() {
        assertEquals(Reply.NoReply, Reply.Received(1).mapNotNull { null })
    }

    @Test
    fun thenPassesAnyOtherReplyOnWithoutCallingNext() {
        val replies = listOf(notSent, Reply.NoReply, Reply.Disconnected)

        assertEquals(replies, replies.map { reply -> reply.then<Int, Int> { error("Called") } })
    }
}
