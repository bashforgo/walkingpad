package dev.bashforgo.walkingpad.app.ui.statistics.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.bashforgo.walkingpad.app.extensions.throttle
import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.history.SegmentedOpenWorkout
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.readStoredSegments
import dev.bashforgo.walkingpad.app.panel.Panel
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkout
import dev.bashforgo.walkingpad.app.statistics.SpeedTrace
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettings
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.localDates
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.openWorkoutOf
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.segmentedWorkoutsOf
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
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
    /**
     * Its best bout by [bestWorkoutMeasure], found once, where the state is made; null without
     * segments or a bout.
     */
    val bestBout: Bout? = segmentedWorkout.bestBoutBy(bestWorkoutMeasure)

    /**
     * Its speed trace, computed once, where the state is made; null without segments or a
     * segment with a speed.
     */
    val speedTrace: SpeedTrace? = segmentedWorkout.speedTraceAt(hourlyCeilings, bestBout)
}

/**
 * Reads the workout with [workoutId] on [ioDispatcher], again as its row changes, at most once a
 * second as the open workout's does, with its segments as [segmentedWorkoutsOf] has them. Ended,
 * it takes its own stored segments, read alone. Open, it takes the history's segmented open
 * workout's, with no read of its snapshots, and collects it only while open, so viewing an ended
 * workout while another is open folds nothing. Computes its speed trace on [defaultDispatcher].
 */
class WorkoutViewModel(
    workoutId: Long,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    /**
     * The workout's row, none while no row has that id, as [segmentedWorkoutsOf] takes it, read
     * once for both its readers.
     */
    private val workouts: Flow<List<Workout>> =
        History.queries.workoutWithId(workoutId)
            .asFlow()
            .throttle(1.seconds)
            .mapToList(ioDispatcher)
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    /** The history's segmented open workout while the workout is the open one; else null. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val segmentedOpenWorkouts: Flow<SegmentedOpenWorkout?> = workouts
        .map { rows -> openWorkoutOf(rows) != null }
        .distinctUntilChanged()
        .flatMapLatest { isOpen -> if (isOpen) History.segmentedOpenWorkout else flowOf(null) }

    /** Null until read, and while no workout row has that id. */
    val uiState: StateFlow<WorkoutUiState?> =
        combine(
            segmentedWorkoutsOf(
                workouts,
                segmentedOpenWorkouts,
                readStoredSegments = { readStoredSegments(History.queries, workoutId) },
                ioDispatcher,
            ),
            StatisticsSettings.states,
            Panel.unitSystems,
            localDates(),
        ) { segmentedWorkouts, statisticsSettingsState, unitSystem, today ->
            segmentedWorkouts.workouts.singleOrNull()?.let { workout ->
                WorkoutUiState(
                    segmentedWorkouts.segmentedWorkoutOf(workout),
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
