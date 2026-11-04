package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.ZERO
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TreadmillUiStateTest {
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

    @Test
    fun showsStandbyInStandbyMode() {
        val standby = walking.copy(beltState = BeltState.STANDBY, mode = Mode.STANDBY)

        assertEquals(TreadmillUiState.Live(TreadmillView.Standby), treadmillUiState(standby))
    }

    @Test
    fun showsNoTreadmillBeforeTheFirstStatus() {
        assertEquals(TreadmillUiState.Unknown, treadmillUiState(status = null))
    }

    @Test
    fun isLiveWhileTheLinkIsPolled() {
        assertIs<TreadmillUiState.Live>(treadmillUiState(walking))
    }

    @Test
    fun showsTheLastSeenWhileStale() {
        assertIs<TreadmillUiState.LastSeen>(treadmillUiState(walking, isStale = true))
    }

    @Test
    fun stopsAWalkingBelt() {
        assertEquals(StartStopButtonState.Stop, awake(walking).startStopButtonState)
    }

    @Test
    fun startsFromReadyInManual() {
        assertEquals(
            StartStopButtonState.Start,
            awake(walking.copy(beltState = BeltState.READY)).startStopButtonState,
        )
    }

    @Test
    fun doesNotStartInAutoMode() {
        val ready = walking.copy(beltState = BeltState.READY, mode = Mode.AUTO)

        assertEquals(StartStopButtonState.Unavailable, awake(ready).startStopButtonState)
    }

    @Test
    fun stopsARunningBeltInAutoMode() {
        assertEquals(
            StartStopButtonState.Stop,
            awake(walking.copy(mode = Mode.AUTO)).startStopButtonState,
        )
    }

    @Test
    fun cannotChangeTheSpeedWithoutLimits() {
        assertFalse(awake(walking).canChangeSpeed)
    }

    @Test
    fun countsDownOnTheStartStopButton() {
        val countdown = walking.copy(beltState = BeltState.COUNTDOWN_2, speed = Speed(0.0))
        val startStopButtonState = awake(countdown).startStopButtonState

        assertEquals(
            StartStopButtonState.Countdown(numberOfSecondsToStart = 2),
            startStopButtonState,
        )
        assertFalse(startStopButtonState.takesPress)
    }

    @Test
    fun showsStoppingWhileRampingDown() {
        val startStopButtonState = awake(walking, Phase.RampingDown).startStopButtonState

        assertEquals(StartStopButtonState.RampingDown, startStopButtonState)
        assertFalse(startStopButtonState.takesPress)
    }

    @Test
    fun carriesTheSelectedSpeed() {
        val treadmillUiState = TreadmillUiState.fromTreadmillState(
            TreadmillState(walking, phase = Phase.Running, isStale = false),
            limits = null,
            selectedSpeed = Speed(4.2),
        )
        val treadmillView = assertIs<TreadmillUiState.Live>(treadmillUiState).treadmillView

        assertEquals(Speed(4.2), assertIs<TreadmillView.Awake>(treadmillView).selectedSpeed)
    }

    @Test
    fun takesNoPressDuringTheCooldown() {
        val countdown1 = walking.copy(beltState = BeltState.COUNTDOWN_1, speed = Speed(0.0))
        val startStopButtonState = awake(countdown1, Phase.Cooldown).startStopButtonState

        assertEquals(StartStopButtonState.CoolingDown, startStopButtonState)
        assertFalse(startStopButtonState.takesPress)
    }

    @Test
    fun takesNoPressWithTheSafetyPinOut() {
        val pinOut = walking.copy(beltState = BeltState.SAFETY_PIN_OUT, speed = Speed(0.0))
        val startStopButtonState = awake(pinOut).startStopButtonState

        assertEquals(StartStopButtonState.SafetyPinOut, startStopButtonState)
        assertFalse(startStopButtonState.takesPress)
    }

    @Test
    fun showsOnlyTheErrorCodeOverEverythingElse() {
        val standby = walking.copy(beltState = BeltState.STANDBY, mode = Mode.STANDBY)

        assertEquals(
            TreadmillUiState.Live(TreadmillView.Error(ErrorCode.LOW_VOLTAGE)),
            treadmillUiState(standby.copy(errorCode = ErrorCode.LOW_VOLTAGE)),
        )
    }

    @Test
    fun showsOnlyTheUnlockWithTheChildLockOn() {
        val locked = walking.copy(beltState = BeltState.READY, mode = Mode.CHILD_LOCK)

        assertEquals(TreadmillUiState.Live(TreadmillView.ChildLocked), treadmillUiState(locked))
    }

    @Test
    fun showsOnlyTheCalibrationStopWhileCalibrating() {
        val calibrating = walking.copy(mode = Mode.CALIBRATION, time = ZERO)

        assertEquals(
            TreadmillUiState.Live(TreadmillView.Calibrating),
            treadmillUiState(calibrating),
        )
    }

    private fun awake(status: Status, phase: Phase? = phaseAt(status)): TreadmillView.Awake {
        val treadmillUiState = treadmillUiState(status, phase = phase)
        return assertIs<TreadmillView.Awake>(
            assertIs<TreadmillUiState.Live>(treadmillUiState).treadmillView,
        )
    }

    private fun treadmillUiState(
        status: Status?,
        isStale: Boolean = false,
        phase: Phase? = status?.let(::phaseAt),
    ): TreadmillUiState = TreadmillUiState.fromTreadmillState(
        TreadmillState(status, phase = phase, isStale = isStale),
        limits = null,
        selectedSpeed = null,
    )

    private fun phaseAt(status: Status): Phase? =
        TreadmillState().after(status, Instant.parse("2026-11-03T08:00:00Z")).phase
}
