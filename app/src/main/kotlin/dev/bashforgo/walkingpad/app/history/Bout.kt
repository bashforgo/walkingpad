package dev.bashforgo.walkingpad.app.history

import kotlin.time.Instant

/**
 * Segments with a speed in a row, from [startedAt] to [endedAt] by the phone's clock, with the
 * [counters]' change across them, at whichever speeds.
 */
data class Bout(val startedAt: Instant, val endedAt: Instant, val counters: Counters)

/** Returns the bouts of [segments], a workout's, in order ([boutItemsOf]). */
fun boutsOf(segments: List<Segment>): List<Bout> =
    boutItemsOf(segments, Segment::hasSpeed).map { segmentsOfBout ->
        Bout(
            segmentsOfBout.first().startedAt,
            segmentsOfBout.last().endedAt,
            segmentsOfBout.map(Segment::counters).reduce(Counters::plus),
        )
    }
