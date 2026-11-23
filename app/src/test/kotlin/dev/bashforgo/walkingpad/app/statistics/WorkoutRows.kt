package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
import dev.bashforgo.walkingpad.app.units.Distance
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** An ended live workout row with only what the statistics read set. */
internal fun workoutRow(
    startedAt: Instant,
    zoneOffset: ZoneOffset = ZoneOffset.UTC,
    duration: Duration = 30.minutes,
    distance: Distance = Distance(2000u),
    numberOfSteps: UInt = 3000u,
) = Workout(
    id = 0,
    clientRecordId = Uuid.random(),
    source = WorkoutSource.LIVE,
    startedAt = startedAt,
    zoneOffset = zoneOffset,
    lastCountedAt = startedAt + duration,
    duration = duration,
    distance = distance,
    numberOfSteps = numberOfSteps,
    calories = null,
    recordId = null,
    isEnded = true,
    clientRecordVersion = 0,
    writtenClientRecordVersion = null,
    segmentVersion = null,
    healthConnectExportVersion = null,
)
