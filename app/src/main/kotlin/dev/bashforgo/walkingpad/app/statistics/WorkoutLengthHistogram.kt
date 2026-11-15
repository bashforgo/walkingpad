package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Workout
import dev.bashforgo.walkingpad.app.statistics.WorkoutLengthHistogram.Bin
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * Workouts by their amount of [measure]: in [rangeBins] of the measure's round width from 0, then
 * in [topBin], the ones at 2 h worth of it or past it. [tallestBinOfAnyPeriod] is the bin with
 * the most workouts in any period of the same size, this one included: the y axis's top, so
 * heights compare across periods.
 */
data class WorkoutLengthHistogram(
    val measure: Measure,
    val rangeBins: List<Bin.Range>,
    val topBin: Bin.Top,
    val tallestBinOfAnyPeriod: Bin,
) {
    /** Every bin, from the least. */
    val bins: List<Bin> get() = rangeBins + topBin

    /** The bin with the most workouts, the one of the least on a tie. */
    val mostCommonBin: Bin get() = bins.maxBy(Bin::numberOfWorkouts)

    /** A bin of workouts by their amount of the measure, from [start], in its unit. */
    sealed interface Bin {
        val start: Long
        val numberOfWorkouts: Int

        /** The workouts from [start] to just under [end]. */
        data class Range(
            override val start: Long,
            val end: Long,
            override val numberOfWorkouts: Int,
        ) : Bin

        /** The workouts at [start] or past it. */
        data class Top(override val start: Long, override val numberOfWorkouts: Int) : Bin
    }

    companion object {
        /** The top bin's start: 2 h worth, where the duration counter stops for the cooldown. */
        private const val NUMBER_OF_HOURS_IN_TOP_BIN = 2

        /**
         * [workoutsInPeriod] by [measure], its ceiling from [hourlyCeilings] and its bins' width
         * in [unitSystem]; its tallest bin of any period against [workoutsByPeriod], the
         * workouts of each period of the same size.
         */
        fun of(
            workoutsInPeriod: List<Workout>,
            workoutsByPeriod: Map<Period, List<Workout>>,
            measure: Measure,
            hourlyCeilings: HourlyCeilings,
            unitSystem: UnitSystem,
        ): WorkoutLengthHistogram {
            val binning = Binning(
                measure,
                measure.binWidthIn(unitSystem),
                measure.hourlyCeilingOf(hourlyCeilings) * NUMBER_OF_HOURS_IN_TOP_BIN,
            )
            val rangeBins = binning.rangeBinsOf(workoutsInPeriod)
            val topBin = binning.topBinOf(workoutsInPeriod)
            val bins = rangeBins + topBin
            val tallestBinOfAnyPeriod = (bins + workoutsByPeriod.values.flatMap(binning::binsOf))
                .maxBy(Bin::numberOfWorkouts)
            return WorkoutLengthHistogram(measure, rangeBins, topBin, tallestBinOfAnyPeriod)
        }
    }
}

/**
 * How workouts fall into bins by [measure]: of [width] from 0, the last one shorter where the top
 * bin, from [topBinStart], cuts it.
 */
private class Binning(
    private val measure: Measure,
    private val width: Long,
    private val topBinStart: Long,
) {
    fun binsOf(workouts: List<Workout>): List<Bin> = rangeBinsOf(workouts) + topBinOf(workouts)

    fun rangeBinsOf(workouts: List<Workout>): List<Bin.Range> {
        val amounts = workouts.map(measure::of)
        return (0 until topBinStart step width).map { start ->
            val end = minOf(start + width, topBinStart)
            Bin.Range(start, end, amounts.count { amount -> amount in start..<end })
        }
    }

    fun topBinOf(workouts: List<Workout>): Bin.Top =
        Bin.Top(topBinStart, workouts.count { workout -> measure.of(workout) >= topBinStart })
}
