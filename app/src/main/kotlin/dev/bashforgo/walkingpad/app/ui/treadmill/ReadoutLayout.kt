package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.units.UnitSystem

/** What a readout on the treadmill screen shows. */
enum class Readout {
    SPEED,
    DURATION,
    DISTANCE,
    STEPS,
    CALORIES,
    ;

    /** Gives its readout tile's label: its name, and its unit in [unitSystem] if it has one. */
    @StringRes
    fun labelStringIdOf(unitSystem: UnitSystem): Int = when (this) {
        SPEED -> when (unitSystem) {
            UnitSystem.METRIC -> R.string.treadmill_label_speed_kmh
            UnitSystem.IMPERIAL -> R.string.treadmill_label_speed_mph
        }

        DURATION -> R.string.treadmill_label_duration

        DISTANCE -> when (unitSystem) {
            UnitSystem.METRIC -> R.string.treadmill_label_distance_km
            UnitSystem.IMPERIAL -> R.string.treadmill_label_distance_mi
        }

        STEPS -> R.string.treadmill_label_steps

        CALORIES -> R.string.treadmill_label_calories
    }
}

/**
 * The readouts the treadmill screen shows: one [headline], large, over the [smallReadouts]. Each
 * readout shows once at most.
 */
data class ReadoutLayout(val headline: Readout, val smallReadouts: List<Readout>) {
    init {
        val readouts = listOf(headline) + smallReadouts
        require(readouts.distinct() == readouts) { "A readout shows twice: $this" }
    }

    companion object {
        /** The speed as the headline, over every other readout. */
        val DEFAULT = ReadoutLayout(
            Readout.SPEED,
            listOf(Readout.DURATION, Readout.DISTANCE, Readout.STEPS, Readout.CALORIES),
        )
    }
}
