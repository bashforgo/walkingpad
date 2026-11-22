package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Workout
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import kotlin.time.Duration.Companion.hours

/**
 * The day total, its [values], of [dailyCeiling]'s measure on each workout day of [dateRange],
 * synced workouts too: the days of a week, a month or all time, as [layout] has them, weeks from
 * [firstDayOfWeek]. Shaded against [dailyCeiling], so a shade means the same amount in every
 * period. With the [streaks] the period shows.
 */
data class DailyTotals(
    val layout: Layout,
    val dateRange: ClosedRange<LocalDate>,
    val firstDayOfWeek: DayOfWeek,
    val values: Map<LocalDate, Long>,
    val dailyCeiling: Amount,
    val streaks: PeriodStreaks?,
) {
    /** The days of [dateRange], in order. */
    val dates: List<LocalDate>
        get() = dateRange.start.datesUntil(dateRange.endInclusive.plusDays(1)).toList()

    /** The workout days of [dateRange]. */
    val numberOfWorkoutDays: Int get() = values.size

    /** The days of the week, from [firstDayOfWeek]. */
    val daysOfWeek: List<DayOfWeek>
        get() = List(NUMBER_OF_DAYS_PER_WEEK) { day -> firstDayOfWeek.plus(day.toLong()) }

    /**
     * The weeks [dateRange] touches, in order, each its days from [firstDayOfWeek]: a date, or null
     * outside [dateRange].
     */
    val weeks: List<List<LocalDate?>>
        get() {
            val firstWeekStart =
                dateRange.start.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
            return generateSequence(firstWeekStart) { weekStart -> weekStart.plusWeeks(1) }
                .takeWhile { weekStart -> weekStart <= dateRange.endInclusive }
                .map { weekStart ->
                    List(NUMBER_OF_DAYS_PER_WEEK) { day ->
                        weekStart.plusDays(day.toLong()).takeIf { date -> date in dateRange }
                    }
                }.toList()
        }

    /**
     * The first days of every [MONTHS_BETWEEN_LABELS]th month counting back from [dateRange]'s
     * last, inside [dateRange], at most [NUMBER_OF_LABELED_MONTHS], each by the index of its week
     * in [weeks]: where all time's month labels go, its weeks holding all four.
     */
    val labeledMonthStartsByWeek: Map<Int, LocalDate>
        get() {
            val lastMonth = YearMonth.from(dateRange.endInclusive)
            val allWeeks = weeks
            return List(NUMBER_OF_LABELED_MONTHS) { index ->
                lastMonth.minusMonths(index * MONTHS_BETWEEN_LABELS).atDay(1)
            }.filter { monthStart -> monthStart in dateRange }
                .associateBy { monthStart -> allWeeks.indexOfFirst { week -> monthStart in week } }
        }

    /**
     * [date]'s cell, [height] tall: its day total against [dailyCeiling], as [LevelCell.of] has it.
     */
    fun cellOf(date: LocalDate, height: Float = 1f): LevelCell =
        LevelCell.of(valueOf(date).toDouble(), dailyCeiling.value, height)

    /**
     * [dates]' cells, in order: each one's level as [cellOf] has it, its height against the busiest
     * day's in the period, as [LevelCell.heightOf] has it; all 0 high with no workout day.
     */
    val cells: List<LevelCell>
        get() {
            val busiestValue = values.values.maxOrNull()
            return dates.map { date ->
                cellOf(date, LevelCell.heightOf(valueOf(date), busiestValue))
            }
        }

    /** [date]'s day total; 0 for a day without a workout. */
    private fun valueOf(date: LocalDate): Long = values[date] ?: 0L

    /** How the days are laid out, by the period they're of. */
    enum class Layout {
        /** The days in date order: a calendar week, or the last 7 days. */
        WEEK,

        /** The days by week, from the first day of the week. */
        MONTH,

        /** The latest weeks, each its days from the first day of the week. */
        ALL_TIME,
    }

    companion object {
        /** Two full hours: the longest a workout runs before the treadmill's cooldown. */
        val DEFAULT_DAILY_CEILING_HOURS = 2.hours

        private val NUMBER_OF_DAYS_PER_WEEK = DayOfWeek.entries.size
        private const val NUMBER_OF_LABELED_MONTHS = 4
        private const val MONTHS_BETWEEN_LABELS = 3L

        /** How many weeks all time shows, up to today's. */
        private const val NUMBER_OF_WEEKS_IN_ALL_TIME = 53L

        /**
         * The day totals of [dailyCeiling]'s measure, against it, over the workout days of
         * [workouts] in [period], with the streaks [period] shows on [today]. Null for a day, which
         * has no daily totals: they mean nothing there. All time's days are the latest
         * [NUMBER_OF_WEEKS_IN_ALL_TIME] weeks up to [today], from [firstDayOfWeek].
         */
        fun of(
            workouts: List<Workout>,
            period: Period,
            today: LocalDate,
            firstDayOfWeek: DayOfWeek,
            dailyCeiling: Amount,
        ): DailyTotals? {
            val layout = when (period.size) {
                PeriodSize.DAY -> return null
                PeriodSize.WEEK -> Layout.WEEK
                PeriodSize.MONTH -> Layout.MONTH
                PeriodSize.TOTAL -> Layout.ALL_TIME
            }
            val measure = dailyCeiling.measure
            val dateRange = when (period) {
                Period.AllTime -> {
                    val weekStart = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
                    weekStart.minusWeeks(NUMBER_OF_WEEKS_IN_ALL_TIME - 1)..today
                }

                is Period.Bounded -> period.dateRange
            }
            val values = workoutDays(workouts)
                .filter { workoutDay -> workoutDay.date in dateRange }
                .associate { workoutDay -> workoutDay.date to workoutDay.totalOf(measure).value }
            return DailyTotals(
                layout,
                dateRange,
                firstDayOfWeek,
                values,
                dailyCeiling,
                PeriodStreaks.of(streaksOf(workouts), period, today),
            )
        }
    }
}
