package dev.bashforgo.walkingpad.app.statistics

import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.math.ceil
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlin.time.toJavaInstant

/**
 * A [measure]'s amount in each local hour of the day over a period's live workouts: [amounts],
 * indexed by hour, 0 to 23, and the [numberOfWorkoutDays] they came on. Shaded against
 * [hourlyCeiling] on a workout day, so a shade means the same amount in every period.
 */
data class HourlyTotals(
    val measure: Measure,
    val amounts: List<Long>,
    val numberOfWorkoutDays: Int,
    val hourlyCeiling: Long,
) {
    init {
        require(amounts.size == NUMBER_OF_HOURS_PER_DAY) {
            "One amount per hour, not ${amounts.size}"
        }
    }

    /**
     * Each hour's shade, from 0 for none to [NUMBER_OF_LEVELS] at [hourlyCeiling] on a workout day
     * or past it: the quarter of the ceiling its daily average reaches, rounded up, so any amount
     * shows. All 0 with no workout day.
     */
    val levels: List<Int>
        get() = amounts.map { amount ->
            val hasAmount = amount > 0 && numberOfWorkoutDays > 0
            if (hasAmount) levelOf(amount.toDouble() / numberOfWorkoutDays) else 0
        }

    /**
     * Each hour's height, 0 to 1: its amount against the busiest hour's, at least
     * [MINIMUM_HEIGHT] for any amount, 0 for none. The shape of the period, where [levels] are the
     * amount on a workout day, the same in every period. All 0 with no busiest hour.
     */
    val heights: List<Float>
        get() {
            val busiestAmount = busiestHour?.let(amounts::get) ?: return List(amounts.size) { 0f }
            return amounts.map { amount ->
                val height = amount.toFloat() / busiestAmount
                if (amount > 0) height.coerceAtLeast(MINIMUM_HEIGHT) else 0f
            }
        }

    /** The hour with the most, the earliest on a tie; null with none, or with no workout day. */
    val busiestHour: Int?
        get() = amounts.indices.maxByOrNull(amounts::get)?.takeIf { hour ->
            amounts[hour] > 0 && numberOfWorkoutDays > 0
        }

    /**
     * [hour]'s amount on an average workout day, rounded, in [measure]'s unit; for an hour with an
     * amount.
     */
    fun dailyAverageOf(hour: Int): Long =
        (amounts[hour].toDouble() / numberOfWorkoutDays).roundToLong()

    private fun levelOf(dailyAverage: Double): Int =
        ceil(dailyAverage / hourlyCeiling * NUMBER_OF_LEVELS).toInt().coerceAtMost(NUMBER_OF_LEVELS)

    companion object {
        private val NUMBER_OF_HOURS_PER_DAY = 1.days.inWholeHours.toInt()

        /** The shades of an hour with an amount, on top of the one for none. */
        const val NUMBER_OF_LEVELS = 4

        /** The least height of an hour with an amount, so any amount shows. */
        private const val MINIMUM_HEIGHT = 0.25f

        /**
         * [measure]'s amounts by local hour over [workoutHourBoundaries], of live workouts, against
         * its ceiling in [hourlyCeilings]. A workout's amount in an hour is its amount where the
         * hour ends less where it began: 0 at its start, its snapshot's at each hour boundary (0
         * with none), and its totals at its end. So an amount between two snapshots lands in the
         * later one's hour, a gap's whole in the hour it ends in, and the hours add up to the
         * totals. The workout days are the workouts' by start: a workout across midnight counts
         * once, on the day it started.
         */
        fun of(
            workoutHourBoundaries: List<WorkoutHourBoundaries>,
            measure: Measure,
            hourlyCeilings: HourlyCeilings,
        ): HourlyTotals {
            val amountsByHour = workoutHourBoundaries
                .flatMap { workout -> hourAmountsOf(workout, measure) }
                .groupingBy(HourAmount::hour)
                .fold(0L) { amount, hourAmount -> amount + hourAmount.amount }
            val workouts = workoutHourBoundaries.map(WorkoutHourBoundaries::workout)
            return HourlyTotals(
                measure,
                List(NUMBER_OF_HOURS_PER_DAY) { hour -> amountsByHour[hour] ?: 0L },
                workoutDays(workouts).size,
                measure.hourlyCeilingOf(hourlyCeilings),
            )
        }

        /** [workoutHourBoundaries]' amount of [measure] in each local hour it touches. */
        private fun hourAmountsOf(
            workoutHourBoundaries: WorkoutHourBoundaries,
            measure: Measure,
        ): List<HourAmount> {
            val workout = workoutHourBoundaries.workout
            val hourBoundaries = workoutHourBoundaries.hourBoundaries
            val hourStarts = listOf(workout.startedAt) + hourBoundaries.map(HourBoundary::at)
            val amountsAtBoundaries = hourBoundaries.map { hourBoundary ->
                hourBoundary.snapshotBefore?.let(measure::of) ?: 0L
            }
            val amounts = listOf(0L) + amountsAtBoundaries + measure.of(workout)
            val amountsInHours = amounts.zipWithNext { start, end -> end - start }
            return hourStarts.zip(amountsInHours) { hourStart, amount ->
                HourAmount(hourOf(hourStart, workout.zoneOffset), amount)
            }
        }

        /** The local hour of the day [at] is in, at [zoneOffset], 0 to 23. */
        private fun hourOf(at: Instant, zoneOffset: ZoneOffset): Int =
            LocalDateTime.ofInstant(at.toJavaInstant(), zoneOffset).hour
    }
}

/** A workout's [amount] of a measure in the local [hour] of the day. */
private data class HourAmount(val hour: Int, val amount: Long)
