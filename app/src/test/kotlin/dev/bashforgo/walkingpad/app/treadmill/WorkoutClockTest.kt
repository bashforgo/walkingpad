package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class WorkoutClockTest {
    private val at = Instant.parse("2026-11-12T08:00:00Z")
    private val walking = Status(
        beltState = BeltState.RUNNING,
        speed = Speed(3.5),
        mode = Mode.MANUAL,
        time = 12.minutes,
        distance = Distance(700u),
        numberOfSteps = 1100u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )
    private val workoutClock = WorkoutClock(at - walking.time)

    @Test
    fun startsAtTheTimeOfTheFirstStatusWhileRunning() {
        assertEquals(workoutClock, WorkoutClock.at(walking, at, Phase.Running, previous = null))
    }

    @Test
    fun stopsOutsideRunning() {
        assertNull(WorkoutClock.at(walking, at, Phase.RampingDown, workoutClock))
    }

    @Test
    fun showsWholeSeconds() {
        assertEquals(walking.time + 1.seconds, workoutClock.timeAt(at + 1.9.seconds))
    }

    @Test
    fun ticksAtTheNextWholeSecond() {
        assertEquals(800.milliseconds, workoutClock.untilNextTick(at + 1.2.seconds))
    }

    @Test
    fun ticksASecondLaterOnAWholeSecond() {
        assertEquals(1.seconds, workoutClock.untilNextTick(at + 1.seconds))
    }

    @Test
    fun holdsWhileItShowsTheTime() {
        assertEquals(workoutClock, after(walking.time + 1.seconds, at + 1.9.seconds))
    }

    @Test
    fun holdsWhileASecondAheadOfAStatusARoundTripOld() {
        assertEquals(workoutClock, after(walking.time, at + 1.2.seconds))
    }

    @Test
    fun movesEarlierWhenTheTimeTicksBeforeIt() {
        val earlier = WorkoutClock(at - 200.milliseconds - walking.time)

        assertEquals(earlier, after(walking.time + 1.seconds, at + 0.8.seconds))
    }

    @Test
    fun restartsWhenTheTimeStops() {
        val restarted = WorkoutClock(at + 2.seconds - walking.time)

        assertEquals(restarted, after(walking.time, at + 2.seconds))
    }

    @Test
    fun restartsWhenTheTimeStartsOver() {
        assertEquals(WorkoutClock(at + 1.seconds), after(Duration.ZERO, at + 1.seconds))
    }

    /** [workoutClock] after a running status with [time], received at [receivedAt]. */
    private fun after(time: Duration, receivedAt: Instant): WorkoutClock? =
        WorkoutClock.at(walking.copy(time = time), receivedAt, Phase.Running, workoutClock)
}
