package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.CurrentBout
import dev.bashforgo.walkingpad.app.units.UnitSystem
import kotlinx.serialization.Serializable

/**
 * What a readout on the treadmill screen shows. [PACE] is the speed's pace, and [CURRENT_BOUT] is
 * the duration of the workout's current bout ([CurrentBout]).
 */
enum class Readout {
    SPEED,
    PACE,
    DURATION,
    CURRENT_BOUT,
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

        PACE -> when (unitSystem) {
            UnitSystem.METRIC -> R.string.treadmill_label_pace_km
            UnitSystem.IMPERIAL -> R.string.treadmill_label_pace_mi
        }

        DURATION -> R.string.treadmill_label_duration

        CURRENT_BOUT -> R.string.treadmill_label_current_bout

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
 * readout shows once at most. Stored by [StoredReadoutLayout], each readout by its name: renaming
 * a readout, or a field, drops the stored readout layout.
 */
@Serializable
data class ReadoutLayout(val headline: Readout, val smallReadouts: List<Readout>) {
    init {
        val readouts = listOf(headline) + smallReadouts
        require(readouts.distinct() == readouts) { "A readout shows twice: $this" }
    }

    /** The readouts not shown, in [Readout]'s order. */
    val hiddenReadouts: List<Readout>
        get() = Readout.entries - smallReadouts.toSet() - headline

    /** Hides [readout] if it's a small readout; the headline is never hidden. */
    fun hide(readout: Readout): ReadoutLayout = copy(smallReadouts = smallReadouts - readout)

    /** Shows [readout] at the end of the small readouts, if it's hidden. */
    fun show(readout: Readout): ReadoutLayout =
        if (readout in hiddenReadouts) copy(smallReadouts = smallReadouts + readout) else this

    /**
     * Puts [readout] at [index] among the small readouts: a small readout moves there, a hidden one
     * is shown there. [index] is its place among them afterwards. The headline stays the headline:
     * moving it gives this readout layout as it is.
     *
     * @throws IllegalArgumentException if [index] is past the end of the small readouts.
     */
    fun move(readout: Readout, index: Int): ReadoutLayout {
        if (readout == headline) return this
        val otherSmallReadouts = smallReadouts - readout
        require(index in 0..otherSmallReadouts.size) { "No place $index for $readout in $this" }
        return copy(
            smallReadouts = buildList {
                addAll(otherSmallReadouts)
                add(index, readout)
            },
        )
    }

    /**
     * Makes [readout] the headline. The headline takes its place: among the small readouts, or the
     * hidden ones.
     */
    fun withHeadline(readout: Readout): ReadoutLayout = copy(
        headline = readout,
        smallReadouts = smallReadouts.map { smallReadout ->
            if (smallReadout == readout) headline else smallReadout
        },
    )

    companion object {
        /**
         * The speed as the headline, over every other readout, two side by side: the durations,
         * then the distance and the pace, then the steps and the calories.
         */
        val DEFAULT = ReadoutLayout(
            Readout.SPEED,
            listOf(
                Readout.DURATION,
                Readout.CURRENT_BOUT,
                Readout.DISTANCE,
                Readout.PACE,
                Readout.STEPS,
                Readout.CALORIES,
            ),
        )
    }
}
