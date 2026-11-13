package dev.bashforgo.walkingpad.app.console

import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.rawValueOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

@OptIn(TestOnly::class)
class ConsoleTest {
    @Test
    fun `remembers only polled unit systems, each change once`() = runTest {
        val imperial = polledState(UnitSystem.IMPERIAL)
        val metric = polledState(UnitSystem.METRIC)

        val unitSystems = polledUnitSystems(
            flowOf(TreadmillState(), imperial, imperial, TreadmillState(), metric),
        ).toList()

        assertEquals(listOf(UnitSystem.IMPERIAL, UnitSystem.METRIC), unitSystems)
    }

    private fun polledState(unitSystem: UnitSystem): TreadmillState {
        val code = if (unitSystem == UnitSystem.IMPERIAL) 1u else 0u
        val unitSystemValue = Property.UNIT_SYSTEM to rawValueOf(Property.UNIT_SYSTEM, code)
        return TreadmillState(propertyValues = propertyValuesOf(unitSystemValue))
    }
}
