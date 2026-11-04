package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.speedRequest
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ExchangeTest {
    @Test
    fun returnsTheFirstReplyParseAccepts() = runTest {
        val walkingPad = walkingPad { listOf(legacyParametersFrame, statusFrame) }

        val status = walkingPad.withConnection { connection ->
            connection.exchange(statusRequest, ::parseStatus)
        }

        assertEquals(Reply.Received(assertNotNull(parseStatus(statusFrame))), status)
    }

    @Test
    fun isNoReplyWhenNoneComesInTime() = runTest {
        val walkingPad = walkingPad { emptyList() }

        assertEquals(
            Reply.NoReply,
            walkingPad.withConnection { connection ->
                connection.exchange(statusRequest, ::parseStatus)
            },
        )
    }

    @Test
    fun countsTheTimeoutFromTheWriteNotTheQueue() = runTest {
        val walkingPad = walkingPad(throttleInterval = 500.milliseconds) { request ->
            if (request.contentEquals(statusRequest.frame)) listOf(statusFrame) else emptyList()
        }

        val status = walkingPad.withConnection { connection ->
            launch { connection.enqueue(speedRequest(Speed(2.0))) }
            launch { connection.enqueue(speedRequest(Speed(3.0))) }
            connection.exchange(statusRequest, ::parseStatus, timeout = 100.milliseconds)
        }

        assertEquals(Reply.Received(assertNotNull(parseStatus(statusFrame))), status)
    }

    private fun TestScope.walkingPad(
        throttleInterval: Duration = WalkingPad.DEFAULT_THROTTLE_INTERVAL,
        notificationsFor: (ByteArray) -> List<ByteArray>,
    ) = WalkingPad(
        FakePeripheral(backgroundScope.coroutineContext, notificationsFor = notificationsFor),
        throttleInterval,
    )
}
