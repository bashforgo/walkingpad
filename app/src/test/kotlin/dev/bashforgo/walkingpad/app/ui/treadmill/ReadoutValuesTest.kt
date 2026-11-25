@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.ui.treadmill

import dev.bashforgo.walkingpad.app.history.CurrentBout
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.linkChanged
import dev.bashforgo.walkingpad.app.treadmill.polled
import dev.bashforgo.walkingpad.app.treadmill.received
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ReadoutValuesTest {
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
    fun `gives the status's values as the app's`() {
        val readoutValues =
            assertNotNull(readoutValuesOf(TreadmillState().received(running, RECEIVED_AT)))

        assertEquals(Speed(3.5), readoutValues.speed)
        assertEquals(12.minutes, readoutValues.duration)
        assertEquals(Distance(700u), readoutValues.distance)
        assertEquals(1100u, readoutValues.numberOfSteps)
        assertEquals(UnitSystem.METRIC, readoutValues.unitSystem)
    }

    @Test
    fun `shows the polled calories as the app's`() {
        val calories = Property.CALORIES to rawValueOf(Property.CALORIES, 8450u)
        val treadmillState = TreadmillState()
            .polled(propertyValuesOf(calories))
            .received(running, RECEIVED_AT)

        assertEquals(Energy(84.5), readoutValuesOf(treadmillState)?.calories)
    }

    @Test
    fun `carries the history's current bout`() {
        val currentBout = CurrentBout(9.minutes, 12.minutes, workoutClock = null)

        val readoutValues = ReadoutValues.fromTreadmillState(
            TreadmillState().received(running, RECEIVED_AT),
            currentBout,
        )

        assertEquals(currentBout, readoutValues?.currentBout)
    }

    @Test
    fun `keeps the last seen values while stale`() {
        val treadmillState = TreadmillState().received(running, RECEIVED_AT).linkChanged()

        assertNotNull(readoutValuesOf(treadmillState))
    }

    @Test
    fun `has no readout values before the first status`() {
        assertNull(readoutValuesOf(TreadmillState()))
    }

    @Test
    fun `has no readout values in standby`() {
        val standby = running.copy(beltState = BeltState.STANDBY, mode = Mode.STANDBY)

        assertNull(readoutValuesOf(TreadmillState().received(standby, RECEIVED_AT)))
    }

    @Test
    fun `has no readout values with an error`() {
        val error = running.copy(errorCode = ErrorCode.LOW_VOLTAGE)

        assertNull(readoutValuesOf(TreadmillState().received(error, RECEIVED_AT)))
    }

    private fun readoutValuesOf(treadmillState: TreadmillState): ReadoutValues? =
        ReadoutValues.fromTreadmillState(treadmillState, currentBout = null)
}

private val RECEIVED_AT = Instant.parse("2026-11-25T09:41:00Z")
