package dev.bashforgo.walkingpad.app.history

import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Segments with a speed in a row, from [startedAt] to [endedAt] by the phone's clock, with the
 * [counters]' change across them, at whichever speeds. [durationAtStart] is the workout's duration
 * counter where it started.
 */
data class Bout(
    val startedAt: Instant,
    val endedAt: Instant,
    val counters: Counters,
    val durationAtStart: Duration,
)

/**
 * Returns the bouts of [segments], a workout's, in order ([boutItemsOf]), each with the duration
 * counter where it started: the running total of the segments' durations up to it.
 */
fun boutsOf(segments: List<Segment>): List<Bout> {
    val durationsAtStart = segments.runningFold(Duration.ZERO) { duration, segment ->
        duration + segment.counters.duration
    }
    val countedSegments = segments.zip(durationsAtStart, ::CountedSegment)
    return boutItemsOf(countedSegments) { countedSegment -> countedSegment.segment.hasSpeed }
        .map { countedSegmentsOfBout ->
            val segmentsOfBout = countedSegmentsOfBout.map(CountedSegment::segment)
            Bout(
                segmentsOfBout.first().startedAt,
                segmentsOfBout.last().endedAt,
                segmentsOfBout.map(Segment::counters).reduce(Counters::plus),
                countedSegmentsOfBout.first().durationAtStart,
            )
        }
}

/** A workout's [segment], with the workout's duration counter where it started. */
private data class CountedSegment(val segment: Segment, val durationAtStart: Duration)
