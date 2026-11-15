package dev.bashforgo.walkingpad.app.units

import dev.bashforgo.walkingpad.app.extensions.ceilDiv

/**
 * [speed] moved by [numberOfSteps] steps of [tenthsPerStep] tenths of [unitSystem]'s unit (km/h
 * or mph), never below 0, as the remote steps it. The first step only goes as far as the next
 * multiple of the step: 3.3 goes up to 3.5 and down to 3.0 in steps of 0.5.
 */
fun stepOnGrid(
    speed: Speed,
    numberOfSteps: Int,
    tenthsPerStep: Int,
    unitSystem: UnitSystem,
): Speed {
    /** Rounded, not floored: a speed sent from the mph grid is off it by up to 0.03 mph. */
    val tenths = tenthsOf(unitSystem.speedValueOf(speed))

    /** Onto the step grid on the side away from the direction of travel, then whole steps. */
    val onGrid = if (numberOfSteps > 0) {
        tenths.floorDiv(tenthsPerStep)
    } else {
        tenths.ceilDiv(tenthsPerStep)
    }
    val stepped = ((onGrid + numberOfSteps) * tenthsPerStep).coerceAtLeast(0)
    return unitSystem.speedOf(valueOfTenths(stepped))
}
