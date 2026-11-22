package dev.bashforgo.walkingpad.app.ui.statistics.metrics

import android.content.res.Resources
import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.statistics.Totals
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatDuration
import dev.bashforgo.walkingpad.app.ui.text.NumberStringId
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatDistance
import dev.bashforgo.walkingpad.app.ui.text.formatPace
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.UnitSystem
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

/**
 * Every metric of [consecutiveTotals], in [unitSystem], as [resources] format them, each with its
 * change from the previous totals, if any: a relative change for a count or sum, an absolute
 * change for a rate. A rate's value is its shown value, so two values shown alike get no change.
 * The Summary's are a period's totals against its compared range's; the workout screen's, one
 * workout's, with none.
 */
class TotalsMetrics(
    private val resources: Resources,
    private val consecutiveTotals: Consecutive<Totals>,
    unitSystem: UnitSystem,
) {
    private val unitDisplay = UnitDisplay.of(unitSystem)
    private val relative get() = ChangeKind.Relative(::formatPercent)

    val numberOfWorkouts: Metric = metric(
        R.string.summary_workouts,
        valueOf = { totals -> totals.numberOfWorkouts.toDouble() },
        formatter = ::formatCount,
        changeKind = relative,
    )

    val distance: Metric = metric(
        R.string.summary_distance,
        valueOf = { totals -> totals.distance.meters.toDouble() },
        formatter = { meters -> formatDistance(resources, Distance(meters.toUInt()), unitDisplay) },
        changeKind = relative,
    )

    val duration: Metric = metric(
        R.string.summary_duration,
        valueOf = { totals -> totals.duration.toDouble(DurationUnit.SECONDS) },
        formatter = ::formatSeconds,
        changeKind = relative,
    )

    val pausedDuration: Metric = metric(
        R.string.summary_paused_duration,
        valueOf = { totals -> totals.pausedDuration?.toDouble(DurationUnit.SECONDS) },
        formatter = ::formatSeconds,
        changeKind = relative,
    )

    val numberOfSteps: Metric = metric(
        R.string.summary_steps,
        valueOf = { totals -> totals.numberOfSteps.toDouble() },
        formatter = ::formatCount,
        changeKind = relative,
    )

    val stepLength: Metric = metric(
        R.string.summary_step_length,
        valueOf = { totals ->
            totals.stepLength
                ?.let(unitDisplay.unitSystem::stepLengthValueOf)
                ?.let(unitDisplay.stepLength::shownValueOf)
        },
        formatter = { stepLengthValue ->
            resources.getString(unitDisplay.stepLength.stringId, stepLengthValue)
        },
        changeKind = ChangeKind.Absolute,
    )

    val averageSpeed: Metric = metric(
        R.string.summary_average_speed,
        valueOf = { totals ->
            totals.averageSpeed
                ?.let(unitDisplay.unitSystem::speedValueOf)
                ?.let(unitDisplay.speed::shownValueOf)
        },
        formatter = { speedValue -> resources.getString(unitDisplay.speed.stringId, speedValue) },
        changeKind = ChangeKind.Absolute,
    )

    val pace: Metric = metric(
        R.string.summary_pace,
        valueOf = { totals ->
            totals.averageSpeed
                ?.let(unitDisplay.unitSystem::paceOf)
                ?.toDouble(DurationUnit.SECONDS)
                ?.let(unitDisplay.pace::shownValueOf)
        },
        formatter = { seconds -> formatPace(resources, seconds.seconds, unitDisplay) },
        changeKind = ChangeKind.Absolute,
    )

    val cadence: Metric = metric(
        R.string.summary_cadence,
        valueOf = { totals -> totals.cadence?.let(CADENCE_STRING_ID::shownValueOf) },
        formatter = { stepsPerMinute ->
            resources.getString(CADENCE_STRING_ID.stringId, stepsPerMinute)
        },
        changeKind = ChangeKind.Absolute,
    )

    val calories: Metric = metric(
        R.string.summary_calories,
        valueOf = { totals -> totals.calories.kcal },
        formatter = { kcal -> resources.getString(R.string.summary_kcal, kcal) },
        changeKind = relative,
    )

    /**
     * Every metric but [numberOfWorkouts], in rows of two columns, in the one order both screens
     * show: duration and paused, distance and speed, pace and steps, step length and cadence,
     * then calories.
     */
    val rows: List<List<Metric>> = listOf(
        listOf(duration, pausedDuration),
        listOf(distance, averageSpeed),
        listOf(pace, numberOfSteps),
        listOf(stepLength, cadence),
        listOf(calories),
    )

    /** Builds the metric [valueOf] takes from the totals; no value where it gives none. */
    private fun metric(
        @StringRes labelStringId: Int,
        valueOf: (Totals) -> Double?,
        formatter: (Double) -> String,
        changeKind: ChangeKind,
    ): Metric = Metric.of(
        labelStringId,
        consecutiveTotals.mapNotNull(valueOf),
        formatter,
        changeKind,
    )

    private fun formatCount(count: Double): String =
        resources.getString(R.string.summary_count, count.toLong())

    private fun formatSeconds(seconds: Double): String = formatDuration(resources, seconds.seconds)

    /** Formats [fraction] as a whole percentage. */
    private fun formatPercent(fraction: Double): String =
        resources.getString(R.string.summary_percent, (fraction * PERCENT).roundToInt())
}

private const val PERCENT = 100

private val CADENCE_STRING_ID =
    NumberStringId(R.string.summary_steps_per_minute, numberOfDecimals = 0)
