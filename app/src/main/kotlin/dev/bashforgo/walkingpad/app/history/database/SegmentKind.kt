package dev.bashforgo.walkingpad.app.history.database

/**
 * What a segment is: the belt running, a pause, or a gap; its speed is the segment's own. Stored
 * by name in the `segment` table's `kind` column: renaming an entry needs a migration, the table's
 * CHECK included.
 */
enum class SegmentKind {
    /** The belt running, at the segment's speed. */
    RUNNING,

    /**
     * The time from where the duration counter last rose until it rises again, so no duration
     * counts in it. A stop's ramp-down, the countdown and the belt at 0 km/h after the countdown
     * are in it. No speed.
     */
    PAUSE,

    /**
     * No snapshot for more than the gap threshold, 15 s (a link drop, a killed service), while the
     * duration counter rose, or a rise with no snapshot showing the belt running. Its speed is the
     * one it was walked through at, when the counter rose by the whole span, less the duration
     * counter's 1 s resolution, with the belt running at that speed on both sides; none when a
     * pause may be in it.
     */
    GAP,
}
