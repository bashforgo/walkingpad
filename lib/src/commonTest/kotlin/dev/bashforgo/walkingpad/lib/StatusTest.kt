package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class StatusTest {
    @Test
    fun pollsEveryOneAndAHalfThrottleIntervalsByDefault() = runTest {
        assertEquals(750.milliseconds, walkingPad(500.milliseconds).defaultStatusPollInterval)
    }

    @Test
    fun refusesToPollMoreOftenThanTheThrottleAllows() = runTest {
        walkingPad().withConnection { connection ->
            assertFailsWith<IllegalArgumentException> { connection.status(100.milliseconds) }
        }
    }

    @Test
    fun completesWhenTheConnectionEnds() = runTest {
        val walkingPad = walkingPad()

        val statuses = walkingPad.withConnection { connection ->
            launch {
                delay(1000.milliseconds)
                walkingPad.disconnect()
            }
            connection.status().toList()
        }

        // Polls at 0, 300, 600 and 900 ms.
        assertEquals(List(4) { parseStatus(statusReply) }, statuses)
    }

    private fun TestScope.walkingPad(
        throttleInterval: Duration = WalkingPad.DEFAULT_THROTTLE_INTERVAL
    ) = WalkingPad(
        FakePeripheral(backgroundScope.coroutineContext) { listOf(statusReply) },
        throttleInterval
    )
}
