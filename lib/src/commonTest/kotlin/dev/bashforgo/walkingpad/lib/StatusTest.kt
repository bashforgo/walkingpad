package dev.bashforgo.walkingpad.lib

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class StatusTest {
    @Test
    fun pollsEveryOneAndAHalfThrottleIntervalsByDefault() = runTest {
        assertEquals(750.milliseconds, walkingPad(500.milliseconds).defaultStatusPollInterval)
    }

    @Test
    fun refusesToPollMoreOftenThanTheThrottleAllows() = runTest {
        assertFailsWith<IllegalArgumentException> { walkingPad().status(100.milliseconds) }
    }

    private fun TestScope.walkingPad(
        throttleInterval: Duration = WalkingPad.DEFAULT_THROTTLE_INTERVAL
    ) = WalkingPad(
        FakePeripheral(backgroundScope.coroutineContext) {
            emptyList()
        },
        throttleInterval
    )
}
