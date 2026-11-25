package dev.bashforgo.walkingpad.app.statistics.settings

import androidx.datastore.core.Serializer
import dev.bashforgo.walkingpad.app.generic.JsonFileSerializer
import dev.bashforgo.walkingpad.app.statistics.DailyTotals
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.Measure
import kotlin.time.Duration
import kotlinx.serialization.Serializable

/**
 * The statistics' settings: the measure of each chart that takes one, the non-default hourly
 * ceilings and the daily ceiling. A measure is stored by its serial name: renaming one, or
 * removing a field, drops what was set.
 */
@Serializable
data class StatisticsSettingsState(
    val dayHeaderMeasure: Measure = Measure.Distance,
    val bestWorkoutMeasure: Measure = Measure.Distance,
    val workoutLengthMeasure: Measure = Measure.Duration,
    /** The daily totals' and the hourly totals'. */
    val shadedChartMeasure: Measure = Measure.Distance,
    val hourlyCeilings: HourlyCeilings = HourlyCeilings.DEFAULT,
    /** The daily ceiling, in hours of each measure's hourly ceiling: [Measure.dailyCeilingOf]. */
    val dailyCeilingHours: Duration = DailyTotals.DEFAULT_DAILY_CEILING_HOURS,
)

/** [StatisticsSettingsState] as JSON. */
object StatisticsSettingsStateSerializer :
    Serializer<StatisticsSettingsState> by JsonFileSerializer(
        StatisticsSettingsState.serializer(),
        StatisticsSettingsState(),
        "statistics settings",
    )
