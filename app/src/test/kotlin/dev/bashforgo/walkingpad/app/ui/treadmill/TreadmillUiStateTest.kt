@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.ui.treadmill

import dev.bashforgo.walkingpad.app.history.CurrentBout
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.PhasedStatus
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.received
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.rawValueOf
import dev.bashforgo.walkingpad.lib.testing.speedOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.ZERO
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class TreadmillUiStateTest {
    private val running = Status(
        beltState = BeltState.RUNNING,
        speed = speedOf(3.5),
        mode = Mode.MANUAL,
        duration = 12.minutes,
        distance = TreadmillDistance(70u),
        numberOfSteps = 1100u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )

    @Test
    fun `shows standby in standby mode`() {
        val standby = running.copy(beltState = BeltState.STANDBY, mode = Mode.STANDBY)

        assertEquals(TreadmillUiState.Live(TreadmillView.Standby), treadmillUiState(standby))
    }

    @Test
    fun `shows no treadmill before the first status`() {
        assertEquals(TreadmillUiState.Unknown, treadmillUiState(status = null))
    }

    @Test
    fun `is live while the link is polled`() {
        assertIs<TreadmillUiState.Live>(treadmillUiState(running))
    }

    @Test
    fun `shows the last seen while stale`() {
        assertIs<TreadmillUiState.LastSeen>(treadmillUiState(running, isStale = true))
    }

    @Test
    fun `stops a running belt in manual mode`() {
        assertEquals(StartStopButtonState.Stop, normal(running).startStopButtonState)
    }

    @Test
    fun `starts from ready in manual`() {
        assertEquals(
            StartStopButtonState.Start,
            normal(running.copy(beltState = BeltState.READY)).startStopButtonState,
        )
    }

    @Test
    fun `does not start in auto mode`() {
        val ready = running.copy(beltState = BeltState.READY, mode = Mode.AUTO)

        assertEquals(StartStopButtonState.Unavailable, normal(ready).startStopButtonState)
    }

    @Test
    fun `stops a running belt in auto mode`() {
        assertEquals(
            StartStopButtonState.Stop,
            normal(running.copy(mode = Mode.AUTO)).startStopButtonState,
        )
    }

    @Test
    fun `cannot change the speed without limits`() {
        assertFalse(normal(running).canChangeSpeed)
    }

    @Test
    fun `counts down on the start-stop button`() {
        val countdown = running.copy(beltState = BeltState.COUNTDOWN_2, speed = speedOf(0.0))
        val startStopButtonState = normal(countdown).startStopButtonState

        assertEquals(
            StartStopButtonState.Countdown(numberOfSecondsToStart = 2),
            startStopButtonState,
        )
        assertFalse(startStopButtonState.canPress)
    }

    @Test
    fun `shows stopping while ramping down`() {
        val startStopButtonState = normal(running, Phase.RampingDown).startStopButtonState

        assertEquals(StartStopButtonState.RampingDown, startStopButtonState)
        assertFalse(startStopButtonState.canPress)
    }

    @Test
    fun `shows the status's readouts as the app's values`() {
        val treadmillView = normal(running, Phase.Running)

        assertEquals(Speed(3.5), treadmillView.speed)
        assertEquals(12.minutes, treadmillView.duration)
        assertEquals(Distance(700u), treadmillView.distance)
        assertEquals(1100u, treadmillView.numberOfSteps)
    }

    @Test
    fun `shows the polled calories as the app's`() {
        val calories = Property.CALORIES to rawValueOf(Property.CALORIES, 8450u)
        val treadmillState = TreadmillState(
            PhasedStatus(Phase.Running, running),
            propertyValuesOf(calories),
            isStale = false,
        )
        val treadmillUiState = TreadmillUiState.fromTreadmillState(
            treadmillState,
            limits = null,
            selectedSpeed = null,
            currentBout = null,
            readoutLayout = null,
        )
        val treadmillView = assertIs<TreadmillUiState.Live>(treadmillUiState).treadmillView

        assertEquals(Energy(84.5), assertIs<TreadmillView.Normal>(treadmillView).calories)
    }

    @Test
    fun `carries the selected speed`() {
        val treadmillUiState = TreadmillUiState.fromTreadmillState(
            TreadmillState(PhasedStatus(Phase.Running, running), isStale = false),
            limits = null,
            selectedSpeed = speedOf(4.2),
            currentBout = null,
            readoutLayout = null,
        )
        val treadmillView = assertIs<TreadmillUiState.Live>(treadmillUiState).treadmillView

        assertEquals(Speed(4.2), assertIs<TreadmillView.Normal>(treadmillView).selectedSpeed)
    }

    @Test
    fun `carries the history's current bout`() {
        val currentBout = CurrentBout(9.minutes, 12.minutes, workoutClock = null)

        val treadmillUiState = TreadmillUiState.fromTreadmillState(
            TreadmillState(PhasedStatus(Phase.Running, running), isStale = false),
            limits = null,
            selectedSpeed = null,
            currentBout,
            readoutLayout = null,
        )
        val treadmillView = assertIs<TreadmillUiState.Live>(treadmillUiState).treadmillView

        assertEquals(currentBout, assertIs<TreadmillView.Normal>(treadmillView).currentBout)
    }

    @Test
    fun `carries the stored readout layout`() {
        val readoutLayout = ReadoutLayout(Readout.PACE, listOf(Readout.STEPS))

        val treadmillUiState = TreadmillUiState.fromTreadmillState(
            TreadmillState(PhasedStatus(Phase.Running, running), isStale = false),
            limits = null,
            selectedSpeed = null,
            currentBout = null,
            readoutLayout,
        )
        val treadmillView = assertIs<TreadmillUiState.Live>(treadmillUiState).treadmillView

        assertEquals(readoutLayout, assertIs<TreadmillView.Normal>(treadmillView).readoutLayout)
    }

    @Test
    fun `takes no press during the cooldown`() {
        val countdown1 = running.copy(beltState = BeltState.COUNTDOWN_1, speed = speedOf(0.0))
        val startStopButtonState = normal(countdown1, Phase.Cooldown).startStopButtonState

        assertEquals(StartStopButtonState.Cooldown, startStopButtonState)
        assertFalse(startStopButtonState.canPress)
    }

    @Test
    fun `takes no press with the safety pin out`() {
        val pinOut = running.copy(beltState = BeltState.SAFETY_PIN_OUT, speed = speedOf(0.0))
        val startStopButtonState = normal(pinOut).startStopButtonState

        assertEquals(StartStopButtonState.SafetyPinOut, startStopButtonState)
        assertFalse(startStopButtonState.canPress)
    }

    @Test
    fun `shows only the error code over everything else`() {
        val standby = running.copy(beltState = BeltState.STANDBY, mode = Mode.STANDBY)

        assertEquals(
            TreadmillUiState.Live(TreadmillView.Error(ErrorCode.LOW_VOLTAGE)),
            treadmillUiState(standby.copy(errorCode = ErrorCode.LOW_VOLTAGE)),
        )
    }

    @Test
    fun `shows only the unlock with the child lock on`() {
        val locked = running.copy(beltState = BeltState.READY, mode = Mode.CHILD_LOCK)

        assertEquals(TreadmillUiState.Live(TreadmillView.ChildLocked), treadmillUiState(locked))
    }

    @Test
    fun `shows only the calibration stop while calibrating`() {
        val calibrating = running.copy(mode = Mode.CALIBRATION, duration = ZERO)

        assertEquals(
            TreadmillUiState.Live(TreadmillView.Calibrating),
            treadmillUiState(calibrating),
        )
    }

    private fun normal(
        status: Status,
        phase: Phase = phasedStatusOf(status).phase,
    ): TreadmillView.Normal {
        val treadmillUiState = uiStateOf(PhasedStatus(phase, status))
        return assertIs<TreadmillView.Normal>(
            assertIs<TreadmillUiState.Live>(treadmillUiState).treadmillView,
        )
    }

    private fun treadmillUiState(status: Status?, isStale: Boolean = false): TreadmillUiState =
        uiStateOf(status?.let(::phasedStatusOf), isStale)

    private fun uiStateOf(phasedStatus: PhasedStatus?, isStale: Boolean = false) =
        TreadmillUiState.fromTreadmillState(
            TreadmillState(phasedStatus, isStale = isStale),
            limits = null,
            selectedSpeed = null,
            currentBout = null,
            readoutLayout = null,
        )

    /** [status] with the phase it puts the belt in as the first, as the fold has it. */
    private fun phasedStatusOf(status: Status): PhasedStatus = checkNotNull(
        TreadmillState().received(status, Instant.parse("2026-11-03T08:00:00Z")).phasedStatus,
    )
}
