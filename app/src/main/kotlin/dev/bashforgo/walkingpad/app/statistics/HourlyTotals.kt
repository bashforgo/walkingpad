package dev.bashforgo.walkingpad.app.statistics

import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.math.ceil
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlin.time.toJavaInstant

/**
 * A [measure]'s amount in each local hour of the day over a period's live workouts: [values],
 * indexed by hour, 0 to 23, and the [numberOfWorkoutDays] they came on. Shaded against
 * [hourlyCeiling] on a workout day, so a shade means the same amount in every period.
 */
data class HourlyTotals(
    val measure: Measure,
    val values: List<Long>,
    val numberOfWorkoutDays: Int,
    val hourlyCeiling: Long,
) {
    init {
        require(values.size == NUMBER_OF_HOURS_PER_DAY) {
            "One value per hour, not ${values.size}"
        }
    }

    /**
     * Each hour's cell. Its level: from 0 for none to [NUMBER_OF_LEVELS] at [hourlyCeiling] on a
     * workout day or past it, the quarter of the ceiling its daily average reaches, rounded up, so
     * any amount shows; all 0 with no workout day. Its height: its amount against the busiest
     * hour's, at least [MINIMUM_HEIGHT] for any amount, 0 for none; all 0 with no busiest hour.
     * The height is the shape of the period, where the level is the amount on a workout day, the
     * same in every period.
     */
    val cells: List<LevelCell>
        get() {
            val busiestValue = busiestHour?.let(values::get)
            return values.map { value ->
                LevelCell(levelOf(value), heightOf(value, busiestValue))
            }
        }

    /** The hour with the most, the earliest on a tie; null with none, or with no workout day. */
    val busiestHour: Int?
        get() = values.indices.maxByOrNull(values::get)?.takeIf { hour ->
            values[hour] > 0 && numberOfWorkoutDays > 0
        }

    /** [hour]'s amount on an average workout day, rounded; for an hour with an amount. */
    fun dailyAverageOf(hour: Int): Amount =
        Amount(measure, (values[hour].toDouble() / numberOfWorkoutDays).roundToLong())

    private fun levelOf(value: Long): Int {
        val isNone = value <= 0 || numberOfWorkoutDays == 0
        if (isNone) return 0
        val dailyAverage = value.toDouble() / numberOfWorkoutDays
        return ceil(dailyAverage / hourlyCeiling * NUMBER_OF_LEVELS)
            .toInt()
            .coerceAtMost(NUMBER_OF_LEVELS)
    }

    /** [value] against [busiestValue]; 0 for none, or without a busiest hour. */
    private fun heightOf(value: Long, busiestValue: Long?): Float {
        if (busiestValue == null || value <= 0) return 0f
        return (value.toFloat() / busiestValue).coerceAtLeast(MINIMUM_HEIGHT)
    }

    companion object {
        private val NUMBER_OF_HOURS_PER_DAY = 1.days.inWholeHours.toInt()

        /** The shades of an hour with an amount, on top of the one for none. */
        const val NUMBER_OF_LEVELS = 4

        /** The least height of an hour with an amount, so any amount shows. */
        private const val MINIMUM_HEIGHT = 0.25f

        /**
         * [measure]'s values by local hour over [workoutHourBoundaries], of live workouts, against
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
            val valuesByHour = workoutHourBoundaries
                .flatMap { workout -> hourValuesOf(workout, measure) }
                .groupingBy(HourValue::hour)
                .fold(0L) { sum, hourValue -> sum + hourValue.value }
            val workouts = workoutHourBoundaries.map(WorkoutHourBoundaries::workout)
            return HourlyTotals(
                measure,
                List(NUMBER_OF_HOURS_PER_DAY) { hour -> valuesByHour[hour] ?: 0L },
                workoutDays(workouts).size,
                measure.hourlyCeilingOf(hourlyCeilings),
            )
        }

        /** [workoutHourBoundaries]' amount of [measure] in each local hour it touches. */
        private fun hourValuesOf(
            workoutHourBoundaries: WorkoutHourBoundaries,
            measure: Measure,
        ): List<HourValue> {
            val workout = workoutHourBoundaries.workout
            val hourBoundaries = workoutHourBoundaries.hourBoundaries
            val hourStarts = listOf(workout.startedAt) + hourBoundaries.map(HourBoundary::at)
            val valuesAtBoundaries = hourBoundaries.map { hourBoundary ->
                hourBoundary.snapshotBefore?.let(measure::of) ?: 0L
            }
            val values = listOf(0L) + valuesAtBoundaries + measure.of(workout)
            val valuesInHours = values.zipWithNext { start, end -> end - start }
            return hourStarts.zip(valuesInHours) { hourStart, value ->
                HourValue(hourOf(hourStart, workout.zoneOffset), value)
            }
        }

        /** The local hour of the day [at] is in, at [zoneOffset], 0 to 23. */
        private fun hourOf(at: Instant, zoneOffset: ZoneOffset): Int =
            LocalDateTime.ofInstant(at.toJavaInstant(), zoneOffset).hour
    }
}

/** A workout's amount of a measure, its [value], in the local [hour] of the day. */
private data class HourValue(val hour: Int, val value: Long)
