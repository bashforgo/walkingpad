@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.speedOf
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
        speed = speedOf(3.5),
        mode = Mode.MANUAL,
        duration = 12.minutes,
        distance = TreadmillDistance(70u),
        numberOfSteps = 1100u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )
    private val workoutClock = WorkoutClock(at - walking.duration)

    @Test
    fun `starts at the duration of the first status while running`() {
        assertEquals(workoutClock, WorkoutClock.at(walking, at, Phase.Running, previous = null))
    }

    @Test
    fun `stops outside running`() {
        assertNull(WorkoutClock.at(walking, at, Phase.RampingDown, workoutClock))
    }

    @Test
    fun `shows whole seconds`() {
        assertEquals(walking.duration + 1.seconds, workoutClock.durationAt(at + 1.9.seconds))
    }

    @Test
    fun `ticks at the next whole second`() {
        assertEquals(800.milliseconds, workoutClock.untilNextTick(at + 1.2.seconds))
    }

    @Test
    fun `ticks a second later on a whole second`() {
        assertEquals(1.seconds, workoutClock.untilNextTick(at + 1.seconds))
    }

    @Test
    fun `holds while it shows the duration`() {
        assertEquals(workoutClock, after(walking.duration + 1.seconds, at + 1.9.seconds))
    }

    @Test
    fun `holds while a second ahead of a status a round-trip old`() {
        assertEquals(workoutClock, after(walking.duration, at + 1.2.seconds))
    }

    @Test
    fun `moves earlier when the duration ticks before it`() {
        val earlier = WorkoutClock(at - 200.milliseconds - walking.duration)

        assertEquals(earlier, after(walking.duration + 1.seconds, at + 0.8.seconds))
    }

    @Test
    fun `restarts when the duration stops`() {
        val restarted = WorkoutClock(at + 2.seconds - walking.duration)

        assertEquals(restarted, after(walking.duration, at + 2.seconds))
    }

    @Test
    fun `restarts when the duration starts over`() {
        assertEquals(WorkoutClock(at + 1.seconds), after(Duration.ZERO, at + 1.seconds))
    }

    /** [workoutClock] after a running status with [duration], received at [receivedAt]. */
    private fun after(duration: Duration, receivedAt: Instant): WorkoutClock? =
        WorkoutClock.at(walking.copy(duration = duration), receivedAt, Phase.Running, workoutClock)
}
