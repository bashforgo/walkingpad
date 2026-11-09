package dev.bashforgo.walkingpad.app.history

/** Where a stored workout came from. */
enum class WorkoutSource {
    /** Followed live, from its statuses. */
    LIVE,

    /** A workout the treadmill stored while the app wasn't connected: totals only. */
    RECORD,
}
