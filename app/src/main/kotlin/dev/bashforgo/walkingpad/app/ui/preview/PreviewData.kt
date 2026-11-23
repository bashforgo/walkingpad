@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.ui.preview

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
import dev.bashforgo.walkingpad.app.statistics.Amount
import dev.bashforgo.walkingpad.app.statistics.DailyTotals
import dev.bashforgo.walkingpad.app.statistics.HourBoundary
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.HourlyTotals
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkout
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkouts
import dev.bashforgo.walkingpad.app.statistics.WorkoutHourBoundaries
import dev.bashforgo.walkingpad.app.statistics.hourBoundariesOf
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.statistics.workoutDays
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.TreadmillDump
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.ui.settings.SettingsUiState
import dev.bashforgo.walkingpad.app.ui.settings.SpeedSetting
import dev.bashforgo.walkingpad.app.ui.settings.advanced.AdvancedSettingsUiState
import dev.bashforgo.walkingpad.app.ui.statistics.settings.StatisticsSettingsExamples
import dev.bashforgo.walkingpad.app.ui.statistics.settings.StatisticsSettingsUiState
import dev.bashforgo.walkingpad.app.ui.statistics.summary.PeriodHourBoundaries
import dev.bashforgo.walkingpad.app.ui.statistics.summary.SummaryDisplay
import dev.bashforgo.walkingpad.app.ui.statistics.summary.summaryUiState
import dev.bashforgo.walkingpad.app.ui.treadmill.TreadmillView
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.limitsOf
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.runningVoltage
import dev.bashforgo.walkingpad.lib.testing.speedOf
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Made-up values for the previews, so they may use the test-only builders. */

internal val previewSpeed = Speed(3.5)

internal val previewNormal = TreadmillView.Normal(
    previewSpeed,
    duration = 23.minutes,
    distance = Distance(1340u),
    numberOfSteps = 2051u,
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
    panel = setOf(PanelReadout.DURATION, PanelReadout.DISTANCE, PanelReadout.SPEED),
    startupSpeed = SpeedSetting(speedOf(4.0), limitsOf(speedOf(0.5), speedOf(6.0))),
    maximumWalkingSpeed = SpeedSetting(speedOf(6.0), limitsOf(speedOf(4.0), speedOf(6.0))),
    maximumSpeed = SpeedSetting(speedOf(12.0), limitsOf(speedOf(4.0), speedOf(12.0))),
    sensitivity = Sensitivity.MEDIUM,
    isChildLockOn = false,
    unitSystem = UnitSystem.METRIC,
)

internal val previewAdvancedSettings = AdvancedSettingsUiState(
    isLive = true,
    phase = Phase.Ready,
    isNoLoadStopOn = true,
    dump = TreadmillDump(
        deviceInfo = null,
        propertyValues = propertyValuesOf(Property.VOLTAGE to runningVoltage),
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

/**
 * The first of [previewWorkouts] with its segments: 25 min at 3.6 km/h, a 3 min link drop, then
 * 40 min at 4.9 km/h.
 */
internal val previewSegmentedWorkout: SegmentedWorkout = run {
    val workout = previewWorkouts.first()
    val startedAt = workout.startedAt
    SegmentedWorkout(
        workout,
        listOf(
            Segment(
                SegmentKind.RUNNING,
                Speed(3.6),
                startedAt,
                startedAt + 25.minutes,
                Counters(25.minutes, Distance(1500u), 2500u),
            ),
            Segment(
                SegmentKind.GAP,
                speed = null,
                startedAt + 25.minutes,
                startedAt + 28.minutes,
                Counters(3.minutes, Distance(200u), 300u),
            ),
            Segment(
                SegmentKind.RUNNING,
                Speed(4.9),
                startedAt + 28.minutes,
                startedAt + 68.minutes,
                Counters(40.minutes, Distance(3290u), 4012u),
            ),
        ),
    )
}

/** The best bout of [previewSegmentedWorkout] by distance: the last 40 min. */
internal val previewBestBout: Bout =
    checkNotNull(previewSegmentedWorkout.bestBoutBy(Measure.Distance))

/**
 * [previewWorkouts] with their segments, none with a pause: the first's two bouts as
 * [previewSegmentedWorkout] has them, and the last one's two, around a 5 min link drop.
 */
internal val previewSegmentedWorkouts: SegmentedWorkouts = run {
    val lastWorkout = previewWorkouts.last()
    val startedAt = lastWorkout.startedAt
    SegmentedWorkouts(
        previewWorkouts,
        pausedDurations = emptyMap(),
        bouts = mapOf(
            previewSegmentedWorkout.workout.id to previewSegmentedWorkout.bouts.orEmpty(),
            lastWorkout.id to listOf(
                Bout(
                    startedAt,
                    startedAt + 25.minutes,
                    Counters(25.minutes, Distance(1700u), 2650u),
                ),
                Bout(
                    startedAt + 30.minutes,
                    startedAt + 60.minutes,
                    Counters(30.minutes, Distance(2100u), 3300u),
                ),
            ),
        ),
        openSegmentedWorkout = null,
    )
}

/**
 * The live [previewWorkouts] with their hour boundaries, none with a snapshot before it: a workout
 * across one counts in its last hour.
 */
internal val previewWorkoutHourBoundaries = previewWorkouts
    .filter { workout -> workout.source == WorkoutSource.LIVE }
    .map { workout ->
        val hourBoundaries = hourBoundariesOf(workout).map { at -> HourBoundary(at, null) }
        WorkoutHourBoundaries(workout, hourBoundaries)
    }

/** [previewWorkoutHourBoundaries]' distances by local hour. */
internal val previewHourlyTotals =
    HourlyTotals.of(previewWorkoutHourBoundaries, Measure.Distance, HourlyCeilings.DEFAULT)

/** [previewWorkouts]' distances by local day in the [periodSize] period of [previewToday]. */
internal fun previewDailyTotalsOf(periodSize: PeriodSize): DailyTotals {
    val dailyCeiling = Measure.Distance.dailyCeilingOf(
        HourlyCeilings.DEFAULT,
        DailyTotals.DEFAULT_DAILY_CEILING_HOURS,
    )
    val dailyTotals = DailyTotals.of(
        previewWorkouts,
        Period.of(periodSize, previewToday, previewToday, DayOfWeek.MONDAY),
        previewToday,
        DayOfWeek.MONDAY,
        Amount(Measure.Distance, dailyCeiling),
    )
    return checkNotNull(dailyTotals) { "A day has no daily totals" }
}

/**
 * The statistics settings at their defaults, but steps for workout length, in metric, with the
 * examples of [previewWorkouts]' latest week.
 */
internal val previewStatisticsSettingsUiState: StatisticsSettingsUiState = run {
    val statisticsSettingsState = StatisticsSettingsState(workoutLengthMeasure = Measure.Steps)
    val period = Period.of(PeriodSize.WEEK, previewToday, previewToday, DayOfWeek.MONDAY)
    val summaryUiState = summaryUiState(
        previewSegmentedWorkouts,
        period,
        previewToday,
        previewSummaryDisplay.copy(statisticsSettingsState = statisticsSettingsState),
        PeriodHourBoundaries(period, previewWorkoutHourBoundaries),
    )
    StatisticsSettingsUiState(
        statisticsSettingsState,
        UnitSystem.METRIC,
        previewToday,
        StatisticsSettingsExamples(workoutDays(previewWorkouts).first(), summaryUiState),
    )
}

/** An ended workout row, its id its start's epoch second, so each preview workout has its own. */
private fun previewWorkout(
    source: WorkoutSource,
    startedAt: Instant,
    duration: Duration,
    distance: Distance,
    numberOfSteps: UInt,
) = Workout(
    id = startedAt.epochSeconds,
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
    segmentVersion = null,
    healthConnectExportVersion = null,
)
