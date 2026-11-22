@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.afterWrongStepsFrame
import dev.bashforgo.walkingpad.lib.testing.continuingAfterWrongStepsFrame
import dev.bashforgo.walkingpad.lib.testing.continuingAt39StepsCountdownFrame
import dev.bashforgo.walkingpad.lib.testing.continuingCountdownFrame
import dev.bashforgo.walkingpad.lib.testing.continuingFirstRunFrame
import dev.bashforgo.walkingpad.lib.testing.continuingWrongStepsFirstRunFrame
import dev.bashforgo.walkingpad.lib.testing.cooldownFrame
import dev.bashforgo.walkingpad.lib.testing.countdownFromIdleFrame
import dev.bashforgo.walkingpad.lib.testing.firstRunFrame
import dev.bashforgo.walkingpad.lib.testing.idleRecordIdFrame
import dev.bashforgo.walkingpad.lib.testing.pausedFrame
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.rawValueOf
import dev.bashforgo.walkingpad.lib.testing.readyIdleFrame
import dev.bashforgo.walkingpad.lib.testing.runningHourFrame
import dev.bashforgo.walkingpad.lib.testing.runningHourPropertiesFrame
import dev.bashforgo.walkingpad.lib.testing.runningHourRecordIdFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.standbyFrame
import dev.bashforgo.walkingpad.lib.testing.standbyPropertiesFrames
import dev.bashforgo.walkingpad.lib.testing.standbyWhileRunningFrame
import dev.bashforgo.walkingpad.lib.testing.startRecordIdFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.testing.statusOf
import dev.bashforgo.walkingpad.lib.testing.wrongStepsFirstRunFrame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class WorkoutStateTest {
    private val start = Instant.parse("2026-11-03T08:00:00Z")
    private val idleRecordId = Instant.parse("2026-11-03T07:00:00Z")
    private val recordId = Instant.parse("2026-11-03T08:00:20Z")
    private val laterRecordId = Instant.parse("2026-11-03T08:30:00Z")

    /** Captured: running at 4.0 km/h in manual mode. */
    private val capturedRunning = statusOf(statusFrame)

    /** Captured: ready in manual mode with the counters at 0. */
    private val idle = statusOf(readyIdleFrame)

    private val firstRun = running(Duration.ZERO).copy(speed = speedOf(0.0))

    @Test
    fun `stays without a workout through the countdown`() {
        val replay = Replay()
            .status(idle)
            .countdown(idle)

        assertIs<WorkoutState.None>(replay.workoutState)
    }

    @Test
    fun `starts when the counters rise`() {
        val replay = Replay()
            .status(idle)
            .countdown(idle)
            .status(firstRun)

        assertIs<WorkoutState.None>(replay.workoutState)
        replay.status(running(1.seconds))
        assertEquals(replay.at - 1.seconds, replay.workout().startedAt)
    }

    @Test
    fun `takes the countdown's steps in the first run frame`() {
        val replay = Replay()
            .status(idle)
            .countdown(idle)
            .status(firstRun.copy(numberOfSteps = 9007u))
            .run(to = 3.seconds)

        assertEquals(running(3.seconds).numberOfSteps, replay.workout().numberOfSteps)
        assertEquals(listOf(2u, 4u, 6u), replay.numbersOfSteps())
    }

    @Test
    fun `takes the countdown's steps in the first run frame when continuing`() {
        val stop = stopped(60.seconds)
        val replay = startedWorkout()
            .status(stop)
            .countdown(stop)
            .status(running(60.seconds).copy(numberOfSteps = stop.numberOfSteps + 24u))
            .run(to = 63.seconds)

        assertEquals(running(63.seconds).numberOfSteps, replay.workout().numberOfSteps)
        assertFalse(stop.numberOfSteps + 24u in replay.numbersOfSteps())
    }

    @Test
    fun `starts no workout from the wrong steps of the first run frame`() {
        val replay = Replay()
            .status(idle)
            .countdown(idle)
            .status(statusOf(countdownFromIdleFrame))
            .status(statusOf(wrongStepsFirstRunFrame))
            .status(statusOf(afterWrongStepsFrame))

        assertIs<WorkoutState.None>(replay.workoutState)
        assertEquals(emptyList(), replay.numbersOfSteps())
    }

    @Test
    fun `starts one workout past the wrong steps of the first run frame`() {
        val replay = Replay()
            .status(idle)
            .countdown(idle)
            .status(statusOf(countdownFromIdleFrame))
            .status(statusOf(wrongStepsFirstRunFrame))
            .status(statusOf(afterWrongStepsFrame))
            .run(to = 2.seconds)

        assertNull(replay.endedOrNull())
        assertEquals(listOf(2u, 4u), replay.numbersOfSteps())
    }

    @Test
    fun `takes the countdown's steps in a captured first run frame when continuing`() {
        val countdown = statusOf(continuingAt39StepsCountdownFrame)
        val replay = Replay().status(countdown.copy(beltState = BeltState.READY))
        val startedAt = replay.workout().startedAt
        replay
            .countdown(countdown)
            .status(countdown)
            .status(statusOf(continuingWrongStepsFirstRunFrame))
            .status(statusOf(continuingAfterWrongStepsFrame))

        assertEquals(listOf(countdown.numberOfSteps), replay.numbersOfSteps())
        assertEquals(startedAt, replay.workout().startedAt)
    }

    @Test
    fun `takes the steps of a first run frame without the quirk`() {
        val replay = Replay()
            .status(idle)
            .countdown(idle)
            .status(statusOf(firstRunFrame))
            .run(to = 2.seconds)

        assertEquals(listOf(2u, 4u), replay.numbersOfSteps())
    }

    @Test
    fun `takes the steps of a first run frame without the quirk when continuing`() {
        val paused = statusOf(pausedFrame)
        val replay = Replay().status(paused)
        val startedAt = replay.workout().startedAt
        replay
            .countdown(paused)
            .status(statusOf(continuingCountdownFrame))
            .status(statusOf(continuingFirstRunFrame))

        assertEquals(paused.numberOfSteps, replay.workout().numberOfSteps)
        assertEquals(startedAt, replay.workout().startedAt)
    }

    @Test
    fun `keeps the workout when it continues`() {
        val stop = stopped(60.seconds)
        val replay = startedWorkout()
        val startedAt = replay.workout().startedAt
        replay
            .status(stop, after = 5.minutes)
            .countdown(stop)
            .status(running(60.seconds))
            .run(to = 90.seconds)

        assertEquals(startedAt, replay.workout().startedAt)
        assertEquals(90.seconds, replay.workout().duration)
    }

    @Test
    fun `keeps the workout through a stop in auto mode`() {
        val replay = startedWorkout()
        val startedAt = replay.workout().startedAt
        replay
            .status(running(60.seconds).copy(beltState = BeltState.STOPPED, mode = Mode.AUTO))
            .status(running(60.seconds).copy(mode = Mode.AUTO), after = 10.minutes)
            .run(to = 70.seconds)

        assertEquals(startedAt, replay.workout().startedAt)
    }

    @Test
    fun `keeps the workout with the safety pin out`() {
        val replay = startedWorkout()
        val startedAt = replay.workout().startedAt
        replay
            .status(stopped(60.seconds))
            .status(stopped(60.seconds).copy(beltState = BeltState.SAFETY_PIN_OUT))
            .status(stopped(60.seconds))

        assertEquals(startedAt, replay.workout().startedAt)
    }

    @Test
    fun `keeps the workout while standby still shows the counters`() {
        val replay = Replay()
            .status(statusOf(runningHourFrame))
            .status(statusOf(standbyWhileRunningFrame))

        assertIs<WorkoutState.Confirmed>(replay.workoutState)
    }

    @Test
    fun `keeps the calories when standby zeroes them before the counters`() {
        val replay = Replay()
            .status(statusOf(runningHourFrame))
            .poll(runningHourRecordIdFrame)
            .poll(runningHourPropertiesFrame)
            .status(statusOf(standbyWhileRunningFrame))
            .poll(*standbyPropertiesFrames.toTypedArray())
            .status(statusOf(standbyFrame))

        assertEquals(Energy(251.21), replay.ended().calories)
        assertEquals(recordIdIn(runningHourRecordIdFrame), replay.ended().recordId)
    }

    @Test
    fun `ends when standby zeroes the counters`() {
        val replay = startedWorkout()
            .status(running(60.seconds).copy(beltState = BeltState.STANDBY, mode = Mode.STANDBY))
            .status(statusOf(standbyFrame))

        assertIs<WorkoutState.None>(replay.workoutState)
        assertEquals(running(60.seconds).numberOfSteps, replay.ended().numberOfSteps)
        assertEquals(recordId, replay.ended().recordId)
    }

    @Test
    fun `ends at the last status where the duration rose`() {
        /** Captured: the cooldown after a 2 h workout, counters frozen. */
        val cooldown = statusOf(cooldownFrame)
        val replay = startedWorkout()
            .status(
                cooldown.copy(
                    beltState = BeltState.RUNNING,
                    duration = cooldown.duration - 1.seconds,
                ),
            )
            .status(cooldown)
        val lastCountedAt = replay.at
        replay
            .status(cooldown, after = 30.minutes)
            .status(idle)

        assertEquals(lastCountedAt, replay.ended().lastCountedAt)
        assertEquals(cooldown.duration, replay.ended().duration)
    }

    @Test
    fun `ends when the counters come back zero on the next connection`() {
        val replay = startedWorkout()
            .status(stopped(60.seconds))
            .linkChange()
            .status(idle)

        assertIs<WorkoutState.None>(replay.workoutState)
        assertEquals(60.seconds, replay.ended().duration)
    }

    @Test
    fun `ends and starts another when the duration comes back lower`() {
        val replay = startedWorkout()
            .linkChange()
            .status(running(20.seconds), after = 5.minutes)

        assertEquals(60.seconds, replay.ended().duration)
        assertEquals(replay.at - 20.seconds, replay.workout().startedAt)
    }

    @Test
    fun `adopts a workout on the counters`() {
        val runningHour = statusOf(runningHourFrame)
        val replay = Replay().status(runningHour)

        assertEquals(replay.at - runningHour.duration, replay.workout().startedAt)
    }

    @Test
    fun `takes the recordId of an adopted workout without an idle one`() {
        val replay = Replay()
            .status(statusOf(runningHourFrame))
            .poll(runningHourRecordIdFrame)

        assertEquals(recordIdIn(runningHourRecordIdFrame), replay.workout().recordId)
    }

    @Test
    fun `replaces the idle recordId of an adopted workout`() {
        val replay = Replay()
            .status(capturedRunning)
            .poll(idleRecordId)
            .poll(recordId)

        assertEquals(recordId, replay.workout().recordId)
    }

    @Test
    fun `takes no idle recordId for the workouts`() {
        val replay = Replay()
            .status(idle)
            .poll(idleRecordId)
            .countdown(idle)
            .status(firstRun)
            .poll(idleRecordId)
            .run(to = 1.seconds)
            .poll(idleRecordId)

        assertNull(replay.workout().recordId)
        replay.poll(recordId)
        assertEquals(recordId, replay.workout().recordId)
    }

    @Test
    fun `takes the recordId that came before the first run frame`() {
        val replay = Replay()
            .status(idle)
            .poll(idleRecordIdFrame)
            .countdown(idle)
            .poll(idleRecordIdFrame)
            .poll(startRecordIdFrame)
            .status(statusOf(firstRunFrame))
            .run(to = 1.seconds)
            .poll(startRecordIdFrame)

        assertEquals(recordIdIn(startRecordIdFrame), replay.workout().recordId)
    }

    @Test
    fun `keeps the recordId when an earlier one comes`() {
        val replay = startedWorkout().poll(idleRecordId)

        assertEquals(recordId, replay.workout().recordId)
    }

    @Test
    fun `keeps the calories when a poll leaves them out`() {
        val replay = startedWorkout()
            .poll(recordId, calories = Energy(12.0))
            .poll(recordId)

        assertEquals(Energy(12.0), replay.workout().calories)
    }

    @Test
    fun `holds the workout after a link change`() {
        val replay = startedWorkout()
            .linkChange()
            .status(running(70.seconds), after = 10.seconds)

        val workoutState = assertIs<WorkoutState.Unconfirmed>(replay.workoutState)
        assertEquals(60.seconds, workoutState.workout.duration)
    }

    @Test
    fun `waits for a status before the recordId decides`() {
        val replay = startedWorkout()
            .linkChange()
            .poll(recordId)

        assertIs<WorkoutState.Unconfirmed>(replay.workoutState)
    }

    @Test
    fun `confirms when the same recordId comes again`() {
        val replay = startedWorkout()
        val startedAt = replay.workout().startedAt
        replay
            .linkChange()
            .status(running(70.seconds), after = 10.seconds)
            .poll(recordId)

        assertIs<WorkoutState.Confirmed>(replay.workoutState)
        assertEquals(startedAt, replay.workout().startedAt)
        assertEquals(70.seconds, replay.workout().duration)
        assertEquals(replay.at, replay.workout().lastCountedAt)
    }

    @Test
    fun `splits when a later recordId comes`() {
        val replay = startedWorkout()
            .linkChange()
            .status(running(10.minutes), after = 30.minutes)
            .poll(laterRecordId)

        assertEquals(60.seconds, replay.ended().duration)
        assertEquals(recordId, replay.ended().recordId)
        assertEquals(laterRecordId, replay.workout().recordId)
        assertEquals(replay.at - 10.minutes, replay.workout().startedAt)
    }

    @Test
    fun `confirms without a recordId to compare`() {
        val replay = Replay()
            .status(idle)
            .countdown(idle)
            .status(firstRun)
            .run(to = 60.seconds)
            .linkChange()
            .status(running(70.seconds), after = 10.seconds)
            .poll(null)

        assertIs<WorkoutState.Confirmed>(replay.workoutState)
        assertEquals(70.seconds, replay.workout().duration)
    }

    @Test
    fun `confirms when no recordId comes`() {
        val replay = startedWorkout()
            .linkChange()
            .status(running(70.seconds), after = 10.seconds)
        repeat(MAXIMUM_NUMBER_OF_POLLS_WITHOUT_RECORD_ID - 1) { replay.poll(null) }

        assertIs<WorkoutState.Unconfirmed>(replay.workoutState)
        replay.poll(null)
        assertIs<WorkoutState.Confirmed>(replay.workoutState)
        assertEquals(recordId, replay.workout().recordId)
    }

    @Test
    fun `splits when no recordId comes and the counters show another workout`() {
        val replay = startedWorkout()
            .linkChange()
            .status(slower(10.minutes), after = 30.minutes)
        repeat(MAXIMUM_NUMBER_OF_POLLS_WITHOUT_RECORD_ID - 1) { replay.poll(null) }

        assertIs<WorkoutState.Unconfirmed>(replay.workoutState)
        replay.poll(null)
        assertEquals(60.seconds, replay.ended().duration)
        assertEquals(recordId, replay.ended().recordId)
        assertEquals(replay.at - 10.minutes, replay.workout().startedAt)
    }

    @Test
    fun `splits when a later recordId comes after polls without one`() {
        val replay = startedWorkout()
            .linkChange()
            .status(running(10.minutes), after = 30.minutes)
        repeat(MAXIMUM_NUMBER_OF_POLLS_WITHOUT_RECORD_ID - 1) { replay.poll(null) }

        replay.poll(laterRecordId)

        assertEquals(60.seconds, replay.ended().duration)
        assertEquals(laterRecordId, replay.workout().recordId)
    }

    @Test
    fun `merges when the same recordId comes, whatever the counters`() {
        val replay = startedWorkout()
        val startedAt = replay.workout().startedAt
        replay
            .linkChange()
            .status(slower(70.seconds), after = 10.seconds)
            .poll(recordId)

        assertIs<WorkoutState.Confirmed>(replay.workoutState)
        assertEquals(startedAt, replay.workout().startedAt)
    }

    @Test
    fun `splits without a recordId to compare when the counters show another workout`() {
        val replay = Replay()
            .status(idle)
            .countdown(idle)
            .status(firstRun)
            .run(to = 60.seconds)
            .linkChange()
            .status(slower(10.minutes), after = 30.minutes)
            .poll(null)

        assertEquals(60.seconds, replay.ended().duration)
        assertEquals(replay.at - 10.minutes, replay.workout().startedAt)
    }

    @Test
    fun `waits on an earlier recordId`() {
        val replay = startedWorkout()
            .linkChange()
            .status(running(70.seconds), after = 10.seconds)
            .poll(idleRecordId)

        assertIs<WorkoutState.Unconfirmed>(replay.workoutState)
    }

    @Test
    fun `ends immediately when the duration drops while unconfirmed`() {
        val replay = startedWorkout()
            .linkChange()
            .status(idle)

        assertIs<WorkoutState.None>(replay.workoutState)
        assertEquals(recordId, replay.ended().recordId)
    }

    /**
     * From idle with the idle recordId, through the countdown, 60 s run, recordId polled.
     */
    private fun startedWorkout(): Replay = Replay()
        .status(idle)
        .poll(idleRecordId)
        .countdown(idle)
        .status(firstRun)
        .poll(recordId)
        .run(to = 1.seconds)
        .poll(recordId)
        .run(to = 60.seconds)

    /** Running at about 3.6 km/h and a step every half second, [duration] in. */
    private fun running(duration: Duration): Status = capturedRunning.copy(
        speed = speedOf(3.6),
        duration = duration,
        distance = TreadmillDistance(duration.inWholeSeconds.toUInt()),
        numberOfSteps = (2 * duration.inWholeSeconds).toUInt(),
    )

    private fun recordIdIn(frame: ByteArray): Instant? = propertyValuesOf(frame)[Property.RECORD_ID]

    /** [running], with a distance below the held workout's after its first minute. */
    private fun slower(duration: Duration): Status =
        running(duration).copy(distance = TreadmillDistance(30u))

    private fun stopped(duration: Duration): Status =
        running(duration).copy(beltState = BeltState.READY, speed = speedOf(0.0))

    /** Every change through TreadmillState, as Treadmill does, a status a second. */
    private inner class Replay {
        var at = start
        var treadmillState = TreadmillState()
        private val workouts = mutableListOf<Workout>()
        private var endedWorkout: Workout? = null

        val workoutState: WorkoutState get() = treadmillState.workoutState

        fun status(status: Status, after: Duration = 1.seconds) = step(after) { treadmillState ->
            treadmillState.received(status, at)
        }

        /**
         * The steps 3, 2, 1, 0 with [counters]' counters; the first carries the toggle's stop
         * remote key.
         */
        fun countdown(counters: Status): Replay = COUNTDOWN.fold(this) { replay, beltState ->
            val remoteKey = if (beltState == COUNTDOWN.first()) RemoteKey.STOP else RemoteKey.NONE
            replay.status(
                counters.copy(beltState = beltState, speed = speedOf(0.0), remoteKey = remoteKey),
            )
        }

        /** A status a second up to [to]. */
        fun run(to: Duration): Replay {
            val from = treadmillState.status?.duration ?: Duration.ZERO
            return generateSequence(from + 1.seconds) { duration -> duration + 1.seconds }
                .takeWhile { duration -> duration <= to }
                .fold(this) { replay, duration -> replay.status(running(duration)) }
        }

        fun poll(recordId: Instant?, calories: Energy? = null) = step(Duration.ZERO) { state ->
            val seconds = recordId?.epochSeconds?.toUInt()
            val hundredthsOfKcal = calories?.kcal?.times(100)?.toUInt()
            val values = listOfNotNull(
                seconds?.let { value ->
                    Property.RECORD_ID to rawValueOf(Property.RECORD_ID, value)
                },
                hundredthsOfKcal?.let { value ->
                    Property.CALORIES to rawValueOf(Property.CALORIES, value)
                },
            )
            state.polled(propertyValuesOf(*values.toTypedArray()))
        }

        fun poll(vararg frames: ByteArray) = step(Duration.ZERO) { state ->
            state.polled(propertyValuesOf(*frames))
        }

        fun linkChange() = step(Duration.ZERO, TreadmillState::linkChanged)

        fun workout(): Workout = assertIs<Workout>(workoutState.workout)

        fun ended(): Workout = assertIs<Workout>(endedWorkout)

        fun endedOrNull(): Workout? = endedWorkout

        /** Every number of steps a workout took, each once, in order. */
        fun numbersOfSteps(): List<UInt> =
            workouts.map { workout -> workout.numberOfSteps }.distinct()

        private fun step(after: Duration, transform: (TreadmillState) -> TreadmillState): Replay {
            at += after
            val previousWorkout = workoutState.workout
            treadmillState = transform(treadmillState)
            val isNewWorkout = Consecutive(previousWorkout, workoutState.workout).isNewWorkout
            if (previousWorkout != null && isNewWorkout) endedWorkout = previousWorkout
            workoutState.workout?.let(workouts::add)
            return this
        }
    }
}

private val COUNTDOWN = listOf(
    BeltState.COUNTDOWN_3,
    BeltState.COUNTDOWN_2,
    BeltState.COUNTDOWN_1,
    BeltState.COUNTDOWN_0,
)
