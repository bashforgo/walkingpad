@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.ui

import dev.bashforgo.walkingpad.app.history.Workout
import dev.bashforgo.walkingpad.app.history.WorkoutSource
import dev.bashforgo.walkingpad.app.statistics.HourlyMinutes
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.TreadmillDump
import dev.bashforgo.walkingpad.app.ui.settings.AdvancedSettingsUiState
import dev.bashforgo.walkingpad.app.ui.settings.SettingsUiState
import dev.bashforgo.walkingpad.app.ui.settings.SpeedSetting
import dev.bashforgo.walkingpad.app.ui.statistics.SummaryDisplay
import dev.bashforgo.walkingpad.app.ui.treadmill.TreadmillView
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import dev.bashforgo.walkingpad.lib.model.Energy
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Handrail
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.model.UnitSystem as TreadmillUnitSystem
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.limitsOf
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.walkingVoltage
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Made-up values for the previews, so they may use the test-only builders. */

internal val previewStatus = Status(
    beltState = BeltState.RUNNING,
    speed = speedOf(3.5),
    mode = Mode.MANUAL,
    duration = 23.minutes,
    distance = TreadmillDistance(134u),
    numberOfSteps = 2051u,
    errorCode = ErrorCode.NONE,
    remoteKey = RemoteKey.NONE,
)

/** [previewStatus]'s speed, as the app shows it. */
internal val previewSpeed = Speed.fromTreadmillSpeed(previewStatus.speed)

internal val previewNormal = TreadmillView.Normal(
    previewStatus,
    calories = Energy(84.5),
    startStopButtonState = StartStopButtonState.Stop,
    canChangeSpeed = true,
    selectedSpeed = null,
    unitSystem = UnitSystem.METRIC,
    workoutClock = null,
)

internal val previewSettings = SettingsUiState(
    isLive = true,
    isDeviceInfoNeeded = false,
    mode = Mode.AUTO,
    phase = Phase.Ready,
    handrail = Handrail.DOWN,
    panel = setOf(PanelReadout.DURATION, PanelReadout.DISTANCE, PanelReadout.SPEED),
    startupSpeed = SpeedSetting(speedOf(4.0), limitsOf(speedOf(0.5), speedOf(6.0))),
    maxWalkingSpeed = SpeedSetting(speedOf(6.0), limitsOf(speedOf(4.0), speedOf(6.0))),
    maxSpeed = SpeedSetting(speedOf(12.0), limitsOf(speedOf(4.0), speedOf(12.0))),
    sensitivity = Sensitivity.MEDIUM,
    isChildLockOn = false,
    unitSystem = TreadmillUnitSystem.METRIC,
)

internal val previewAdvancedSettings = AdvancedSettingsUiState(
    isLive = true,
    phase = Phase.Ready,
    isNoLoadStopOn = true,
    dump = TreadmillDump(
        deviceInfo = null,
        propertyValues = propertyValuesOf(Property.VOLTAGE to walkingVoltage),
        legacyParameters = null,
    ),
)

/** The day [previewWorkouts] see as today. */
internal val previewToday: LocalDate = LocalDate.parse("2026-11-13")

/** The Summary in metric, with the default statistics settings, weeks from Monday. */
internal val previewSummaryDisplay =
    SummaryDisplay(UnitSystem.METRIC, StatisticsSettingsState(), DayOfWeek.MONDAY)

/**
 * Four workouts over three days, newest first: a live one, a synced one, a short one, and one the
 * week before.
 */
internal val previewWorkouts = listOf(
    previewWorkout(
        source = WorkoutSource.LIVE,
        startedAt = Instant.parse("2026-11-13T12:27:00Z"),
        duration = 68.minutes,
        distance = Distance(4990u),
        numberOfSteps = 6812u,
    ),
    previewWorkout(
        source = WorkoutSource.RECORD,
        startedAt = Instant.parse("2026-11-12T19:56:00Z"),
        duration = 35.minutes,
        distance = Distance(1440u),
        numberOfSteps = 2210u,
    ),
    previewWorkout(
        source = WorkoutSource.LIVE,
        startedAt = Instant.parse("2026-11-12T17:07:00Z"),
        duration = 13.minutes,
        distance = Distance(430u),
        numberOfSteps = 702u,
    ),
    previewWorkout(
        source = WorkoutSource.LIVE,
        startedAt = Instant.parse("2026-11-05T10:38:00Z"),
        duration = 60.minutes,
        distance = Distance(4120u),
        numberOfSteps = 6480u,
    ),
)

/** The live [previewWorkouts]' minutes by the hour the belt ran them in. */
internal val previewHourlyMinutes = HourlyMinutes.of(
    mapOf(10 to 22.minutes, 11 to 38.minutes, 12 to 33.minutes, 13 to 35.minutes, 17 to 13.minutes),
)

private fun previewWorkout(
    source: WorkoutSource,
    startedAt: Instant,
    duration: Duration,
    distance: Distance,
    numberOfSteps: UInt,
) = Workout(
    id = 0,
    clientRecordId = Uuid.random(),
    source = source,
    startedAt = startedAt,
    zoneOffset = ZoneOffset.UTC,
    lastCountedAt = startedAt + duration,
    duration = duration,
    distance = distance,
    numberOfSteps = numberOfSteps,
    calories = null,
    recordId = null,
    isEnded = true,
    clientRecordVersion = 0,
    writtenClientRecordVersion = null,
)
