package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.Bouts
import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Reads every workout's paused duration from its stored segments, by its id: its pause segments'
 * spans, by the phone's clock. A workout with no pause segment isn't in it.
 */
fun readPausedDurations(queries: HistoryQueries): Map<Long, Duration> =
    queries.pausedDurations().executeAsList().associate { row ->
        row.workoutId to row.pausedDurationMilliseconds.milliseconds
    }

/**
 * Reads every workout's bouts from its stored segments, in order, by its id: [boutsOf], in one
 * query across workouts. A workout without a bout isn't in it.
 */
fun readBouts(queries: HistoryQueries): Map<Long, List<Bout>> =
    queries.bouts().executeAsList().groupBy(Bouts::workoutId, ::boutOf)

/** [row], one of the query's, as a [Bout]. Its sums are never null: a bout has a segment. */
private fun boutOf(row: Bouts) = Bout(
    row.startedAt,
    row.endedAt,
    Counters(
        checkNotNull(row.duration),
        checkNotNull(row.distance),
        checkNotNull(row.numberOfSteps),
    ),
)
