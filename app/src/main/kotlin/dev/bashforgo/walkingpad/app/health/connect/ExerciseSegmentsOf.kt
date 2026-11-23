package dev.bashforgo.walkingpad.app.health.connect

import androidx.health.connect.client.records.ExerciseSegment
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import java.time.Instant as JavaInstant
import kotlin.time.Instant
import kotlin.time.toJavaInstant

/**
 * Returns [segments] as the session's exercise segments: a segment with a speed (running, or a gap
 * walked through) as `EXERCISE_SEGMENT_TYPE_WALKING`, a pause as `EXERCISE_SEGMENT_TYPE_PAUSE`, a
 * gap with no speed as none, as what happened in it is unknown. Health Connect refuses an
 * exercise segment that doesn't end after its start, leaves the [sessionRange] or overlaps
 * another, as a segment can where the phone's clock went back: such a segment is left out.
 */
fun exerciseSegmentsOf(
    segments: List<Segment>,
    sessionRange: ClosedRange<Instant>,
): List<ExerciseSegment> = segments
    .filter { segment ->
        val hasPositiveSpan = segment.span.isPositive()
        val isInSession = segment.startedAt in sessionRange && segment.endedAt in sessionRange
        hasPositiveSpan && isInSession
    }
    .mapNotNull { segment ->
        exerciseSegmentTypeOf(segment)?.let { segmentType ->
            ExerciseSegment(
                segment.startedAt.toJavaInstant(),
                segment.endedAt.toJavaInstant(),
                segmentType,
            )
        }
    }
    .fold(emptyList<ExerciseSegment>()) { kept, exerciseSegment ->
        val previousEndTime = kept.lastOrNull()?.endTime ?: JavaInstant.MIN
        if (exerciseSegment.startTime >= previousEndTime) kept + exerciseSegment else kept
    }

/** Returns [segment]'s exercise segment type, if it gets one. */
private fun exerciseSegmentTypeOf(segment: Segment): Int? = when {
    segment.kind == SegmentKind.PAUSE -> ExerciseSegment.EXERCISE_SEGMENT_TYPE_PAUSE
    segment.hasSpeed -> ExerciseSegment.EXERCISE_SEGMENT_TYPE_WALKING
    else -> null
}
