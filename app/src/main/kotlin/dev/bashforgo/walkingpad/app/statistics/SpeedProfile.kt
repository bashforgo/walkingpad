package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.generic.consecutive
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.boutItemsOf
import kotlin.time.Duration

/**
 * A workout's speed over its span, what its charts of speed over time draw: its
 * [placedSegments], in order, each placed by the span from the workout's start.
 */
@ConsistentCopyVisibility
data class SpeedProfile private constructor(val placedSegments: List<PlacedSegment>) {
    /** Its span: where its last placed segment ends, zero without one. */
    val span: Duration get() = placedSegments.lastOrNull()?.endedAfter ?: Duration.ZERO

    /** The placed segments of each of its bouts, in order ([boutItemsOf]). */
    val boutSegments: List<List<PlacedSegment>>
        get() = boutItemsOf(placedSegments) { placedSegment -> placedSegment.segment.hasSpeed }

    companion object {
        /**
         * Returns the speed profile of a workout's [segments], in order, each placed right after
         * the one before it. A segment across a jump back of the phone's clock takes no span, so
         * the placed segments only ever move forward.
         */
        fun of(segments: List<Segment>): SpeedProfile {
            val spansToEnds = segments
                .map { segment -> segment.span.coerceAtLeast(Duration.ZERO) }
                .runningReduce(Duration::plus)
            return SpeedProfile(
                segments.zip(spansToEnds.consecutive()) { segment, ends ->
                    PlacedSegment(segment, ends.previous ?: Duration.ZERO, ends.current)
                },
            )
        }
    }
}

/**
 * A [segment] placed on its workout's speed profile: it starts [startedAfter] after the workout's
 * start and ends [endedAfter] after it, both spans.
 */
data class PlacedSegment(
    val segment: Segment,
    val startedAfter: Duration,
    val endedAfter: Duration,
)
