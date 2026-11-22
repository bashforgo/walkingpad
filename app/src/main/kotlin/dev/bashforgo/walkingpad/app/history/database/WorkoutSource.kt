package dev.bashforgo.walkingpad.app.history.database

/** Where a stored workout came from: the `workout` table's `source` column. */
enum class WorkoutSource {
    /** Followed live, from its statuses. */
    LIVE,

    /** A workout the treadmill stored while the link was down: totals only. */
    RECORD,
}
