package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.generic.chunkedBy
import dev.bashforgo.walkingpad.app.history.database.Segment as SegmentRow
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout as WorkoutRow
import dev.bashforgo.walkingpad.app.treadmill.Workout
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.BeltState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The least span of a speed held: a speed held for less is one a ramp passes through, or jitter.
 * In the workouts seen, the start ramp's last speed held up to ~9 s, and few speeds held 10 s or
 * more.
 */
private val MINIMUM_RUNNING_SPAN = 10.seconds

/**
 * A part of a workout of one [kind], from [startedAt] to [endedAt] by the phone's clock, with the
 * [speed] held throughout, if one was, and the [counters]' change across it: running has a speed,
 * a pause none, a gap one if it was walked through at one. A workout's segments, [segmentsOf], add
 * up to its totals. Distance comes in whole tens of meters, so one short segment's is coarse;
 * their sums are exact.
 */
data class Segment(
    val kind: SegmentKind,
    val speed: Speed?,
    val startedAt: Instant,
    val endedAt: Instant,
    val counters: Counters,
) {
    init {
        val isRunning = kind == SegmentKind.RUNNING
        require(kind == SegmentKind.GAP || isRunning == hasSpeed) {
            "A running segment has a speed, a pause none: $kind at $speed"
        }
    }

    /** Whether it has a [speed]: else it breaks a bout. */
    val hasSpeed: Boolean get() = speed != null

    /** Its span, by the phone's clock; negative where the clock went back. */
    val span: Duration get() = endedAt - startedAt

    /**
     * Whether it's a short segment: running for less than [MINIMUM_RUNNING_SPAN]. Not one across a
     * jump back of the phone's clock: its negative span says nothing of how long the speed held.
     */
    val isShort: Boolean
        get() = kind == SegmentKind.RUNNING && span in Duration.ZERO..<MINIMUM_RUNNING_SPAN

    /**
     * Joins [next], the segment right after this one, into one segment of this one's kind and
     * speed.
     */
    operator fun plus(next: Segment): Segment =
        copy(endedAt = next.endedAt, counters = counters + next.counters)

    companion object {
        /** Returns [row], a stored segment, as a segment. */
        fun fromRow(row: SegmentRow): Segment = Segment(
            row.kind,
            row.speed,
            row.startedAt,
            row.endedAt,
            Counters(row.duration, row.distance, row.numberOfSteps),
        )
    }
}

/**
 * Folds the segments of the workout row [workout] from its [snapshots], as [segmentsOf] does for
 * the treadmill's `Workout`, which the stored open workout keeps in memory.
 */
fun segmentsOf(workout: WorkoutRow, snapshots: List<Snapshot>): List<Segment> =
    segmentsOf(Workout.fromRow(workout), snapshots)

/**
 * Folds [workout]'s segments from its [snapshots], in the order they came in: from its start at
 * zero counters to its end, [Workout.lastCountedAt], at its totals, which the first snapshot at
 * them shows. What follows the last count (idle statuses, the cooldown) is outside the workout:
 * the snapshots from the first at its totals on. A live workout a synced record extended past its
 * snapshots has none at its totals: it ends in a gap, and may end before its last snapshots,
 * the ones the live workout stored after the old last count, which are left out too. Empty for a
 * workout without snapshots, as a record workout's is.
 */
fun segmentsOf(workout: Workout, snapshots: List<Snapshot>): List<Segment> {
    if (snapshots.isEmpty()) return emptyList()
    val snapshotAtTotals = snapshots.firstOrNull { snapshot ->
        snapshot.duration >= workout.duration
    }
    val start = Point(workout.startedAt, Counters.ZERO, snapshot = null)
    val end = Point(workout.lastCountedAt, Counters.fromWorkout(workout), snapshotAtTotals)
    val snapshotsBeforeTotals = snapshots.takeWhile { snapshot ->
        snapshot.duration < workout.duration
    }
    val snapshotsBeforeLastCount = if (snapshotAtTotals == null) {
        snapshotsBeforeTotals.dropLastWhile { snapshot -> snapshot.at > workout.lastCountedAt }
    } else {
        snapshotsBeforeTotals
    }
    val points = listOf(start) + snapshotsBeforeLastCount.map(Point::fromSnapshot) + end
    val segments = points.zipWithNext(::SegmentEnds)
        .map(SegmentEnds::segment)
        .chunkedBy { segment -> segment.counters.hasDuration }
        .flatMap(::pausedIfHoldsPause)
    return withShortSegmentsJoined(joined(segments))
}

/**
 * Where a workout stood [at]: its [counters], and the [snapshot] showing the belt then; null at
 * the workout's start, which no snapshot shows, and at an end no snapshot reached.
 */
private data class Point(val at: Instant, val counters: Counters, val snapshot: Snapshot?) {
    /** The belt's speed if [snapshot] shows it running, else null. */
    val runningSpeed: Speed?
        get() = snapshot?.takeIf { snapshot -> snapshot.beltState == BeltState.RUNNING }?.speed

    companion object {
        fun fromSnapshot(snapshot: Snapshot): Point =
            Point(snapshot.at, Counters.fromSnapshot(snapshot), snapshot)
    }
}

/**
 * The span past which two points have a gap between them. The periodic snapshot comes with the
 * first status after 10 s, up to ~10.75 s after the last.
 */
private val GAP_THRESHOLD = 15.seconds

/**
 * The duration counter's resolution: it counts whole seconds, so it may rise by up to this less
 * than the phone's clock.
 */
private val DURATION_COUNTER_RESOLUTION = 1.seconds

/** Two points in a row, [start] and [end], the ends of a segment. */
private data class SegmentEnds(val start: Point, val end: Point) {
    /** The counters' change from [start] to [end]. */
    private val counters: Counters = end.counters - start.counters

    /** The span from [start] to [end], by the phone's clock. */
    private val span: Duration = end.at - start.at

    /**
     * The segment between the ends. Over [GAP_THRESHOLD] apart, [segmentOverGapThreshold]. Else,
     * where the duration counter rose, running at [start]'s speed, or [end]'s when [start] isn't
     * running, a gap with neither; where it didn't, as [start] shows the belt, or [end] at the
     * workout's start.
     */
    val segment: Segment
        get() {
            val isAtWorkoutStart = start.snapshot == null
            return when {
                span > GAP_THRESHOLD -> segmentOverGapThreshold

                counters.hasDuration ->
                    (start.runningSpeed ?: end.runningSpeed)?.let(::running) ?: gap(speed = null)

                isAtWorkoutStart -> end.runningSpeed?.let(::running) ?: pause

                else -> start.runningSpeed?.let(::running) ?: pause
            }
        }

    /**
     * The segment between ends over [GAP_THRESHOLD] apart: a pause if the duration counter didn't
     * rise; a gap walked through at one speed if it rose by the whole span, less
     * [DURATION_COUNTER_RESOLUTION], with the belt running at that speed on both sides; else a
     * gap with no speed.
     */
    private val segmentOverGapThreshold: Segment
        get() = if (counters.hasDuration) {
            val isWalkedThrough = counters.duration >= span - DURATION_COUNTER_RESOLUTION
            val speed = start.runningSpeed?.takeIf { speed -> speed == end.runningSpeed }
            gap(speed?.takeIf { isWalkedThrough })
        } else {
            pause
        }

    private fun running(speed: Speed): Segment = segmentOf(SegmentKind.RUNNING, speed)

    private fun gap(speed: Speed?): Segment = segmentOf(SegmentKind.GAP, speed)

    private val pause: Segment get() = segmentOf(SegmentKind.PAUSE, speed = null)

    private fun segmentOf(kind: SegmentKind, speed: Speed?): Segment =
        Segment(kind, speed, start.at, end.at, counters)
}

/**
 * Makes every segment of [chunk] a pause if one of them is; only a chunk where the duration
 * counter didn't rise holds one. A pause starts where the counter last rose, so the running
 * segments after that rise, a stop's ramp-down, are in it. Without a pause, a chunk stays as it
 * is: the counter counts whole seconds, so it may not rise between running snapshots under a
 * second or so apart.
 */
private fun pausedIfHoldsPause(chunk: List<Segment>): List<Segment> {
    val hasPause = chunk.any { segment -> segment.kind == SegmentKind.PAUSE }
    return if (hasPause) chunk.map(::pausedSegmentOf) else chunk
}

private fun pausedSegmentOf(segment: Segment): Segment =
    segment.copy(kind = SegmentKind.PAUSE, speed = null)

/**
 * What segments in a row join by: one [kind] at one [speed], so running at two speeds stays two
 * segments.
 */
private data class JoinKey(val kind: SegmentKind, val speed: Speed?)

/** Joins [segments] in a row of one join key into one. */
private fun joined(segments: List<Segment>): List<Segment> = segments
    .chunkedBy { segment -> JoinKey(segment.kind, segment.speed) }
    .map { chunk -> chunk.reduce(Segment::plus) }

/**
 * Joins each chunk of short [segments] in a row into the running segment after it, else the one
 * before it, else into one running segment at the speed held longest in the chunk. [segments]
 * come joined, so a speed held across two segments in a row isn't short.
 */
private fun withShortSegmentsJoined(segments: List<Segment>): List<Segment> {
    val chunks = segments.chunkedBy(Segment::isShort)
    val segmentsWithJoinedSpeeds = chunks.flatMapIndexed { index, chunk ->
        if (chunk.first().isShort) {
            val shortChunk = ShortChunk(
                chunk,
                previous = chunks.getOrNull(index - 1)?.last(),
                next = chunks.getOrNull(index + 1)?.first(),
            )
            val joinedSpeed = shortChunk.joinedSpeed
            chunk.map { segment -> segment.copy(speed = joinedSpeed) }
        } else {
            chunk
        }
    }
    return joined(segmentsWithJoinedSpeeds)
}

/** The speed a running status shows right after a countdown, before the belt moves. */
private val ZERO_SPEED = Speed(0.0)

/**
 * A chunk of short [segments], all running, with the segments right before and after it,
 * [previous] and [next], none at the workout's start or end.
 */
private data class ShortChunk(
    val segments: List<Segment>,
    val previous: Segment?,
    val next: Segment?,
) {
    /**
     * The speed of the running segment the chunk joins: [next]'s if running, else [previous]'s if
     * running, else [speedHeldLongest].
     */
    val joinedSpeed: Speed
        get() = next?.takeIf { segment -> segment.kind == SegmentKind.RUNNING }?.speed
            ?: previous?.takeIf { segment -> segment.kind == SegmentKind.RUNNING }?.speed
            ?: speedHeldLongest

    /** The speed held longest in the chunk, preferring one above [ZERO_SPEED]. */
    private val speedHeldLongest: Speed
        get() {
            val spansBySpeed = segments.groupBy { segment -> checkNotNull(segment.speed) }
                .mapValues { (_, segmentsAtSpeed) -> spanOf(segmentsAtSpeed) }
            val spansBySpeedAboveZero = spansBySpeed.filterKeys { speed -> speed != ZERO_SPEED }
            return spansBySpeedAboveZero.ifEmpty { spansBySpeed }.maxBy { (_, span) -> span }.key
        }
}
