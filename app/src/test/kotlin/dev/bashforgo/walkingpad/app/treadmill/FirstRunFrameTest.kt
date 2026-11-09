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

class FirstRunFrameTest {
    @Test
    fun takesTheCountdownsStepsFromCounters0() {
        val status = withRightSteps(
            statusOf(countdownFromIdleFrame),
            statusOf(wrongStepsFirstRunFrame),
        )

        assertEquals(0u, status.numberOfSteps)
    }

    @Test
    fun takesTheCountdownsStepsWhenContinuing() {
        val status = withRightSteps(
            statusOf(continuingAt39StepsCountdownFrame),
            statusOf(continuingWrongStepsFirstRunFrame),
        )

        assertEquals(39u, status.numberOfSteps)
    }

    @Test
    fun keepsTheRestOfTheFirstRunFrame() {
        val firstRun = statusOf(continuingWrongStepsFirstRunFrame)

        val status = withRightSteps(statusOf(continuingAt39StepsCountdownFrame), firstRun)

        assertEquals(firstRun.copy(numberOfSteps = 39u), status)
    }

    @Test
    fun keepsARunningStatusAfterARunningOne() {
        val running = statusOf(afterWrongStepsFrame)

        assertEquals(running, withRightSteps(statusOf(wrongStepsFirstRunFrame), running))
    }

    @Test
    fun keepsTheCountdownItself() {
        val countdown = statusOf(countdownFromIdleFrame)

        assertEquals(countdown, withRightSteps(statusOf(pausedFrame), countdown))
    }

    @Test
    fun keepsTheFirstStatusSeen() {
        val firstRun = statusOf(wrongStepsFirstRunFrame)

        assertEquals(firstRun, withRightSteps(previousStatus = null, firstRun))
    }
}
