package dev.bashforgo.walkingpad.app.statistics

import java.time.LocalDate

/** How much the Summary shows at a time, around its anchor day. */
enum class PeriodSize {
    DAY,
    WEEK,
    MONTH,
    TOTAL,
    ;

    /** The size one of its days opens to, around that day; none for a day. */
    val smaller: PeriodSize?
        get() = when (this) {
            DAY -> null
            WEEK -> DAY
            MONTH -> WEEK
            TOTAL -> MONTH
        }

    /**
     * [anchor] at the same place in the period before: the day before, the same day of the week,
     * or the same day of the month, clipped to that month's length. All time has no other period.
     */
    fun anchorBefore(anchor: LocalDate): LocalDate = when (this) {
        DAY -> anchor.minusDays(1)
        WEEK -> anchor.minusWeeks(1)
        MONTH -> anchor.minusMonths(1)
        TOTAL -> anchor
    }

    /** [anchor] at the same place in the period after, as [anchorBefore], never past [today]. */
    fun anchorAfter(anchor: LocalDate, today: LocalDate): LocalDate = when (this) {
        DAY -> anchor.plusDays(1)
        WEEK -> anchor.plusWeeks(1)
        MONTH -> anchor.plusMonths(1)
        TOTAL -> anchor
    }.coerceAtMost(today)
}
