package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.bashforgo.walkingpad.app.console.Console
import dev.bashforgo.walkingpad.app.extensions.throttle
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.statistics.WorkoutDay
import dev.bashforgo.walkingpad.app.statistics.workoutDays
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toKotlinDuration
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** The Workouts tab: every workout by day, newest first, in the console's [unitSystem]. */
data class WorkoutsUiState(
    val workoutDays: List<WorkoutDay>,
    val today: LocalDate,
    val unitSystem: UnitSystem,
)

/** Reads the workouts on [dispatcher]. */
class WorkoutsViewModel(dispatcher: CoroutineDispatcher = Dispatchers.IO) : ViewModel() {
    /**
     * Null until read. The open workout's row changes about once a second: the list is read again
     * at most that often.
     */
    val uiState: StateFlow<WorkoutsUiState?> =
        combine(
            History.queries.workoutsNewestFirst()
                .asFlow()
                .throttle(1.seconds)
                .mapToList(dispatcher)
                .map(::workoutDays),
            localDates(),
            Console.unitSystems,
            ::WorkoutsUiState,
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)
}

/**
 * Today's date by [now], the phone's clock: at once, then at each midnight in its time zone,
 * across a daylight saving change too. A new time zone shows from the next midnight.
 */
internal fun localDates(now: () -> ZonedDateTime = ZonedDateTime::now): Flow<LocalDate> = flow {
    while (true) {
        val dateTime = now()
        val today = dateTime.toLocalDate()
        emit(today)
        val midnight = today.plusDays(1).atStartOfDay(dateTime.zone)
        delay(Duration.between(dateTime, midnight).toKotlinDuration())
    }
}
