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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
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
