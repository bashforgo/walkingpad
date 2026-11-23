package dev.bashforgo.walkingpad.app.health.connect

import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import dev.bashforgo.walkingpad.app.history.counters
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.history.snapshot
import dev.bashforgo.walkingpad.app.history.workoutFixture
import dev.bashforgo.walkingpad.app.history.workoutFixture24
import dev.bashforgo.walkingpad.app.history.workoutFixture6
import dev.bashforgo.walkingpad.lib.model.BeltState.RUNNING
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.toJavaInstant

class HealthConnectRecordsTest {
    @Test
    fun `makes a workout's segments the session's exercise segments`() {
        val workoutFixture = workoutFixture6
        val records = healthConnectRecords(workoutFixture.workout, workoutFixture.snapshots)

        val session = records.filterIsInstance<ExerciseSessionRecord>().single()
        val expected = workoutFixture.segments.map { segment ->
            val segmentType = if (segment.kind == SegmentKind.PAUSE) PAUSE_TYPE else WALKING_TYPE
            ExerciseSegment(
                segment.startedAt.toJavaInstant(),
                segment.endedAt.toJavaInstant(),
                segmentType,
            )
        }
        assertEquals(2, expected.count { segment -> segment.segmentType == PAUSE_TYPE })
        assertEquals(expected, session.segments)
    }

    @Test
    fun `makes a speed record for each segment with a snapshot but the pauses`() {
        val workoutFixture = workoutFixture24
        val workout = workoutFixture.workout
        val records = healthConnectRecords(workout, workoutFixture.snapshots)

        val segments = workoutFixture.segments.filter { segment ->
            segment.kind != SegmentKind.PAUSE && workoutFixture.snapshots.any { snapshot ->
                snapshot.at in segment.startedAt..<segment.endedAt
            }
        }
        val speedRecords = records.filterIsInstance<SpeedRecord>()
        assertEquals(
            segments.map { segment -> segment.startedAt.toJavaInstant() },
            speedRecords.map(SpeedRecord::startTime),
        )
        assertEquals(
            segments.map { segment -> segment.endedAt.toJavaInstant() },
            speedRecords.map(SpeedRecord::endTime),
        )
        assertEquals(
            listOf("-speed", "-speed-2", "-speed-3", "-speed-4", "-speed-5", "-speed-6", "-speed-7")
                .map { suffix -> "${workout.clientRecordId}$suffix" },
            speedRecords.map { record -> record.metadata.clientRecordId },
        )
    }

    @Test
    fun `makes a gap's speed record with only the snapshot at its start`() {
        val workoutFixture = workoutFixture24
        val records = healthConnectRecords(workoutFixture.workout, workoutFixture.snapshots)

        val gap = workoutFixture.segments.single { segment -> segment.kind == SegmentKind.GAP }
        val gapRecord = records.filterIsInstance<SpeedRecord>().single { record ->
            record.startTime == gap.startedAt.toJavaInstant()
        }
        assertEquals(
            listOf(gap.startedAt.toJavaInstant()),
            gapRecord.samples.map(SpeedRecord.Sample::time),
        )
    }

    /**
     * The phone's clock went back 22 s at 10:00:20, so the first segment, running at 3.0 km/h,
     * ends after the workout's last count, at 10:00:12.
     */
    @Test
    fun `cuts a speed record to the session where the phone's clock went back`() {
        val startedAt = Instant.parse("2026-11-09T10:00:00Z")
        val lastCountedAt = startedAt + 12.seconds
        val workoutFixture = workoutFixture(
            name = "the clock went back",
            startedAt = startedAt,
            lastCountedAt = lastCountedAt,
            totals = counters(42, 40, 63),
            snapshots = listOf(
                snapshot(startedAt + 10.seconds, RUNNING, 30, counters(10, 10, 15)),
                snapshot(startedAt + 20.seconds, RUNNING, 35, counters(20, 20, 30)),
                snapshot(startedAt - 2.seconds, RUNNING, 35, counters(30, 30, 45)),
                snapshot(startedAt + 8.seconds, RUNNING, 35, counters(40, 40, 60)),
            ),
        )

        val records = healthConnectRecords(workoutFixture.workout, workoutFixture.snapshots)

        val speedRecord = records.filterIsInstance<SpeedRecord>().single()
        assertEquals(lastCountedAt.toJavaInstant(), speedRecord.endTime)
        assertEquals(
            listOf(startedAt + 10.seconds, startedAt + 8.seconds).map(Instant::toJavaInstant),
            speedRecord.samples.map(SpeedRecord.Sample::time),
        )
    }

    private companion object {
        const val PAUSE_TYPE = ExerciseSegment.EXERCISE_SEGMENT_TYPE_PAUSE
        const val WALKING_TYPE = ExerciseSegment.EXERCISE_SEGMENT_TYPE_WALKING
    }
}
