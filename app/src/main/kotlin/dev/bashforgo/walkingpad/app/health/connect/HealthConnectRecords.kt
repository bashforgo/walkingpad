package dev.bashforgo.walkingpad.app.health.connect

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Length
import androidx.health.connect.client.units.Velocity
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
import dev.bashforgo.walkingpad.app.history.segmentsOf
import java.time.ZoneOffset
import kotlin.time.Instant
import kotlin.time.toJavaInstant

/**
 * The Health Connect export version: the version of what [healthConnectRecords] makes of a
 * workout, stored with each workout written as its `healthConnectExportVersion`. A change to the
 * export, the segment fold's included, raises it, so every workout is written to Health Connect
 * again at the next process start ([markOutdatedHealthConnectExports]).
 */
const val HEALTH_CONNECT_EXPORT_VERSION = 1L

/**
 * Returns [workout] as Health Connect records: its session with its exercise segments, its steps,
 * distance and calories over the session, and the speed of its [snapshots], one speed record for
 * each segment with a snapshot but the pauses. Its segments are folded from [snapshots]. Each
 * record's clientRecordId is the row's, with a suffix but for the session's, so writing them
 * again replaces them. Records Health Connect would refuse are left out: none until the duration
 * counter has risen, no steps before the first, no calories while unknown, no speed record
 * without a snapshot inside it.
 */
fun healthConnectRecords(workout: Workout, snapshots: List<Snapshot>): List<Record> {
    if (workout.lastCountedAt <= workout.startedAt) return emptyList()
    val startTime = workout.startedAt.toJavaInstant()
    val endTime = workout.lastCountedAt.toJavaInstant()
    val zoneOffset = workout.zoneOffset
    val segments = segmentsOf(workout, snapshots)
    val sessionRange = workout.startedAt..workout.lastCountedAt

    fun metadata(suffix: String): Metadata {
        val clientRecordId = "${workout.clientRecordId}$suffix"
        val clientRecordVersion = workout.clientRecordVersion
        return when (workout.source) {
            WorkoutSource.LIVE ->
                Metadata.activelyRecorded(TREADMILL, clientRecordId, clientRecordVersion)

            WorkoutSource.RECORD ->
                Metadata.autoRecorded(TREADMILL, clientRecordId, clientRecordVersion)
        }
    }

    return listOfNotNull<Record>(
        ExerciseSessionRecord(
            startTime = startTime,
            startZoneOffset = zoneOffset,
            endTime = endTime,
            endZoneOffset = zoneOffset,
            metadata = metadata(""),
            exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_WALKING,
            segments = exerciseSegmentsOf(segments, sessionRange),
        ),
        workout.numberOfSteps.takeIf { numberOfSteps -> numberOfSteps > 0u }?.let { numberOfSteps ->
            StepsRecord(
                startTime,
                zoneOffset,
                endTime,
                zoneOffset,
                numberOfSteps.toLong(),
                metadata("-steps"),
            )
        },
        DistanceRecord(
            startTime,
            zoneOffset,
            endTime,
            zoneOffset,
            Length.meters(workout.distance.meters.toDouble()),
            metadata("-distance"),
        ),
        workout.calories?.let { calories ->
            ActiveCaloriesBurnedRecord(
                startTime,
                zoneOffset,
                endTime,
                zoneOffset,
                Energy.kilocalories(calories.kcal),
                metadata("-calories"),
            )
        },
    ) + speedRecordsOf(segments, snapshots, sessionRange, zoneOffset, ::metadata)
}

/**
 * Returns the speed records of [snapshots], one for each of the [segments] but the pauses,
 * holding the snapshots from the segment's start to its end, exclusive, so a snapshot where two
 * segments meet goes to the later one, whose speed it shows; a segment with no snapshot gets
 * none. A gap holds only the snapshot at its start, so Health Connect draws no line across it.
 * Each is cut to the [sessionRange]: where the phone's clock went back, a segment can reach past
 * the session's end, maybe into the future, which Health Connect refuses. Each gets the
 * [metadata] of its suffix, by its position among them: a workout's segments with a snapshot
 * only ever grow in number as it goes on. shortcut: a write with fewer speed records than the
 * last leaves the extra ones in Health Connect (after a fold change, or a workout ending within
 * seconds of the phone's clock going back); delete them by id once that's seen.
 */
private fun speedRecordsOf(
    segments: List<Segment>,
    snapshots: List<Snapshot>,
    sessionRange: ClosedRange<Instant>,
    zoneOffset: ZoneOffset,
    metadata: (suffix: String) -> Metadata,
): List<SpeedRecord> = segments
    .filter { segment -> segment.kind != SegmentKind.PAUSE }
    .map { segment ->
        val startedAt = maxOf(segment.startedAt, sessionRange.start)
        val endedAt = minOf(segment.endedAt, sessionRange.endInclusive)
        startedAt..<endedAt
    }
    .filterNot(OpenEndRange<Instant>::isEmpty)
    .associateWith { range -> snapshots.filter { snapshot -> snapshot.at in range } }
    .filterValues(List<Snapshot>::isNotEmpty)
    .entries
    .mapIndexed { index, (range, rangeSnapshots) ->
        SpeedRecord(
            range.start.toJavaInstant(),
            zoneOffset,
            range.endExclusive.toJavaInstant(),
            zoneOffset,
            rangeSnapshots.map(::speedSampleOf),
            metadata(speedSuffixOf(index)),
        )
    }

private fun speedSampleOf(snapshot: Snapshot): SpeedRecord.Sample =
    SpeedRecord.Sample(snapshot.at.toJavaInstant(), Velocity.kilometersPerHour(snapshot.speed.kmh))

/**
 * Returns the clientRecordId suffix of the speed record at [index]: `-speed`, then `-speed-2`,
 * `-speed-3`, …, so writing a workout again replaces each in place.
 */
private fun speedSuffixOf(index: Int): String = if (index == 0) "-speed" else "-speed-${index + 1}"

private val TREADMILL = Device(type = Device.TYPE_FITNESS_MACHINE)
