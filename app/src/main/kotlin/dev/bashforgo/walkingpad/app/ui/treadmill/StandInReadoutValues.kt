package dev.bashforgo.walkingpad.app.ui.treadmill

import dev.bashforgo.walkingpad.app.history.CurrentBout
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import kotlin.time.Duration.Companion.minutes

/**
 * Returns the stand-in readout values: a made-up workout of 23 minutes at 3.5 km/h, frozen, with
 * no workout clock, in [unitSystem]. The readout layout screen shows them while the treadmill
 * screen shows no readouts, so each readout still shows what it would.
 */
fun standInReadoutValues(unitSystem: UnitSystem): ReadoutValues = ReadoutValues(
    Speed(kmh = 3.5),
    STAND_IN_DURATION,
    CurrentBout(
        durationAtStart = 9.minutes,
        workoutDuration = STAND_IN_DURATION,
        workoutClock = null,
    ),
    Distance(meters = 1340u),
    numberOfSteps = 2051u,
    Energy(kcal = 84.5),
    unitSystem,
    workoutClock = null,
)

private val STAND_IN_DURATION = 23.minutes
