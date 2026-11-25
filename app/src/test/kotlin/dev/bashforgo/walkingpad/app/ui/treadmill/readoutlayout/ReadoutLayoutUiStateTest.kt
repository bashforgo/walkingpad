@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import dev.bashforgo.walkingpad.app.history.CurrentBout
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.linkChanged
import dev.bashforgo.walkingpad.app.treadmill.received
import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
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
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ReadoutLayoutUiStateTest {
    private val readoutLayout = ReadoutLayout(Readout.STEPS, listOf(Readout.SPEED))

    /** Faster than the stand-in readout values' 3.5 km/h, to tell them apart. */
    private val running = Status(
        beltState = BeltState.RUNNING,
        speed = speedOf(4.2),
        mode = Mode.MANUAL,
        duration = 12.minutes,
        distance = TreadmillDistance(70u),
        numberOfSteps = 1100u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )

    @Test
    fun `shows the readout values out of standby`() {
        val treadmillState = TreadmillState().received(running, RECEIVED_AT)
        val currentBout = CurrentBout(9.minutes, 12.minutes, workoutClock = null)

        val uiState = ReadoutLayoutUiState.fromTreadmillState(
            readoutLayout,
            treadmillState,
            currentBout,
        )

        assertEquals(readoutLayout, uiState.readoutLayout)
        assertEquals(Speed(4.2), uiState.readoutValues.speed)
        assertEquals(currentBout, uiState.readoutValues.currentBout)
    }

    @Test
    fun `shows the last seen values while stale`() {
        val treadmillState = TreadmillState().received(running, RECEIVED_AT).linkChanged()

        val uiState = ReadoutLayoutUiState.fromTreadmillState(
            readoutLayout,
            treadmillState,
            currentBout = null,
        )

        assertEquals(Speed(4.2), uiState.readoutValues.speed)
    }

    @Test
    fun `shows the stand-in readout values with no status yet`() {
        val uiState = ReadoutLayoutUiState.fromTreadmillState(
            readoutLayout,
            TreadmillState(),
            currentBout = null,
        )

        assertEquals(Speed(3.5), uiState.readoutValues.speed)
        assertEquals(UnitSystem.METRIC, uiState.readoutValues.unitSystem)
    }

    @Test
    fun `shows the stand-in readout values in the panel's unit system`() {
        val imperial = Property.UNIT_SYSTEM to rawValueOf(Property.UNIT_SYSTEM, 1u)
        val treadmillState = TreadmillState(propertyValues = propertyValuesOf(imperial))

        val uiState = ReadoutLayoutUiState.fromTreadmillState(
            readoutLayout,
            treadmillState,
            currentBout = null,
        )

        assertEquals(UnitSystem.IMPERIAL, uiState.readoutValues.unitSystem)
    }

    @Test
    fun `shows the stand-in readout values in standby`() {
        val standby = running.copy(beltState = BeltState.STANDBY, mode = Mode.STANDBY)
        val treadmillState = TreadmillState().received(standby, RECEIVED_AT)

        val uiState = ReadoutLayoutUiState.fromTreadmillState(
            readoutLayout,
            treadmillState,
            currentBout = null,
        )

        assertEquals(Speed(3.5), uiState.readoutValues.speed)
    }
}

private val RECEIVED_AT = Instant.parse("2026-11-25T09:41:00Z")
