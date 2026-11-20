package dev.bashforgo.walkingpad.app.statistics.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.startup.Initializer
import dev.bashforgo.walkingpad.app.statistics.Measure
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow

/**
 * The statistics' settings, process-wide, as only the statistics read them. Started at process
 * start by [StatisticsSettingsInitializer].
 */
object StatisticsSettings {
    /** Set once by [start], at process start. */
    private lateinit var dataStore: DataStore<StatisticsSettingsState>

    /** The stored settings, then each change; the defaults until one is set. */
    val states: Flow<StatisticsSettingsState> get() = dataStore.data

    suspend fun setDayHeaderMeasure(measure: Measure) {
        dataStore.updateData { statisticsSettingsState ->
            statisticsSettingsState.copy(dayHeaderMeasure = measure)
        }
    }

    suspend fun setBestWorkoutMeasure(measure: Measure) {
        dataStore.updateData { statisticsSettingsState ->
            statisticsSettingsState.copy(bestWorkoutMeasure = measure)
        }
    }

    suspend fun setWorkoutLengthMeasure(measure: Measure) {
        dataStore.updateData { statisticsSettingsState ->
            statisticsSettingsState.copy(workoutLengthMeasure = measure)
        }
    }

    suspend fun setShadedChartMeasure(measure: Measure) {
        dataStore.updateData { statisticsSettingsState ->
            statisticsSettingsState.copy(shadedChartMeasure = measure)
        }
    }

    /**
     * Sets the hourly distance ceiling, in [meters]; null, or the default itself, for the
     * default.
     */
    suspend fun setDistanceHourlyCeiling(meters: Long?) {
        dataStore.updateData { statisticsSettingsState ->
            val hourlyCeilings = statisticsSettingsState.hourlyCeilings.withMeters(meters)
            statisticsSettingsState.copy(hourlyCeilings = hourlyCeilings)
        }
    }

    /**
     * Sets the hourly steps ceiling, [numberOfSteps]; null, or the default itself, for the
     * default.
     */
    suspend fun setStepsHourlyCeiling(numberOfSteps: Long?) {
        dataStore.updateData { statisticsSettingsState ->
            val hourlyCeilings =
                statisticsSettingsState.hourlyCeilings.withNumberOfSteps(numberOfSteps)
            statisticsSettingsState.copy(hourlyCeilings = hourlyCeilings)
        }
    }

    /** Sets the daily ceiling, in [dailyCeilingHours] of each measure's hourly ceiling. */
    suspend fun setDailyCeilingHours(dailyCeilingHours: Duration) {
        dataStore.updateData { statisticsSettingsState ->
            statisticsSettingsState.copy(dailyCeilingHours = dailyCeilingHours)
        }
    }

    /** Opens the stored settings. */
    fun start(context: Context) {
        dataStore = DataStoreFactory.create(
            StatisticsSettingsStateSerializer,
            corruptionHandler = ReplaceFileCorruptionHandler {
                StatisticsSettingsStateSerializer.defaultValue
            },
            produceFile = { context.dataStoreFile(FILE_NAME) },
        )
    }
}

private const val FILE_NAME = "statistics_settings.json"

/** Starts [StatisticsSettings] at process start, through `androidx.startup` (see the manifest). */
class StatisticsSettingsInitializer : Initializer<StatisticsSettings> {
    override fun create(context: Context): StatisticsSettings =
        StatisticsSettings.apply { start(context) }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
