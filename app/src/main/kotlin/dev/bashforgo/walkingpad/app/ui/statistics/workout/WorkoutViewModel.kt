package dev.bashforgo.walkingpad.app.ui.statistics.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import dev.bashforgo.walkingpad.app.extensions.throttle
import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.panel.Panel
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkout
import dev.bashforgo.walkingpad.app.statistics.SpeedTrace
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettings
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.localDates
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/**
 * The workout screen: [segmentedWorkout] in the panel's [unitSystem], its day against [today],
 * its best bout by [bestWorkoutMeasure], the best workout's, so the two bests agree, and its
 * speed trace against [hourlyCeilings].
 */
data class WorkoutUiState(
    val segmentedWorkout: SegmentedWorkout,
    val bestWorkoutMeasure: Measure,
    val hourlyCeilings: HourlyCeilings,
    val unitSystem: UnitSystem,
    val today: LocalDate,
) {
    /** Its best bout by [bestWorkoutMeasure]; null without segments or a bout. */
    val bestBout: Bout? get() = segmentedWorkout.bestBoutBy(bestWorkoutMeasure)

    /**
     * Its speed trace, worked out once, where the state is made; null without segments or a
     * segment with a speed.
     */
    val speedTrace: SpeedTrace? = segmentedWorkout.speedTraceAt(hourlyCeilings, bestBout)
}

/**
 * Reads the workout with [workoutId] on [ioDispatcher], again as its row changes, at most
 * once a second as the open workout's does, and its snapshots again only as they change; folds
 * its segments and works out its speed trace on [defaultDispatcher].
 */
class WorkoutViewModel(
    workoutId: Long,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val workouts: Flow<Workout?> =
        History.queries.workoutWithId(workoutId)
            .asFlow()
            .throttle(1.seconds)
            .mapToOneOrNull(ioDispatcher)

    /** The workout's snapshots, read again only as the snapshots change, not as its row does. */
    private val snapshotLists: Flow<List<Snapshot>> =
        History.queries.snapshotsOf(workoutId).asFlow().mapToList(ioDispatcher)

    /** Null until read, and while no workout row has that id. */
    val uiState: StateFlow<WorkoutUiState?> =
        combine(
            workouts,
            snapshotLists,
            StatisticsSettings.states,
            Panel.unitSystems,
            localDates(),
        ) { workout, snapshots, statisticsSettingsState, unitSystem, today ->
            if (workout == null) {
                null
            } else {
                WorkoutUiState(
                    SegmentedWorkout.of(workout, snapshots),
                    statisticsSettingsState.bestWorkoutMeasure,
                    statisticsSettingsState.hourlyCeilings,
                    unitSystem,
                    today,
                )
            }
        }
            .flowOn(defaultDispatcher)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)
}
