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
    fun showsTheLastSeenWhileTheLinkIsDown() {
        val linkDown = LinkState.Down(IllegalStateException())

        assertIs<TreadmillUiState.LastSeen>(treadmillUiState(walking, linkDown))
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
        val startStop = awake(walking, isRampingDown = true).startStop

        assertEquals(StartStop.Stopping, startStop)
        assertTrue(startStop.isBusy)
    }

    @Test
    fun carriesTheSelectedSpeed() {
        val treadmill = TreadmillUiState.fromReadings(
            LinkState.Up(walking),
            Readings(walking),
            isRampingDown = false,
            limits = null,
            selectedSpeed = Speed(4.2),
        )
        val belt = assertIs<TreadmillUiState.Live>(treadmill).belt

        assertEquals(Speed(4.2), assertIs<Belt.Awake>(belt).selectedSpeed)
    }

    private fun awake(status: Status, isRampingDown: Boolean = false): Belt.Awake {
        val treadmill = treadmillUiState(status, isRampingDown = isRampingDown)
        return assertIs<Belt.Awake>(assertIs<TreadmillUiState.Live>(treadmill).belt)
    }

    private fun treadmillUiState(
        status: Status?,
        linkState: LinkState = LinkState.Up(status),
        isRampingDown: Boolean = false,
    ): TreadmillUiState = TreadmillUiState.fromReadings(
        linkState,
        Readings(status),
        isRampingDown,
        limits = null,
        selectedSpeed = null,
    )
}
