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

class WorkoutViewModelTest {
    private val minimumSpeed = Speed(0.5)
    private val maximumSpeed = Speed(6.0)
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
    fun stepsByTenthsOfAKmh() {
        assertEquals(Speed(3.8), Speed(3.5).steppedBy(3, 1, minimumSpeed, maximumSpeed))
    }

    @Test
    fun stepsFromASpeedOffTheGrid() {
        val offTheGrid = Speed(2.1000000000000005)

        assertEquals(Speed(2.2), offTheGrid.steppedBy(1, 1, minimumSpeed, maximumSpeed))
    }

    @Test
    fun stopsAtTheMaximum() {
        assertEquals(maximumSpeed, Speed(5.9).steppedBy(5, 1, minimumSpeed, maximumSpeed))
    }

    @Test
    fun stopsAtTheMinimum() {
        assertEquals(minimumSpeed, Speed(0.6).steppedBy(-5, 1, minimumSpeed, maximumSpeed))
    }

    @Test
    fun liftsASpeedBelowTheMinimum() {
        assertEquals(minimumSpeed, Speed(0.0).steppedBy(-1, 1, minimumSpeed, maximumSpeed))
    }

    @Test
    fun tapsUpToTheNextHalfKmh() {
        assertEquals(Speed(3.5), Speed(3.3).steppedBy(1, 5, minimumSpeed, maximumSpeed))
    }

    @Test
    fun tapsDownToTheNextHalfKmh() {
        assertEquals(Speed(3.0), Speed(3.3).steppedBy(-1, 5, minimumSpeed, maximumSpeed))
    }

    @Test
    fun tapsAFullStepFromAHalfKmh() {
        assertEquals(Speed(4.0), Speed(3.5).steppedBy(1, 5, minimumSpeed, maximumSpeed))
    }

    @Test
    fun keepsTheRequestedSpeedWhileWalkingInManual() {
        assertTrue(keepsRequestedSpeed(walking))
    }

    @Test
    fun dropsTheRequestedSpeedWhenTheRemoteChangesIt() {
        assertFalse(keepsRequestedSpeed(walking.copy(remoteKey = RemoteKey.UP)))
    }

    @Test
    fun dropsTheRequestedSpeedOnceTheBeltStops() {
        assertFalse(keepsRequestedSpeed(walking.copy(beltState = BeltState.READY)))
    }

    @Test
    fun dropsTheRequestedSpeedInAutoMode() {
        assertFalse(keepsRequestedSpeed(walking.copy(mode = Mode.AUTO)))
    }

    @Test
    fun rampsDownFromTheStopKey() {
        assertTrue(isRampingDownAt(walking.copy(remoteKey = RemoteKey.STOP), false))
    }

    @Test
    fun keepsRampingDownWhileTheBeltRuns() {
        assertTrue(isRampingDownAt(walking.copy(speed = Speed(1.7)), true))
    }

    @Test
    fun stopsRampingDownOnceTheBeltStops() {
        assertFalse(isRampingDownAt(walking.copy(beltState = BeltState.READY), true))
    }

    @Test
    fun keepsRampingDownWithoutAStatus() {
        assertTrue(isRampingDownAt(status = null, wasRampingDown = true))
    }

    @Test
    fun doesNotRampDownWhileWalking() {
        assertFalse(isRampingDownAt(walking, false))
    }

    @Test
    fun showsTheLastSeenWhileReconnecting() {
        val state = workoutUiState(
            LinkState.Connecting,
            Readings(walking),
            isRampingDown = false,
            limits = null,
            selectedSpeed = null,
        )

        assertIs<TreadmillUiState.LastSeen>(state.treadmill)
    }
}
