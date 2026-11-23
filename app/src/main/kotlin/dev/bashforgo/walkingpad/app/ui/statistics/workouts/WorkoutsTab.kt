package dev.bashforgo.walkingpad.app.ui.statistics.workouts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.WorkoutDay
import dev.bashforgo.walkingpad.app.statistics.workoutDays
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewDials
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * Every workout, by day, newest first; the day at the top keeps its header pinned. A tapped
 * workout goes to [onWorkoutClick].
 */
@Composable
fun WorkoutsTab(
    onWorkoutClick: (Workout) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutsViewModel = viewModel(),
) {
    val workoutsUiState by viewModel.uiState.collectAsStateWithLifecycle()
    WorkoutsContent(workoutsUiState, modifier, onWorkoutClick)
}

/** Nothing until [workoutsUiState] is read. A tapped workout goes to [onWorkoutClick]. */
@Composable
fun WorkoutsContent(
    workoutsUiState: WorkoutsUiState?,
    modifier: Modifier = Modifier,
    onWorkoutClick: (Workout) -> Unit = {},
) {
    val openWorkoutDescription = stringResource(R.string.statistics_open_workout_description)
    when {
        workoutsUiState == null -> Unit

        workoutsUiState.workoutDays.isEmpty() -> Box(modifier.fillMaxSize(), Alignment.Center) {
            Text(
                stringResource(R.string.statistics_no_workouts),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        else -> LazyColumn(modifier.fillMaxSize()) {
            workoutsUiState.workoutDays.forEach { workoutDay ->
                stickyHeader(workoutDay.date.toString(), contentType = WorkoutDay::class) {
                    Surface {
                        Column {
                            WorkoutDayHeader(
                                workoutDay,
                                workoutsUiState.today,
                                workoutsUiState.dayHeaderMeasure,
                                workoutsUiState.unitSystem,
                                Modifier.padding(
                                    start = Spacing.Large,
                                    top = Spacing.Large,
                                    end = Spacing.Large,
                                    bottom = Spacing.Medium,
                                ),
                            )
                            HorizontalDivider()
                        }
                    }
                }
                items(
                    workoutDay.workouts,
                    key = { workout -> workout.clientRecordId.toString() },
                    contentType = { Workout::class },
                ) { workout ->
                    WorkoutListItem(
                        workout,
                        workoutsUiState.dials[workout.id],
                        workoutsUiState.unitSystem,
                        Modifier.clickable(onClickLabel = openWorkoutDescription) {
                            onWorkoutClick(workout)
                        },
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun WorkoutsContentPreview() = Theme {
    Surface {
        WorkoutsContent(
            WorkoutsUiState(
                workoutDays(previewWorkouts),
                previewDials,
                previewToday,
                UnitSystem.METRIC,
                Measure.Distance,
            ),
        )
    }
}

@PreviewLightDark
@Composable
private fun NoWorkoutsPreview() = Theme {
    Surface {
        WorkoutsContent(
            WorkoutsUiState(
                emptyList(),
                emptyMap(),
                previewToday,
                UnitSystem.METRIC,
                Measure.Distance,
            ),
        )
    }
}
