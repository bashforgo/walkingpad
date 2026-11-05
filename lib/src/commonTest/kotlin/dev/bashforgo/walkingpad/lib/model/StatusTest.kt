package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.model.ErrorCode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class StatusTest {
    private val zero = Status(
        beltState = BeltState.READY,
        speed = Speed(0.0),
        mode = Mode.MANUAL,
        time = Duration.ZERO,
        distance = Distance(0u),
        numberOfSteps = 0u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )

    @Test
    fun hasNoWorkoutWithTimeDistanceAndStepsAt0() {
        assertFalse(zero.hasWorkout)
    }

    @Test
    fun anyCounterAbove0IsAWorkout() {
        assertTrue(zero.copy(time = 1.seconds).hasWorkout)
        assertTrue(zero.copy(distance = Distance(10u)).hasWorkout)
        assertTrue(zero.copy(numberOfSteps = 1u).hasWorkout)
    }

    @Test
    fun idleWhenReadyWithNoWorkout() {
        assertTrue(zero.isIdle)
    }

    @Test
    fun notIdleWhileTheBeltCountsDown() {
        assertFalse(zero.copy(beltState = BeltState.COUNTDOWN_1).isIdle)
    }

    @Test
    fun notIdleDuringAPause() {
        assertFalse(zero.copy(time = 1.seconds).isIdle)
    }

    @Test
    fun startsOnlyFromReadyInManual() {
        assertTrue(zero.canStart)
        assertFalse(zero.copy(mode = Mode.AUTO).canStart)
    }

    @Test
    fun stopsARunningBeltInEitherMode() {
        val running = zero.copy(beltState = BeltState.RUNNING)

        assertTrue(running.canStop)
        assertTrue(running.copy(mode = Mode.AUTO).canStop)
        assertFalse(zero.canStop)
    }

    @Test
    fun takesASpeedOnlyRunningInManual() {
        val running = zero.copy(beltState = BeltState.RUNNING)

        assertTrue(running.canTakeSpeed)
        assertFalse(running.copy(mode = Mode.AUTO).canTakeSpeed)
        assertFalse(zero.canTakeSpeed)
    }

    @Test
    fun takesNoModeWriteInChildLock() {
        val childLock = zero.copy(mode = Mode.CHILD_LOCK)

        assertFalse(childLock.canSetMode(Mode.MANUAL))
        assertFalse(childLock.canSetMode(Mode.AUTO))
        assertTrue(zero.canSetMode(Mode.AUTO))
    }

    @Test
    fun takesStandbyOnlyWithNoWorkoutToClear() {
        assertTrue(zero.canSetMode(Mode.STANDBY))
        assertFalse(zero.copy(time = 1.seconds).canSetMode(Mode.STANDBY))
        assertTrue(zero.copy(time = 1.seconds).canSetMode(Mode.AUTO))
    }

    @Test
    fun takesTheChildLockAndMaxSpeedsAtOnceOnlyWhileTheBeltIsNotRunning() {
        val running = zero.copy(beltState = BeltState.RUNNING)

        assertTrue(zero.canSetChildLock)
        assertTrue(zero.canApplyMaxSpeedsNow)
        assertFalse(running.canSetChildLock)
        assertFalse(running.canApplyMaxSpeedsNow)
    }

    @Test
    fun theHandrailUpRefusesOnlyAutoMode() {
        assertFalse(Handrail.UP.canSetMode(Mode.AUTO))
        assertTrue(Handrail.UP.canSetMode(Mode.MANUAL))
        assertTrue(Handrail.DOWN.canSetMode(Mode.AUTO))
    }
}
