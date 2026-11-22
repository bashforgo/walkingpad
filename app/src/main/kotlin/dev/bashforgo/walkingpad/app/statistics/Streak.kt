package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.generic.consecutive
import dev.bashforgo.walkingpad.app.history.database.Workout
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Consecutive workout days, [dateRange], both ends included. */
data class Streak(val dateRange: ClosedRange<LocalDate>) {
    val numberOfDays: Int
        get() = ChronoUnit.DAYS.between(dateRange.start, dateRange.endInclusive).toInt() + 1

    /** Whether a workout on [today] still extends it: it ends today or yesterday. */
    fun isCurrentOn(today: LocalDate): Boolean = dateRange.endInclusive >= today.minusDays(1)
}

/**
 * The streaks of [workouts]' workout days, oldest first: each starts on a workout day that doesn't
 * follow the one before it, and ends on the workout day before the next start, or on the last.
 */
fun streaksOf(workouts: List<Workout>): List<Streak> {
    val dates = workoutDays(workouts).map(WorkoutDay::date).sorted()
    val streakStarts =
        dates.consecutive().filter { days -> days.previous?.plusDays(1) != days.current }
    val startDates = streakStarts.map(Consecutive<LocalDate>::current)
    val earlierEndDates = streakStarts.drop(1).mapNotNull(Consecutive<LocalDate>::previous)
    val endDates = earlierEndDates + listOfNotNull(dates.lastOrNull())
    return startDates.zip(endDates) { start, end -> Streak(start..end) }
}

/**
 * The streaks a period shows: the [longest] overlapping it, whole, also past the period's edges;
 * and where the period holds today, the [current] one, which may be the longest.
 */
data class PeriodStreaks(val longest: Streak, val current: Streak?) {
    companion object {
        /**
         * Of [streaks], oldest first, the longest overlapping [period], the most recent on a tie,
         * and the one current on [today] where [period] holds it; null with none overlapping.
         */
        fun of(streaks: List<Streak>, period: Period, today: LocalDate): PeriodStreaks? {
            val longest = streaks
                .filter { streak -> period.overlaps(streak.dateRange) }
                .maxWithOrNull(
                    compareBy(Streak::numberOfDays).thenBy { streak -> streak.dateRange.start },
                ) ?: return null
            val current = streaks.lastOrNull()?.takeIf { streak ->
                today in period && streak.isCurrentOn(today)
            }
            return PeriodStreaks(longest, current)
        }
    }
}
