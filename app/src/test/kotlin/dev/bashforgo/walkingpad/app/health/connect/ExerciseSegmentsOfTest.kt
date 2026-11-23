package dev.bashforgo.walkingpad.app.health.connect

import androidx.health.connect.client.records.ExerciseSegment
import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.toJavaInstant

class ExerciseSegmentsOfTest {
    private val start = Instant.parse("2026-11-09T08:00:00Z")
    private val sessionRange = start..start + 10.minutes

    @Test
    fun `makes a segment with a speed a walking exercise segment and a pause a pause one`() {
        val segments = listOf(
            segment(SegmentKind.RUNNING, Speed(3.0), start, start + 1.minutes),
            segment(SegmentKind.PAUSE, speed = null, start + 1.minutes, start + 2.minutes),
            segment(SegmentKind.GAP, Speed(3.0), start + 2.minutes, start + 3.minutes),
            segment(SegmentKind.GAP, speed = null, start + 3.minutes, start + 4.minutes),
        )

        val exerciseSegments = exerciseSegmentsOf(segments, sessionRange)

        assertEquals(
            listOf(
                exerciseSegmentOf(start, start + 1.minutes, WALKING_TYPE),
                exerciseSegmentOf(start + 1.minutes, start + 2.minutes, PAUSE_TYPE),
                exerciseSegmentOf(start + 2.minutes, start + 3.minutes, WALKING_TYPE),
            ),
            exerciseSegments,
        )
    }

    @Test
    fun `leaves out a segment of no positive length`() {
        val segments = listOf(
            pause(start, start + 1.minutes),
            pause(start + 2.minutes, start + 2.minutes),
            pause(start + 3.minutes, start + 3.minutes - 274.milliseconds),
        )

        val exerciseSegments = exerciseSegmentsOf(segments, sessionRange)

        assertEquals(
            listOf(exerciseSegmentOf(start, start + 1.minutes, PAUSE_TYPE)),
            exerciseSegments,
        )
    }

    @Test
    fun `leaves out a segment outside the session or over the one before it`() {
        val segments = listOf(
            pause(start - 1.minutes, start + 1.minutes),
            pause(start + 2.minutes, start + 4.minutes),
            pause(start + 3.minutes, start + 5.minutes),
            pause(start + 9.minutes, start + 11.minutes),
        )

        val exerciseSegments = exerciseSegmentsOf(segments, sessionRange)

        assertEquals(
            listOf(exerciseSegmentOf(start + 2.minutes, start + 4.minutes, PAUSE_TYPE)),
            exerciseSegments,
        )
    }

    private fun pause(startedAt: Instant, endedAt: Instant): Segment =
        segment(SegmentKind.PAUSE, speed = null, startedAt, endedAt)

    private fun segment(
        kind: SegmentKind,
        speed: Speed?,
        startedAt: Instant,
        endedAt: Instant,
    ): Segment = Segment(kind, speed, startedAt, endedAt, Counters.ZERO)

    private fun exerciseSegmentOf(
        startedAt: Instant,
        endedAt: Instant,
        segmentType: Int,
    ): ExerciseSegment =
        ExerciseSegment(startedAt.toJavaInstant(), endedAt.toJavaInstant(), segmentType)

    private companion object {
        const val WALKING_TYPE = ExerciseSegment.EXERCISE_SEGMENT_TYPE_WALKING
        const val PAUSE_TYPE = ExerciseSegment.EXERCISE_SEGMENT_TYPE_PAUSE
    }
}
