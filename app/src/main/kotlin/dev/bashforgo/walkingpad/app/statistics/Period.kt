package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Workout
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** The workouts the Summary shows, by the local day each started on, and what it compares. */
sealed interface Period {
    val size: PeriodSize

    /** The days compared with, both ends included; null for none. */
    val comparedDateRange: ClosedRange<LocalDate>?

    /** Whether a workout that started on [date], a local day, counts. */
    operator fun contains(date: LocalDate): Boolean

    /** Whether any day of [otherDateRange] is in it. */
    fun overlaps(otherDateRange: ClosedRange<LocalDate>): Boolean

    /** Every workout, compared with nothing. */
    data object AllTime : Period {
        override val size = PeriodSize.TOTAL
        override val comparedDateRange: ClosedRange<LocalDate>? = null

        override fun contains(date: LocalDate) = true

        override fun overlaps(otherDateRange: ClosedRange<LocalDate>) = true
    }

    /** The days in [dateRange], both ends included. */
    sealed interface Bounded : Period {
        val dateRange: ClosedRange<LocalDate>

        override fun contains(date: LocalDate) = date in dateRange

        override fun overlaps(otherDateRange: ClosedRange<LocalDate>) =
            otherDateRange.start <= dateRange.endInclusive &&
                otherDateRange.endInclusive >= dateRange.start
    }

    /**
     * The last days up to today, [dateRange]: today alone, or the last 7 or 30, in place of the
     * day, week or month still running. Compared with as many whole days before them: today with
     * all of yesterday, so the change shows what's left to catch up.
     */
    data class Recent(
        override val size: PeriodSize,
        override val dateRange: ClosedRange<LocalDate>,
    ) : Bounded {
        override val comparedDateRange: ClosedRange<LocalDate>
            get() = dateRangeBefore(dateRange)
    }

    /** A calendar day, week or month before today's, compared with the one before it. */
    data class Calendar(
        override val size: PeriodSize,
        override val dateRange: ClosedRange<LocalDate>,
    ) : Bounded {
        override val comparedDateRange: ClosedRange<LocalDate>
            get() = when (size) {
                PeriodSize.DAY, PeriodSize.WEEK -> dateRangeBefore(dateRange)
                PeriodSize.MONTH -> monthOf(dateRange.start.minusMonths(1))
                PeriodSize.TOTAL -> error("All time isn't a calendar period")
            }
    }

    companion object {
        /**
         * The [size] period holding [anchor], with weeks from [firstDayOfWeek]: the one holding
         * [today] as [Recent], an earlier one as [Calendar].
         */
        fun of(size: PeriodSize, anchor: LocalDate, today: LocalDate, firstDayOfWeek: DayOfWeek) =
            when (size) {
                PeriodSize.DAY -> periodOf(size, anchor..anchor, today, numberOfRecentDays = 1)

                PeriodSize.WEEK -> {
                    val first = anchor.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
                    val last = first.plusWeeks(1).minusDays(1)
                    periodOf(size, first..last, today, numberOfRecentDays = 7)
                }

                PeriodSize.MONTH -> periodOf(size, monthOf(anchor), today, numberOfRecentDays = 30)

                PeriodSize.TOTAL -> AllTime
            }

        /** The [size] period [workout] counts in, by the local day it started on, as [of]. */
        fun of(size: PeriodSize, workout: Workout, today: LocalDate, firstDayOfWeek: DayOfWeek) =
            of(size, localDateOf(workout), today, firstDayOfWeek)

        private fun periodOf(
            size: PeriodSize,
            calendarDateRange: ClosedRange<LocalDate>,
            today: LocalDate,
            numberOfRecentDays: Long,
        ): Bounded = if (today in calendarDateRange) {
            Recent(size, today.minusDays(numberOfRecentDays - 1)..today)
        } else {
            Calendar(size, calendarDateRange)
        }

        /** As many days as [dateRange], right before them. */
        private fun dateRangeBefore(dateRange: ClosedRange<LocalDate>): ClosedRange<LocalDate> {
            val numberOfDays = ChronoUnit.DAYS.between(dateRange.start, dateRange.endInclusive) + 1
            return dateRange.start.minusDays(numberOfDays)..dateRange.start.minusDays(1)
        }

        private fun monthOf(date: LocalDate): ClosedRange<LocalDate> =
            date.withDayOfMonth(1)..date.with(TemporalAdjusters.lastDayOfMonth())
    }
}
