package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.MinutesWalkedByHour
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** The time walked in each hour of the local day, [durations] indexed by the hour, 0 to 23. */
data class HourlyMinutes(val durations: List<Duration>) {
    init {
        require(durations.size == NUMBER_OF_HOURS_PER_DAY) {
            "One duration per hour, not ${durations.size}"
        }
    }

    /**
     * The top of the color scale: the busiest hour, at least an hour. A day's hour holds at most
     * an hour; a longer period's sums go past it.
     */
    val scaleMaximum: Duration get() = maxOf(1.hours, durations.max())

    /**
     * Each hour's shade, from 0 for nothing walked to [NUMBER_OF_LEVELS] at [scaleMaximum]: the
     * quarter of it the hour reaches, rounded up, so any walking shows.
     */
    val levels: List<Int>
        get() = durations.map { duration ->
            ceil(duration / scaleMaximum * NUMBER_OF_LEVELS).toInt()
        }

    /** The hour walked most, the earliest on a tie; null with nothing walked. */
    val busiestHour: Int?
        get() = durations.indices.maxByOrNull(durations::get)?.takeIf { hour ->
            durations[hour] > Duration.ZERO
        }

    operator fun plus(other: HourlyMinutes) =
        HourlyMinutes(durations.zip(other.durations, Duration::plus))

    companion object {
        private val NUMBER_OF_HOURS_PER_DAY = 1.days.inWholeHours.toInt()

        /** The shades of an hour walked in, on top of the one for nothing walked. */
        const val NUMBER_OF_LEVELS = 4

        val NONE = of(emptyMap())

        /** The [durationsByHour], an hour missing from them as nothing walked. */
        fun of(durationsByHour: Map<Int, Duration>) = HourlyMinutes(
            List(NUMBER_OF_HOURS_PER_DAY) { hour -> durationsByHour[hour] ?: Duration.ZERO },
        )

        /** One duration per hour of [rows], an hour missing from them as nothing walked. */
        fun fromRows(rows: List<MinutesWalkedByHour>): HourlyMinutes =
            of(rows.associate { row -> row.hour.toInt() to row.numberOfMinutes.minutes })
    }
}
