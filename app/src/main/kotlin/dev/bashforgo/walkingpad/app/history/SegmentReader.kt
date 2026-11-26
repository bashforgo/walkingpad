package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Segment as SegmentRow

/**
 * Reads every workout's stored segments, in order, by its id, in one query across workouts. A
 * workout without stored segments isn't in it.
 */
fun readStoredSegments(queries: HistoryQueries): Map<Long, List<Segment>> =
    queries.segments().executeAsList().groupBy(SegmentRow::workoutId, Segment::fromRow)

/**
 * Reads the stored segments of the workout [workoutId] alone, in order, in a map of that one id,
 * as [readStoredSegments] has them: empty without any.
 */
fun readStoredSegments(queries: HistoryQueries, workoutId: Long): Map<Long, List<Segment>> =
    queries.segmentsOf(workoutId).executeAsList().groupBy(SegmentRow::workoutId, Segment::fromRow)
