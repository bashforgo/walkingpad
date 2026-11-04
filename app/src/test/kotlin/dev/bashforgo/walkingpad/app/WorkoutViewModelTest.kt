package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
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
    fun selectsTheTargetSpeedOverTheRequestedOne() {
        val state = workoutUiState(
            LinkState.Up,
            TreadmillState(
                walking,
                phase = Phase.Running,
                requestedSpeed = Speed(4.0),
                isStale = false,
            ),
            limits = null,
            targetSpeed = Speed(4.6),
        )
        val treadmillView = assertIs<TreadmillUiState.Live>(state.treadmill).treadmillView

        assertEquals(Speed(4.6), assertIs<TreadmillView.Awake>(treadmillView).selectedSpeed)
    }

    @Test
    fun showsTheLastSeenWhileReconnecting() {
        val state = workoutUiState(
            LinkState.Connecting,
            TreadmillState(walking, phase = Phase.Running),
            limits = null,
            targetSpeed = null,
        )

        assertIs<TreadmillUiState.LastSeen>(state.treadmill)
    }
}
