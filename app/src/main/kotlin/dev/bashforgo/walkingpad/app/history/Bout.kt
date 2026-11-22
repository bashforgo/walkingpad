package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.generic.chunkedBy
import kotlin.time.Instant

/**
 * Segments with a speed in a row, from [startedAt] to [endedAt] by the phone's clock, with the
 * [counters]' change across them, at whichever speeds.
 */
data class Bout(val startedAt: Instant, val endedAt: Instant, val counters: Counters)

/** The bouts of [segments], a workout's, in order: each broken by a segment with no speed. */
fun boutsOf(segments: List<Segment>): List<Bout> = segments
    .chunkedBy { segment -> segment.kind.hasSpeed }
    .filter { chunk -> chunk.first().kind.hasSpeed }
    .map { chunk ->
        Bout(
            chunk.first().startedAt,
            chunk.last().endedAt,
            chunk.map(Segment::counters).reduce(Counters::plus),
        )
    }
