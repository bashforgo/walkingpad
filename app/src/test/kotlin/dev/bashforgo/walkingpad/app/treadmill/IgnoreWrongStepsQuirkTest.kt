@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.app.generic.Consecutive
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
            Consecutive(statusOf(countdownFromIdleFrame), statusOf(wrongStepsFirstRunFrame)),
        )

        assertEquals(0u, status.numberOfSteps)
    }

    @Test
    fun `takes the countdown's steps when continuing`() {
        val status = ignoreWrongStepsQuirk(
            Consecutive(
                statusOf(continuingAt39StepsCountdownFrame),
                statusOf(continuingWrongStepsFirstRunFrame),
            ),
        )

        assertEquals(39u, status.numberOfSteps)
    }

    @Test
    fun `keeps the rest of the first run frame`() {
        val countdown = statusOf(continuingAt39StepsCountdownFrame)
        val firstRun = statusOf(continuingWrongStepsFirstRunFrame)

        val status = ignoreWrongStepsQuirk(Consecutive(countdown, firstRun))

        assertEquals(firstRun.copy(numberOfSteps = 39u), status)
    }

    @Test
    fun `keeps a running status after a running one`() {
        val running = statusOf(afterWrongStepsFrame)

        val status = ignoreWrongStepsQuirk(Consecutive(statusOf(wrongStepsFirstRunFrame), running))

        assertEquals(running, status)
    }

    @Test
    fun `keeps the countdown itself`() {
        val countdown = statusOf(countdownFromIdleFrame)

        assertEquals(
            countdown,
            ignoreWrongStepsQuirk(Consecutive(statusOf(pausedFrame), countdown)),
        )
    }

    @Test
    fun `keeps the first status seen`() {
        val firstRun = statusOf(wrongStepsFirstRunFrame)

        assertEquals(firstRun, ignoreWrongStepsQuirk(Consecutive(previous = null, firstRun)))
    }
}
