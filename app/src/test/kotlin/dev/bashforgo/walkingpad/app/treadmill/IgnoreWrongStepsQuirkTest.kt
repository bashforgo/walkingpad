@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.afterWrongStepsFrame
import dev.bashforgo.walkingpad.lib.testing.continuingAt39StepsCountdownFrame
import dev.bashforgo.walkingpad.lib.testing.continuingWrongStepsFirstRunFrame
import dev.bashforgo.walkingpad.lib.testing.countdownFromIdleFrame
import dev.bashforgo.walkingpad.lib.testing.pausedFrame
import dev.bashforgo.walkingpad.lib.testing.statusOf
import dev.bashforgo.walkingpad.lib.testing.wrongStepsFirstRunFrame
import kotlin.test.Test
import kotlin.test.assertEquals

class IgnoreWrongStepsQuirkTest {
    @Test
    fun `takes the countdown's steps from counters at 0`() {
        val status = ignoreWrongStepsQuirk(
            statusOf(countdownFromIdleFrame),
            statusOf(wrongStepsFirstRunFrame),
        )

        assertEquals(0u, status.numberOfSteps)
    }

    @Test
    fun `takes the countdown's steps when continuing`() {
        val status = ignoreWrongStepsQuirk(
            statusOf(continuingAt39StepsCountdownFrame),
            statusOf(continuingWrongStepsFirstRunFrame),
        )

        assertEquals(39u, status.numberOfSteps)
    }

    @Test
    fun `keeps the rest of the first run frame`() {
        val firstRun = statusOf(continuingWrongStepsFirstRunFrame)

        val status = ignoreWrongStepsQuirk(statusOf(continuingAt39StepsCountdownFrame), firstRun)

        assertEquals(firstRun.copy(numberOfSteps = 39u), status)
    }

    @Test
    fun `keeps a running status after a running one`() {
        val running = statusOf(afterWrongStepsFrame)

        assertEquals(running, ignoreWrongStepsQuirk(statusOf(wrongStepsFirstRunFrame), running))
    }

    @Test
    fun `keeps the countdown itself`() {
        val countdown = statusOf(countdownFromIdleFrame)

        assertEquals(countdown, ignoreWrongStepsQuirk(statusOf(pausedFrame), countdown))
    }

    @Test
    fun `keeps the first status seen`() {
        val firstRun = statusOf(wrongStepsFirstRunFrame)

        assertEquals(firstRun, ignoreWrongStepsQuirk(previousStatus = null, firstRun))
    }
}
