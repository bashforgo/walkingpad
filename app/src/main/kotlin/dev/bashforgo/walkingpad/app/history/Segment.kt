package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.generic.consecutive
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
 * [counters]' change across it. A workout's segments, [segmentsOf], add up to its totals.
 * Distance comes in whole tens of meters, so one short segment's is coarse; their sums are exact.
 */
data class Segment(
    val kind: SegmentKind,
    val startedAt: Instant,
    val endedAt: Instant,
    val counters: Counters,
) {
    /** Its span, by the phone's clock; negative where the clock went back. */
    val span: Duration get() = endedAt - startedAt

    /**
     * Whether it's a short segment: running for less than [MINIMUM_RUNNING_SPAN]. Not one across a
     * jump back of the phone's clock: its negative span says nothing of how long the speed held.
     */
    val isShort: Boolean
        get() = kind is SegmentKind.Running && span in Duration.ZERO..<MINIMUM_RUNNING_SPAN

    /** Joins [next], the segment right after this one, into one segment of this one's kind. */
    operator fun plus(next: Segment): Segment =
        copy(endedAt = next.endedAt, counters = counters + next.counters)
}

/** What a [Segment] is: the belt running at one speed, a pause, or a gap. */
sealed interface SegmentKind {
    /** The belt running at [speed]. */
    data class Running(val speed: Speed) : SegmentKind

    /**
     * The time from where the duration counter last rose until it rises again, so no duration
     * counts in it. A stop's ramp-down, the countdown and the belt at 0 km/h after the countdown
     * are in it.
     */
    data object Pause : SegmentKind

    /**
     * No snapshot for more than [GAP_THRESHOLD] (a link drop, a killed service) while the
     * duration counter rose, or a rise with no snapshot showing the belt running. [speed] is the
     * one it was walked through at, when the counter rose by the whole span, less its 1 s
     * resolution, with the belt running at that speed on both sides; null when a pause may be in
     * it.
     */
    data class Gap(val speed: Speed?) : SegmentKind
}

/**
 * Folds [workout]'s segments from its [snapshots], in the order they came in: from its start at
 * zero counters to its end, [Workout.lastCountedAt], at its totals, which the first snapshot at
 * them shows. What follows the last count (idle statuses, the cooldown) is outside the workout:
 * the snapshots from the first at its totals on. A row a synced record extended past its
 * snapshots has none at its totals: it ends in a gap, and may end before its last snapshots,
 * the ones seen live after the old last count, which are left out too.
 */
fun segmentsOf(workout: Workout, snapshots: List<Snapshot>): List<Segment> {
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
     * The segment between the ends. Over [GAP_THRESHOLD] apart, of [kindOverGapThreshold]. Else,
     * where the duration counter rose, running at [start]'s speed, or [end]'s when [start] isn't
     * running, a gap with neither; where it didn't, as [start] shows the belt, or [end] at the
     * workout's start.
     */
    val segment: Segment
        get() {
            val isAtWorkoutStart = start.snapshot == null
            val kind = when {
                span > GAP_THRESHOLD -> kindOverGapThreshold

                counters.hasDuration -> (start.runningSpeed ?: end.runningSpeed)
                    ?.let(SegmentKind::Running)
                    ?: SegmentKind.Gap(speed = null)

                isAtWorkoutStart -> end.runningSpeed?.let(SegmentKind::Running) ?: SegmentKind.Pause

                else -> start.runningSpeed?.let(SegmentKind::Running) ?: SegmentKind.Pause
            }
            return Segment(kind, start.at, end.at, counters)
        }

    /**
     * The kind of the segment between ends over [GAP_THRESHOLD] apart: a pause if the duration
     * counter didn't rise; a gap walked through at one speed if it rose by the whole span, less
     * [DURATION_COUNTER_RESOLUTION], with the belt running at that speed on both sides; else a
     * gap with no speed.
     */
    private val kindOverGapThreshold: SegmentKind
        get() = if (counters.hasDuration) {
            val isWalkedThrough = counters.duration >= span - DURATION_COUNTER_RESOLUTION
            val speed = start.runningSpeed?.takeIf { speed -> speed == end.runningSpeed }
            SegmentKind.Gap(speed?.takeIf { isWalkedThrough })
        } else {
            SegmentKind.Pause
        }
}

/**
 * Makes every segment of [chunk] a pause if one of them is; only a chunk where the duration
 * counter didn't rise holds one. A pause starts where the counter last rose, so the running
 * segments after that rise, a stop's ramp-down, are in it. Without a pause, a chunk stays as it
 * is: the counter counts whole seconds, so it may not rise between running snapshots under a
 * second or so apart.
 */
private fun pausedIfHoldsPause(chunk: List<Segment>): List<Segment> {
    val hasPause = chunk.any { segment -> segment.kind == SegmentKind.Pause }
    return if (hasPause) chunk.map { segment -> segment.copy(kind = SegmentKind.Pause) } else chunk
}

/** Joins [segments] in a row of one kind into one. */
private fun joined(segments: List<Segment>): List<Segment> =
    segments.chunkedBy(Segment::kind).map { chunk -> chunk.reduce(Segment::plus) }

/**
 * Joins each chunk of short [segments] in a row into the running segment after it, else the one
 * before it, else into one running segment at the speed held longest in the chunk. [segments]
 * come joined by kind, so a speed held across two segments in a row isn't short.
 */
private fun withShortSegmentsJoined(segments: List<Segment>): List<Segment> {
    val chunks = segments.chunkedBy(Segment::isShort)
    val segmentsWithJoinedKinds = chunks.flatMapIndexed { index, chunk ->
        if (chunk.first().isShort) {
            val shortChunk = ShortChunk(
                chunk,
                previous = chunks.getOrNull(index - 1)?.last(),
                next = chunks.getOrNull(index + 1)?.first(),
            )
            val joinedKind = shortChunk.joinedKind
            chunk.map { segment -> segment.copy(kind = joinedKind) }
        } else {
            chunk
        }
    }
    return joined(segmentsWithJoinedKinds)
}

/** Running at 0 km/h: the belt state is running right after a countdown, before the belt moves. */
private val RUNNING_AT_ZERO_SPEED = SegmentKind.Running(Speed(0.0))

/**
 * A chunk of short [segments], with the segments right before and after it, [previous] and
 * [next], none at the workout's start or end.
 */
private data class ShortChunk(
    val segments: List<Segment>,
    val previous: Segment?,
    val next: Segment?,
) {
    /**
     * The kind the chunk joins: [next]'s if running, else [previous]'s if running, else
     * [kindHeldLongest].
     */
    val joinedKind: SegmentKind
        get() = next?.kind?.takeIf { kind -> kind is SegmentKind.Running }
            ?: previous?.kind?.takeIf { kind -> kind is SegmentKind.Running }
            ?: kindHeldLongest

    /**
     * Running at the speed held longest in the chunk, preferring one above
     * [RUNNING_AT_ZERO_SPEED].
     */
    private val kindHeldLongest: SegmentKind
        get() {
            val spansByKind = segments.groupBy(Segment::kind)
                .mapValues { (_, segmentsOfKind) -> spanOf(segmentsOfKind) }
            val movingSpansByKind = spansByKind.filterKeys { kind -> kind != RUNNING_AT_ZERO_SPEED }
            return movingSpansByKind.ifEmpty { spansByKind }.maxBy { (_, span) -> span }.key
        }
}

/** The total span of [segments], by the phone's clock. */
private fun spanOf(segments: List<Segment>): Duration =
    segments.fold(Duration.ZERO) { span, segment -> span + segment.span }

/**
 * Splits this into chunks, items in a row with the same [key], in order: a chunk starts at each
 * item whose key isn't the one before it, the first after none.
 */
private fun <T, K : Any> List<T>.chunkedBy(key: (T) -> K): List<List<T>> {
    val chunkStarts = map(key).consecutive().withIndex()
        .filter { (_, keys) -> keys.previous != keys.current }
        .map { (index, _) -> index }
    return (chunkStarts + size).zipWithNext(this::subList)
}
