package dev.bashforgo.walkingpad.app.ui.treadmill

import dev.bashforgo.walkingpad.app.history.CurrentBout
import dev.bashforgo.walkingpad.app.treadmill.TreadmillCondition
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.WorkoutClock
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.Property
import kotlin.time.Duration

/**
 * The values the readouts show, as the app's values. The belt's [speed] and the status's counters
 * come from the last status; [calories] is null until the treadmill reports it. Speeds and
 * distances show in [unitSystem]'s units. The [duration] ticks by [workoutClock] while it runs.
 * The [currentBout] is the stored open workout's, null with no open workout, or before the history
 * has folded it.
 */
data class ReadoutValues(
    val speed: Speed,
    val duration: Duration,
    val currentBout: CurrentBout?,
    val distance: Distance,
    val numberOfSteps: UInt,
    val calories: Energy?,
    val unitSystem: UnitSystem,
    val workoutClock: WorkoutClock?,
) {
    companion object {
        /**
         * Returns the readout values of [treadmillState], live or last seen, with the history's
         * [currentBout]; null unless the treadmill's condition is [TreadmillCondition.Normal], the
         * only one with readouts.
         */
        fun fromTreadmillState(
            treadmillState: TreadmillState,
            currentBout: CurrentBout?,
        ): ReadoutValues? {
            val status = treadmillState.phasedStatus
                ?.takeIf { phasedStatus -> phasedStatus.condition == TreadmillCondition.Normal }
                ?.status
                ?: return null
            return ReadoutValues(
                Speed.fromTreadmillSpeed(status.speed),
                status.duration,
                currentBout,
                Distance.fromTreadmillDistance(status.distance),
                status.numberOfSteps,
                calories = treadmillState.propertyValues?.get(Property.CALORIES)
                    ?.let(Energy::fromTreadmillEnergy),
                treadmillState.unitSystem,
                treadmillState.workoutClock,
            )
        }
    }
}
