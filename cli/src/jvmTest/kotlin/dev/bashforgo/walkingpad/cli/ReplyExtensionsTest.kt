package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.CliktError
import dev.bashforgo.walkingpad.lib.Reply
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ReplyExtensionsTest {
    @Test
    fun `orFail is the received value`() {
        assertEquals(1, Reply.Received(1).orFail())
    }

    @Test
    fun `orFail fails the command with the NotSent message`() {
        val error = assertFailsWith<CliktError> { Reply.NotSent("Not sent: ready").orFail() }

        assertEquals("Not sent: ready", error.message)
    }

    @Test
    fun `orFail fails the command on NoReply and Disconnected`() {
        listOf(Reply.NoReply, Reply.Disconnected).forEach { reply ->
            assertFailsWith<CliktError> { reply.orFail() }
        }
    }
}
