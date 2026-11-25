@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.ui.preview

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.history.CurrentBout
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
import dev.bashforgo.walkingpad.app.statistics.Amount
import dev.bashforgo.walkingpad.app.statistics.DailyTotals
import dev.bashforgo.walkingpad.app.statistics.Dial
import dev.bashforgo.walkingpad.app.statistics.HourBoundary
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.HourlyTotals
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkout
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkouts
import dev.bashforgo.walkingpad.app.statistics.SpeedProfile
import dev.bashforgo.walkingpad.app.statistics.SpeedTrace
import dev.bashforgo.walkingpad.app.statistics.WorkoutHourBoundaries
import dev.bashforgo.walkingpad.app.statistics.dialsOf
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
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout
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
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Made-up values for the previews, so they may use the test-only builders. */

internal val previewSpeed = Speed(3.5)

private val previewDuration = 23.minutes

internal val previewNormal = TreadmillView.Normal(
    previewSpeed,
    previewDuration,
    currentBout = CurrentBout(
        durationAtStart = 9.minutes,
        workoutDuration = previewDuration,
        workoutClock = null,
    ),
    distance = Distance(1340u),
    numberOfSteps = 2051u,
    calories = Energy(84.5),
    startStopButtonState = StartStopButtonState.Stop,
    canChangeSpeed = true,
    selectedSpeed = null,
    unitSystem = UnitSystem.METRIC,
    workoutClock = null,
    readoutLayout = ReadoutLayout.DEFAULT,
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
 * The first of [previewWorkouts] with its segments: 25 min at 3.6 km/h, a 3 min gap with no
 * speed, then 40 min at 4.9 km/h.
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

/** When [previewSegment]'s workout starts; above its users, as it must be set before them. */
private val PREVIEW_SEGMENTS_STARTED_AT = Instant.parse("2026-11-13T08:00:00Z")

/**
 * A workout with a span of 2 h 10 min, so its dial is scaled to one full turn: the start ramp,
 * speeds from 2.5 to 4.6 km/h, once past the default hourly ceiling, a 10 min pause and a 2 min
 * gap with no speed.
 */
internal val previewLongSegments: List<Segment> = listOf(
    previewSegment(SegmentKind.RUNNING, Speed(2.0), 0..2),
    previewSegment(SegmentKind.RUNNING, Speed(3.0), 2..20),
    previewSegment(SegmentKind.RUNNING, Speed(3.5), 20..45),
    previewSegment(SegmentKind.PAUSE, speed = null, 45..55),
    previewSegment(SegmentKind.RUNNING, Speed(4.0), 55..80),
    previewSegment(SegmentKind.RUNNING, Speed(4.6), 80..95),
    previewSegment(SegmentKind.GAP, speed = null, 95..97),
    previewSegment(SegmentKind.RUNNING, Speed(3.5), 97..120),
    previewSegment(SegmentKind.RUNNING, Speed(2.5), 120..130),
)

/** A workout with a span of 13 min: a 1 min start ramp, then 2.5 km/h. */
internal val previewShortSegments: List<Segment> = listOf(
    previewSegment(SegmentKind.RUNNING, Speed(2.0), 0..1),
    previewSegment(SegmentKind.RUNNING, Speed(2.5), 1..13),
)

/**
 * A workout with a span of 68 min: the start ramp, then 4.0 km/h, a 3 min pause, then its best bout
 * at 4.4 km/h with a 4 min gap walked through at that speed, then 4.8 km/h, a 4 min gap with no
 * speed, and 4.0 km/h again.
 */
private val previewSpeedTraceSegments: List<Segment> = listOf(
    previewSegment(SegmentKind.RUNNING, Speed(2.0), 0..2),
    previewSegment(SegmentKind.RUNNING, Speed(4.0), 2..27),
    previewSegment(SegmentKind.PAUSE, speed = null, 27..30),
    previewSegment(SegmentKind.RUNNING, Speed(4.4), 30..42),
    previewSegment(SegmentKind.GAP, Speed(4.4), 42..46),
    previewSegment(SegmentKind.RUNNING, Speed(4.8), 46..56),
    previewSegment(SegmentKind.GAP, speed = null, 56..60),
    previewSegment(SegmentKind.RUNNING, Speed(4.0), 60..68),
)

/**
 * The speed trace of [previewSpeedTraceSegments] at the default hourly ceilings, its best bout
 * the one from minute 30; the segments carry no counters to rank it by.
 */
val previewSpeedTrace: SpeedTrace = checkNotNull(
    SpeedTrace.of(
        SpeedProfile.of(previewSpeedTraceSegments),
        Bout(
            PREVIEW_SEGMENTS_STARTED_AT + 30.minutes,
            PREVIEW_SEGMENTS_STARTED_AT + 56.minutes,
            Counters.ZERO,
            durationAtStart = Duration.ZERO,
        ),
        HourlyCeilings.DEFAULT,
    ),
)

/** The speed trace of [previewLongSegments] at the default hourly ceilings, with no best bout. */
val previewLongSpeedTrace: SpeedTrace = checkNotNull(
    SpeedTrace.of(SpeedProfile.of(previewLongSegments), bestBout = null, HourlyCeilings.DEFAULT),
)

/** A local start for a speed trace, off a whole time label interval. */
val previewSpeedTraceLocalStart: LocalDateTime = LocalDateTime.parse("2026-11-13T09:23:40")

/** Returns the dial of a workout's [segments] at the default hourly ceilings. */
internal fun previewDialOf(segments: List<Segment>): Dial =
    Dial.of(SpeedProfile.of(segments), HourlyCeilings.DEFAULT)

/**
 * Returns a segment of [kind] at [speed] from the first of [minutes] after a made-up workout's
 * start to the last, with no counters, as a dial reads none.
 */
private fun previewSegment(kind: SegmentKind, speed: Speed?, minutes: IntRange) = Segment(
    kind,
    speed,
    PREVIEW_SEGMENTS_STARTED_AT + minutes.first.minutes,
    PREVIEW_SEGMENTS_STARTED_AT + minutes.last.minutes,
    Counters.ZERO,
)

/** The best bout of [previewSegmentedWorkout] by distance: the last 40 min. */
internal val previewBestBout: Bout =
    checkNotNull(previewSegmentedWorkout.bestBoutBy(Measure.Distance))

/**
 * [previewWorkouts] with their stored segments, none with a pause: the first's as
 * [previewSegmentedWorkout] has them, and the last one's two bouts, around a 5 min gap with no
 * speed.
 */
internal val previewSegmentedWorkouts: SegmentedWorkouts = run {
    val lastWorkout = previewWorkouts.last()
    val startedAt = lastWorkout.startedAt
    SegmentedWorkouts(
        previewWorkouts,
        segmentsByWorkoutId = mapOf(
            previewSegmentedWorkout.workout.id to previewSegmentedWorkout.segments.orEmpty(),
            lastWorkout.id to listOf(
                Segment(
                    SegmentKind.RUNNING,
                    Speed(4.1),
                    startedAt,
                    startedAt + 25.minutes,
                    Counters(25.minutes, Distance(1700u), 2650u),
                ),
                Segment(
                    SegmentKind.GAP,
                    speed = null,
                    startedAt + 25.minutes,
                    startedAt + 30.minutes,
                    Counters(5.minutes, Distance(320u), 530u),
                ),
                Segment(
                    SegmentKind.RUNNING,
                    Speed(4.2),
                    startedAt + 30.minutes,
                    startedAt + 60.minutes,
                    Counters(30.minutes, Distance(2100u), 3300u),
                ),
            ),
        ),
    )
}

/** The dials of [previewSegmentedWorkouts] by id, as the Workouts tab has them. */
internal val previewDials: Map<Long, Dial> =
    dialsOf(previewSegmentedWorkouts, HourlyCeilings.DEFAULT)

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
 * examples of [previewWorkouts]' newest week.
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
