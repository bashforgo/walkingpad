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
import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
import kotlin.time.toJavaInstant

/**
 * [workout] as Health Connect records: its session, its steps, distance and calories over the
 * session, and the speed of its [snapshots]. Each record's clientRecordId is the row's, with a
 * suffix but for the session's, so writing them again replaces them. Records Health Connect would
 * refuse are left out: none until the duration counter has risen, no steps before the first, no
 * calories while unknown, no speed without a snapshot inside the session.
 */
internal fun healthConnectRecords(workout: Workout, snapshots: List<Snapshot>): List<Record> {
    if (workout.lastCountedAt <= workout.startedAt) return emptyList()
    val startTime = workout.startedAt.toJavaInstant()
    val endTime = workout.lastCountedAt.toJavaInstant()
    val zoneOffset = workout.zoneOffset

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

    /** Health Connect refuses a sample outside its record; its end is exclusive, to be safe. */
    val session = workout.startedAt..<workout.lastCountedAt
    val speedSamples = snapshots
        .filter { snapshot -> snapshot.at in session }
        .map { snapshot ->
            SpeedRecord.Sample(
                snapshot.at.toJavaInstant(),
                Velocity.kilometersPerHour(snapshot.speed.kmh),
            )
        }
    return listOfNotNull<Record>(
        ExerciseSessionRecord(
            startTime = startTime,
            startZoneOffset = zoneOffset,
            endTime = endTime,
            endZoneOffset = zoneOffset,
            metadata = metadata(""),
            exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_WALKING,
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
        speedSamples.takeIf(List<SpeedRecord.Sample>::isNotEmpty)?.let { samples ->
            SpeedRecord(startTime, zoneOffset, endTime, zoneOffset, samples, metadata("-speed"))
        },
    )
}

private val TREADMILL = Device(type = Device.TYPE_FITNESS_MACHINE)
