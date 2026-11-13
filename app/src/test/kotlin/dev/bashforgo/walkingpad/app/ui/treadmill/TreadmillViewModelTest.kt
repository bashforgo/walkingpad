@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.ui.treadmill

import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.limitsOf
import dev.bashforgo.walkingpad.lib.testing.readyManualFrame
import dev.bashforgo.walkingpad.lib.testing.statusOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class TreadmillViewModelTest {
    private val walking = Status(
        beltState = BeltState.RUNNING,
        speed = Speed(3.5),
        mode = Mode.MANUAL,
        duration = 12.minutes,
        distance = Distance(700u),
        numberOfSteps = 1100u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )

    private val liveWalking = TreadmillState(walking, phase = Phase.Running, isStale = false)

    private val limits = limitsOf(Speed(0.5), Speed(6.0))

    @Test
    fun `steps from the target speed over the requested one`() {
        val treadmillState = liveWalking.copy(requestedSpeed = Speed(4.0))

        assertEquals(
            SteppedSpeed(Speed(4.7), limits),
            steppedSpeed(
                treadmillState,
                limits,
                targetSpeed = Speed(4.6),
                numberOfSteps = 1,
                tenthsPerStep = 1,
            ),
        )
    }

    @Test
    fun `steps from the requested speed over the belt's`() {
        val treadmillState = liveWalking.copy(requestedSpeed = Speed(4.0))

        assertEquals(
            SteppedSpeed(Speed(4.1), limits),
            steppedSpeed(
                treadmillState,
                limits,
                targetSpeed = null,
                numberOfSteps = 1,
                tenthsPerStep = 1,
            ),
        )
    }

    @Test
    fun `steps from the belt's speed with none requested`() {
        assertEquals(
            SteppedSpeed(Speed(3.6), limits),
            steppedSpeed(
                liveWalking,
                limits,
                targetSpeed = null,
                numberOfSteps = 1,
                tenthsPerStep = 1,
            ),
        )
    }

    @Test
    fun `keeps the stepped speed within the limits`() {
        assertEquals(
            SteppedSpeed(Speed(6.0), limits),
            steppedSpeed(
                liveWalking,
                limits,
                targetSpeed = Speed(5.9),
                numberOfSteps = 5,
                tenthsPerStep = 1,
            ),
        )
    }

    @Test
    fun `steps nothing while stale`() {
        val treadmillState = liveWalking.copy(isStale = true)

        assertNull(
            steppedSpeed(
                treadmillState,
                limits,
                targetSpeed = null,
                numberOfSteps = 1,
                tenthsPerStep = 1,
            ),
        )
    }

    @Test
    fun `steps nothing before the limits`() {
        assertNull(
            steppedSpeed(
                liveWalking,
                limits = null,
                targetSpeed = null,
                numberOfSteps = 1,
                tenthsPerStep = 1,
            ),
        )
    }

    @Test
    fun `keeps the target speed while walking in manual mode`() {
        assertFalse(hasLostSpeedControl(liveWalking))
    }

    @Test
    fun `drops the target speed while stale`() {
        assertTrue(hasLostSpeedControl(liveWalking.copy(isStale = true)))
    }

    @Test
    fun `drops the target speed once the belt stops`() {
        val treadmillState = liveWalking.copy(statusOf(readyManualFrame), phase = Phase.Ready)

        assertTrue(hasLostSpeedControl(treadmillState))
    }

    @Test
    fun `drops the target speed in auto mode`() {
        val treadmillState = liveWalking.copy(walking.copy(mode = Mode.AUTO))

        assertTrue(hasLostSpeedControl(treadmillState))
    }

    @Test
    fun `steps by tenths of a kmh`() {
        assertEquals(Speed(3.8), stepOnGrid(Speed(3.5), 3, 1, UnitSystem.METRIC))
    }

    @Test
    fun `steps from a speed off the grid`() {
        val offTheGrid = Speed(2.1000000000000005)

        assertEquals(Speed(2.2), stepOnGrid(offTheGrid, 1, 1, UnitSystem.METRIC))
    }

    @Test
    fun `taps up to the next half kmh`() {
        assertEquals(Speed(3.5), stepOnGrid(Speed(3.3), 1, 5, UnitSystem.METRIC))
    }

    @Test
    fun `taps down to the next half kmh`() {
        assertEquals(Speed(3.0), stepOnGrid(Speed(3.3), -1, 5, UnitSystem.METRIC))
    }

    @Test
    fun `taps a full step from a half kmh`() {
        assertEquals(Speed(4.0), stepOnGrid(Speed(3.5), 1, 5, UnitSystem.METRIC))
    }

    /** 4.0 km/h is 2.49 mph; 3.0 mph is 4.83 km/h. */
    @Test
    fun `taps onto a half mph in imperial`() {
        assertEquals(Speed(4.8), stepOnGrid(Speed(4.0), 1, 5, UnitSystem.IMPERIAL))
    }

    /** 4.0 km/h, sent for 2.5 mph, is 2.49 mph: floored, it would step back onto 2.5. */
    @Test
    fun `steps by tenths of a mph from a speed on the mph grid`() {
        assertEquals(Speed(4.2), stepOnGrid(Speed(4.0), 1, 1, UnitSystem.IMPERIAL))
    }

    @Test
    fun `selects the target speed over the requested one`() {
        val treadmillUiState = treadmillUiState(
            TreadmillState(
                walking,
                phase = Phase.Running,
                requestedSpeed = Speed(4.0),
                isStale = false,
            ),
            limits = null,
            targetSpeed = Speed(4.6),
        )
        val treadmillView = assertIs<TreadmillUiState.Live>(treadmillUiState).treadmillView

        assertEquals(Speed(4.6), assertIs<TreadmillView.Normal>(treadmillView).selectedSpeed)
    }

    @Test
    fun `shows the last seen while stale`() {
        val treadmillUiState = treadmillUiState(
            TreadmillState(walking, phase = Phase.Running),
            limits = null,
            targetSpeed = null,
        )

        assertIs<TreadmillUiState.LastSeen>(treadmillUiState)
    }
}
