@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.rampDownStoppedFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.statusOf
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class StatusTest {
    private val zero = Status(
        beltState = BeltState.READY,
        speed = speedOf(0.0),
        mode = Mode.MANUAL,
        duration = Duration.ZERO,
        distance = Distance(0u),
        numberOfSteps = 0u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )

    @Test
    fun `has no workout with duration, distance and steps at 0`() {
        assertFalse(zero.hasWorkout)
    }

    @Test
    fun `any counter above 0 is a workout`() {
        assertTrue(zero.copy(duration = 1.seconds).hasWorkout)
        assertTrue(zero.copy(distance = Distance(1u)).hasWorkout)
        assertTrue(zero.copy(numberOfSteps = 1u).hasWorkout)
    }

    @Test
    fun `is idle when ready with no workout`() {
        assertTrue(zero.isIdle)
    }

    @Test
    fun `is not idle while the belt counts down`() {
        assertFalse(zero.copy(beltState = BeltState.COUNTDOWN_1).isIdle)
    }

    @Test
    fun `is not idle during a pause`() {
        assertFalse(zero.copy(duration = 1.seconds).isIdle)
    }

    @Test
    fun `belt moves while it runs and in a ramp-down's last step`() {
        assertTrue(zero.copy(beltState = BeltState.RUNNING).isBeltMoving)
        assertTrue(statusOf(rampDownStoppedFrame).isBeltMoving)
        assertTrue(zero.copy(beltState = BeltState.PAUSED, speed = speedOf(0.8)).isBeltMoving)
    }

    @Test
    fun `belt is still when stopped or paused at 0, or ready`() {
        assertFalse(zero.copy(beltState = BeltState.STOPPED).isBeltMoving)
        assertFalse(zero.copy(beltState = BeltState.PAUSED).isBeltMoving)
        assertFalse(zero.isBeltMoving)
    }

    @Test
    fun `starts only from ready in manual`() {
        assertTrue(zero.canStart)
        assertFalse(zero.copy(mode = Mode.AUTO).canStart)
    }

    @Test
    fun `stops a running belt in either mode`() {
        val running = zero.copy(beltState = BeltState.RUNNING)

        assertTrue(running.canStop)
        assertTrue(running.copy(mode = Mode.AUTO).canStop)
        assertFalse(zero.canStop)
    }

    @Test
    fun `takes a speed only while running in manual`() {
        val running = zero.copy(beltState = BeltState.RUNNING)

        assertTrue(running.canTakeSpeed)
        assertFalse(running.copy(mode = Mode.AUTO).canTakeSpeed)
        assertFalse(zero.canTakeSpeed)
    }

    @Test
    fun `takes only standby in child lock`() {
        val childLock = zero.copy(mode = Mode.CHILD_LOCK)

        assertFalse(childLock.canSetMode(Mode.MANUAL))
        assertFalse(childLock.canSetMode(Mode.AUTO))
        assertTrue(childLock.canSetMode(Mode.STANDBY))
        assertTrue(zero.canSetMode(Mode.AUTO))
    }

    @Test
    fun `takes standby whatever the workout`() {
        assertTrue(zero.canSetMode(Mode.STANDBY))
        assertTrue(zero.copy(duration = 1.seconds).canSetMode(Mode.STANDBY))
    }

    @Test
    fun `takes the child lock and max speeds at once only while the belt is not running`() {
        val running = zero.copy(beltState = BeltState.RUNNING)

        assertTrue(zero.canSetChildLock)
        assertTrue(zero.canApplyMaxSpeedsNow)
        assertFalse(running.canSetChildLock)
        assertFalse(running.canApplyMaxSpeedsNow)
    }

    @Test
    fun `the handrail up refuses only auto mode`() {
        assertFalse(Handrail.UP.canSetMode(Mode.AUTO))
        assertTrue(Handrail.UP.canSetMode(Mode.MANUAL))
        assertTrue(Handrail.DOWN.canSetMode(Mode.AUTO))
    }
}
