package dev.bashforgo.walkingpad.app.ui.statistics.workout

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkout
import dev.bashforgo.walkingpad.app.ui.ActionStrip
import dev.bashforgo.walkingpad.app.ui.CloseButton
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.PreviewLandscape
import dev.bashforgo.walkingpad.app.ui.preview.previewSegmentedWorkout
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.units.UnitSystem

/** The workout with [workoutId], closed by [onClose]. */
@Composable
fun WorkoutScreen(
    workoutId: Long,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutViewModel = viewModel { WorkoutViewModel(workoutId) },
) {
    val workoutUiState by viewModel.uiState.collectAsStateWithLifecycle()
    WorkoutContent(workoutUiState, onClose, modifier)
}

/**
 * An action strip with close, then the workout's sections, scrolling under it; only the action
 * strip until [workoutUiState] is read.
 */
@Composable
fun WorkoutContent(
    workoutUiState: WorkoutUiState?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        ActionStrip(actions = { CloseButton(stringResource(R.string.workout_close), onClose) }) {
            Text(
                stringResource(R.string.workout_title),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
        }
        if (workoutUiState != null) {
            WorkoutSections(
                workoutUiState,
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.Large),
            )
        }
    }
}

@PreviewLandscape
@PreviewLightDark
@Composable
private fun WorkoutContentPreview() = Theme {
    Surface {
        WorkoutContent(
            WorkoutUiState(
                previewSegmentedWorkout,
                Measure.Distance,
                HourlyCeilings.DEFAULT,
                UnitSystem.METRIC,
                previewToday,
            ),
            onClose = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun RecordWorkoutPreview() = Theme {
    Surface {
        WorkoutContent(
            WorkoutUiState(
                SegmentedWorkout(previewWorkouts[1], segments = null),
                Measure.Distance,
                HourlyCeilings.DEFAULT,
                UnitSystem.METRIC,
                previewToday,
            ),
            onClose = {},
        )
    }
}
