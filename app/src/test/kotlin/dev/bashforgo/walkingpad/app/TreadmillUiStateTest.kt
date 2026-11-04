package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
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
        errorCode = 0u,
        remoteKey = RemoteKey.NONE,
    )

    @Test
    fun showsStandbyInStandbyMode() {
        val standby = walking.copy(beltState = BeltState.STANDBY, mode = Mode.STANDBY)

        assertEquals(TreadmillUiState.Live(Belt.Standby), treadmillUiState(standby))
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
        assertEquals(StartStop.Stop, awake(walking).startStop)
    }

    @Test
    fun startsFromReadyInManual() {
        assertEquals(StartStop.Start, awake(walking.copy(beltState = BeltState.READY)).startStop)
    }

    @Test
    fun doesNotStartInAutoMode() {
        val ready = walking.copy(beltState = BeltState.READY, mode = Mode.AUTO)

        assertEquals(StartStop.Unavailable, awake(ready).startStop)
    }

    @Test
    fun stopsARunningBeltInAutoMode() {
        assertEquals(StartStop.Stop, awake(walking.copy(mode = Mode.AUTO)).startStop)
    }

    @Test
    fun cannotChangeTheSpeedWithoutLimits() {
        assertFalse(awake(walking).canChangeSpeed)
    }

    @Test
    fun countsDownOnTheStartStopButton() {
        val countdown = walking.copy(beltState = BeltState.COUNTDOWN_2, speed = Speed(0.0))
        val startStop = awake(countdown).startStop

        assertEquals(StartStop.Countdown(numberOfSecondsToStart = 2), startStop)
        assertTrue(startStop.isBusy)
    }

    @Test
    fun showsStoppingWhileRampingDown() {
        val startStop = awake(walking, Phase.RampingDown).startStop

        assertEquals(StartStop.Stopping, startStop)
        assertTrue(startStop.isBusy)
    }

    @Test
    fun carriesTheSelectedSpeed() {
        val treadmill = TreadmillUiState.fromTreadmillState(
            TreadmillState(walking, phase = Phase.Running, isStale = false),
            limits = null,
            selectedSpeed = Speed(4.2),
        )
        val belt = assertIs<TreadmillUiState.Live>(treadmill).belt

        assertEquals(Speed(4.2), assertIs<Belt.Awake>(belt).selectedSpeed)
    }

    @Test
    fun showsNothingToPressDuringTheCooldown() {
        val countdown1 = walking.copy(beltState = BeltState.COUNTDOWN_1, speed = Speed(0.0))

        assertEquals(StartStop.Unavailable, awake(countdown1, Phase.Cooldown).startStop)
    }

    private fun awake(status: Status, phase: Phase? = phaseAt(status)): Belt.Awake {
        val treadmill = treadmillUiState(status, phase = phase)
        return assertIs<Belt.Awake>(assertIs<TreadmillUiState.Live>(treadmill).belt)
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
