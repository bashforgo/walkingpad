@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.walkingVoltage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class TreadmillStateTest {
    private val start = Instant.parse("2026-11-03T08:00:00Z")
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
    private val countdown2 = walking.copy(beltState = BeltState.COUNTDOWN_2, speed = Speed(0.0))
    private val countdown1 = countdown2.copy(beltState = BeltState.COUNTDOWN_1)

    @Test
    fun runs() {
        assertEquals(Phase.Running, phases(walking).last())
    }

    @Test
    fun keepsTheSpeedRequested() {
        val treadmillState = TreadmillState().received(walking, start)

        val afterInput = treadmillState.next(TreadmillInput.SpeedRequested(Speed(4.0)))

        assertEquals(treadmillState.copy(requestedSpeed = Speed(4.0)), afterInput)
    }

    @Test
    fun rampsDownFromTheStopKey() {
        assertEquals(Phase.RampingDown, phases(walking.copy(remoteKey = RemoteKey.STOP)).last())
    }

    @Test
    fun keepsRampingDownWhileTheBeltRuns() {
        val stop = walking.copy(remoteKey = RemoteKey.STOP)
        val phases = phases(stop, walking.copy(speed = Speed(1.7)))

        assertEquals(Phase.RampingDown, phases.last())
    }

    @Test
    fun stopsRampingDownOnceTheBeltStops() {
        val phases = phases(
            walking.copy(remoteKey = RemoteKey.STOP),
            walking.copy(beltState = BeltState.READY),
            walking,
        )

        assertEquals(listOf(Phase.RampingDown, Phase.Ready, Phase.Running), phases)
    }

    @Test
    fun countsDown() {
        val phases = phases(
            walking.copy(beltState = BeltState.COUNTDOWN_3),
            countdown2,
            countdown1,
            walking.copy(beltState = BeltState.COUNTDOWN_0),
        )

        assertEquals((3 downTo 0).map(Phase::Countdown), phases)
    }

    @Test
    fun keepsCountingDownForAStepOfCountdown1() {
        val treadmillState = TreadmillState()
            .received(countdown2, start)
            .received(countdown1, start + 1.seconds)
            .received(countdown1, start + 2.seconds)

        assertEquals(Phase.Countdown(1), treadmillState.phase)
    }

    @Test
    fun coolsDownAtCountdown1NotReachedFromCountdown2() {
        val treadmillState = TreadmillState().received(countdown1, start)

        assertEquals(Phase.Cooldown, treadmillState.phase)
    }

    @Test
    fun keepsCoolingDownWhileCountdown1IsHeld() {
        val treadmillState = TreadmillState()
            .received(countdown1, start)
            .received(countdown1, start + 5.minutes)

        assertEquals(Phase.Cooldown, treadmillState.phase)
    }

    @Test
    fun coolsDownWhenCountdown1FromCountdown2IsHeld() {
        val treadmillState = TreadmillState()
            .received(countdown2, start)
            .received(countdown1, start + 1.seconds)
            .received(countdown1, start + 5.seconds)

        assertEquals(Phase.Cooldown, treadmillState.phase)
    }

    @Test
    fun calibratesInCalibrationMode() {
        assertEquals(Phase.Calibrating, phases(walking.copy(mode = Mode.CALIBRATION)).last())
    }

    @Test
    fun isChildLockedInChildLockMode() {
        val locked = walking.copy(beltState = BeltState.READY, mode = Mode.CHILD_LOCK)

        assertEquals(Phase.ChildLocked, phases(locked).last())
    }

    @Test
    fun keepsCoolingDownInStandbyMode() {
        val treadmillState = TreadmillState()
            .received(countdown1, start)
            .received(countdown1.copy(mode = Mode.STANDBY), start + 5.seconds)

        assertEquals(Phase.Cooldown, treadmillState.phase)
    }

    @Test
    fun timesCountdown1AfreshEachTime() {
        val treadmillState = TreadmillState()
            .received(countdown2, start)
            .received(countdown1, start + 1.seconds)
            .received(walking, start + 2.seconds)
            .received(countdown2, start + 10.minutes)
            .received(countdown1, start + 10.minutes + 1.seconds)

        assertEquals(Phase.Countdown(1), treadmillState.phase)
    }

    @Test
    fun forgetsTheCountdownOnALinkChange() {
        val treadmillState = TreadmillState()
            .received(countdown2, start)
            .linkChanged()
            .received(countdown1, start + 1.seconds)

        assertEquals(Phase.Cooldown, treadmillState.phase)
    }

    @Test
    fun forgetsTheRampDownOnALinkChange() {
        val treadmillState = TreadmillState()
            .received(walking.copy(remoteKey = RemoteKey.STOP), start)
            .linkChanged()
            .received(walking, start + 10.minutes)

        assertEquals(Phase.Running, treadmillState.phase)
    }

    @Test
    fun forgetsTheRequestedSpeedOnALinkChange() {
        val treadmillState = TreadmillState(requestedSpeed = Speed(4.0))
            .linkChanged()
            .received(walking, start)

        assertNull(treadmillState.requestedSpeed)
    }

    @Test
    fun keepsWhatWasLastSeenUntilTheFirstStatusOnALinkChange() {
        val treadmillState = TreadmillState().received(walking, start).linkChanged()

        assertEquals(walking, treadmillState.status)
        assertEquals(Phase.Running, treadmillState.phase)
    }

    @Test
    fun keepsThePropertyValuesOnALinkChange() {
        val propertyValues = propertyValuesOf(Property.VOLTAGE to walkingVoltage)
        val treadmillState = TreadmillState()
            .received(walking, start)
            .polled(propertyValues)
            .linkChanged()
            .received(walking, start)

        assertEquals(propertyValues, treadmillState.propertyValues)
    }

    @Test
    fun startsStale() {
        assertTrue(TreadmillState().isStale)
    }

    @Test
    fun isCurrentOnceAStatusComes() {
        assertFalse(TreadmillState().received(walking, start).isStale)
    }

    @Test
    fun isStaleAfterALinkChange() {
        assertTrue(TreadmillState().received(walking, start).linkChanged().isStale)
    }

    @Test
    fun takesStandbyFromTheMode() {
        val standby = walking.copy(beltState = BeltState.READY, mode = Mode.STANDBY)

        assertEquals(Phase.Standby, phases(standby).last())
    }

    @Test
    fun takesAnUnexpectedBeltStateAsUnknown() {
        val sleeping = walking.copy(beltState = BeltState.SLEEP)

        assertEquals(Phase.Unknown(BeltState.SLEEP), phases(sleeping).last())
    }

    @Test
    fun keepsTheRequestedSpeedWhileWalkingInManual() {
        assertEquals(Speed(4.0), requestedSpeedAfter(walking))
    }

    @Test
    fun dropsTheRequestedSpeedWhenTheRemoteChangesIt() {
        assertNull(requestedSpeedAfter(walking.copy(remoteKey = RemoteKey.UP)))
    }

    @Test
    fun dropsTheRequestedSpeedOnceTheBeltStops() {
        assertNull(requestedSpeedAfter(walking.copy(beltState = BeltState.READY)))
    }

    @Test
    fun dropsTheRequestedSpeedInAutoMode() {
        assertNull(requestedSpeedAfter(walking.copy(mode = Mode.AUTO)))
    }

    @Test
    fun ticksTheWorkoutTimeWhileRunning() {
        val treadmillState = TreadmillState().received(walking, start)

        assertEquals(WorkoutClock(start - walking.time), treadmillState.workoutClock)
    }

    @Test
    fun holdsTheWorkoutTimeOnceTheStopKeyRampsDown() {
        val treadmillState = TreadmillState()
            .received(walking, start)
            .received(walking.copy(remoteKey = RemoteKey.STOP), start + 1.seconds)

        assertNull(treadmillState.workoutClock)
    }

    @Test
    fun holdsTheWorkoutTimeAfterALinkChange() {
        assertNull(TreadmillState().received(walking, start).linkChanged().workoutClock)
    }

    /** One status a second, as polled. */
    private fun phases(vararg statuses: Status): List<Phase?> = statuses
        .withIndex()
        .runningFold(TreadmillState()) { treadmillState, (index, status) ->
            treadmillState.received(status, start + index.seconds)
        }
        .drop(1)
        .map(TreadmillState::phase)

    private fun requestedSpeedAfter(status: Status): Speed? =
        TreadmillState(requestedSpeed = Speed(4.0), isStale = false)
            .received(status, start)
            .requestedSpeed
}
