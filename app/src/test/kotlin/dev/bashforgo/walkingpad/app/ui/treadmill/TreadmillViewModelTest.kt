@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.ui.treadmill

import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.PhasedStatus
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.limitsOf
import dev.bashforgo.walkingpad.lib.testing.readyManualFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.statusOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class TreadmillViewModelTest {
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

    private val liveRunning = TreadmillState(PhasedStatus(Phase.Running, running), isStale = false)

    private val limits = limitsOf(speedOf(0.5), speedOf(6.0))

    @Test
    fun `steps from the target speed over the requested one`() {
        val treadmillState = liveRunning.copy(requestedSpeed = speedOf(4.0))

        assertEquals(
            SteppedSpeed(speedOf(4.7), limits),
            steppedSpeed(
                treadmillState,
                limits,
                targetSpeed = speedOf(4.6),
                numberOfSteps = 1,
                tenthsPerStep = 1,
            ),
        )
    }

    @Test
    fun `steps from the requested speed over the belt's`() {
        val treadmillState = liveRunning.copy(requestedSpeed = speedOf(4.0))

        assertEquals(
            SteppedSpeed(speedOf(4.1), limits),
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
            SteppedSpeed(speedOf(3.6), limits),
            steppedSpeed(
                liveRunning,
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
            SteppedSpeed(speedOf(6.0), limits),
            steppedSpeed(
                liveRunning,
                limits,
                targetSpeed = speedOf(5.9),
                numberOfSteps = 5,
                tenthsPerStep = 1,
            ),
        )
    }

    @Test
    fun `steps nothing while stale`() {
        val treadmillState = liveRunning.copy(isStale = true)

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
                liveRunning,
                limits = null,
                targetSpeed = null,
                numberOfSteps = 1,
                tenthsPerStep = 1,
            ),
        )
    }

    @Test
    fun `keeps the target speed while running in manual mode`() {
        assertFalse(hasLostSpeedControl(liveRunning))
    }

    @Test
    fun `drops the target speed while stale`() {
        assertTrue(hasLostSpeedControl(liveRunning.copy(isStale = true)))
    }

    @Test
    fun `drops the target speed once the belt stops`() {
        val treadmillState = liveRunning.copy(PhasedStatus(Phase.Ready, statusOf(readyManualFrame)))

        assertTrue(hasLostSpeedControl(treadmillState))
    }

    @Test
    fun `drops the target speed in auto mode`() {
        val auto = running.copy(mode = Mode.AUTO)
        val treadmillState = liveRunning.copy(PhasedStatus(Phase.Running, auto))

        assertTrue(hasLostSpeedControl(treadmillState))
    }

    @Test
    fun `selects the target speed over the requested one`() {
        val treadmillUiState = treadmillUiState(
            TreadmillState(
                PhasedStatus(Phase.Running, running),
                requestedSpeed = speedOf(4.0),
                isStale = false,
            ),
            limits = null,
            targetSpeed = speedOf(4.6),
            currentBout = null,
            readoutLayout = null,
        )
        val treadmillView = assertIs<TreadmillUiState.Live>(treadmillUiState).treadmillView

        assertEquals(Speed(4.6), assertIs<TreadmillView.Normal>(treadmillView).selectedSpeed)
    }

    @Test
    fun `shows the last seen while stale`() {
        val treadmillUiState = treadmillUiState(
            TreadmillState(PhasedStatus(Phase.Running, running)),
            limits = null,
            targetSpeed = null,
            currentBout = null,
            readoutLayout = null,
        )

        assertIs<TreadmillUiState.LastSeen>(treadmillUiState)
    }
}
