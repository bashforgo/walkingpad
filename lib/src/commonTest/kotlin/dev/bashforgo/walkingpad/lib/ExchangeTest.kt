@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.speedRequest
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.legacyParametersFrame
import dev.bashforgo.walkingpad.lib.testing.readyAutoFrame
import dev.bashforgo.walkingpad.lib.testing.readyManualFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ExchangeTest {
    @Test
    fun `returns the first frame parse accepts`() = runTest {
        val walkingPad = walkingPad { listOf(legacyParametersFrame, statusFrame) }

        val status = walkingPad.withConnection { connection ->
            connection.exchange(statusRequest, ::parseStatus)
        }

        assertEquals(Reply.Received(assertNotNull(parseStatus(statusFrame))), status)
    }

    @Test
    fun `is NoReply when none comes in time`() = runTest {
        val walkingPad = walkingPad { emptyList() }

        assertEquals(
            Reply.NoReply,
            walkingPad.withConnection { connection ->
                connection.exchange(statusRequest, ::parseStatus)
            },
        )
    }

    @Test
    fun `counts the timeout from the write, not the queue`() = runTest {
        val walkingPad = walkingPad(throttleInterval = 500.milliseconds) { request ->
            if (request.contentEquals(statusRequest.frame)) listOf(statusFrame) else emptyList()
        }

        val status = walkingPad.withConnection { connection ->
            launch { connection.enqueue(speedRequest(speedOf(2.0))) }
            launch { connection.enqueue(speedRequest(speedOf(3.0))) }
            connection.exchange(statusRequest, ::parseStatus, timeout = 100.milliseconds)
        }

        assertEquals(Reply.Received(assertNotNull(parseStatus(statusFrame))), status)
    }

    /**
     * The status request is queued behind the speed request, so that one's frames come while it
     * waits.
     */
    @Test
    fun `never takes a frame from before its request`() = runTest {
        val walkingPad = walkingPad(throttleInterval = 500.milliseconds) { request ->
            if (request.contentEquals(statusRequest.frame)) {
                listOf(readyAutoFrame)
            } else {
                listOf(readyManualFrame)
            }
        }

        val status = walkingPad.withConnection { connection ->
            launch { connection.enqueue(speedRequest(speedOf(2.0))) }
            connection.exchange(statusRequest, ::parseStatus)
        }

        assertEquals(Reply.Received(assertNotNull(parseStatus(readyAutoFrame))), status)
    }

    /**
     * The status request is written 500 ms after the speed request; it holds the frames until
     * then.
     */
    @Test
    fun `a request waiting to be written does not hold back another reply`() = runTest {
        val walkingPad = walkingPad(throttleInterval = 500.milliseconds) { request ->
            if (request.contentEquals(statusRequest.frame)) {
                emptyList()
            } else {
                listOf(legacyParametersFrame, legacyParametersFrame, statusFrame)
            }
        }

        val status = walkingPad.withConnection { connection ->
            val speedReply = async(start = CoroutineStart.UNDISPATCHED) {
                connection.exchange(speedRequest(speedOf(2.0)), ::parseStatus, 100.milliseconds)
            }
            launch(start = CoroutineStart.UNDISPATCHED) {
                connection.exchange(statusRequest, ::parseStatus, 100.milliseconds)
            }
            speedReply.await()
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
