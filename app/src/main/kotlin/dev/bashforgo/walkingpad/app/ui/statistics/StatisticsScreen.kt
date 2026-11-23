package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.workoutDays
import dev.bashforgo.walkingpad.app.ui.ActionStrip
import dev.bashforgo.walkingpad.app.ui.CloseButton
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.PreviewLandscape
import dev.bashforgo.walkingpad.app.ui.preview.previewDials
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.statistics.summary.SummaryTab
import dev.bashforgo.walkingpad.app.ui.statistics.workouts.WorkoutsContent
import dev.bashforgo.walkingpad.app.ui.statistics.workouts.WorkoutsTab
import dev.bashforgo.walkingpad.app.ui.statistics.workouts.WorkoutsUiState
import dev.bashforgo.walkingpad.app.units.UnitSystem
import kotlinx.coroutines.launch

/**
 * The statistics, a tab each, their settings opened by [onOpenSettings], a workout tapped in a tab
 * by [onOpenWorkout] with the workout's `id`, closed by [onClose].
 */
@Composable
fun StatisticsScreen(
    onOpenSettings: () -> Unit,
    onOpenWorkout: (Long) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onWorkoutClick = { workout: Workout -> onOpenWorkout(workout.id) }
    StatisticsContent(onOpenSettings, onClose, modifier) { statisticsTab ->
        when (statisticsTab) {
            StatisticsTab.WORKOUTS -> WorkoutsTab(onWorkoutClick)
            StatisticsTab.SUMMARY -> SummaryTab(onWorkoutClick)
            StatisticsTab.TRENDS -> Unit
        }
    }
}

/**
 * An action strip with settings and close, then [StatisticsTab]'s tabs over the [tabContent]
 * of each enabled one. Swiping moves through the enabled tabs; the one beside the selected tab
 * stays composed off screen.
 */
@Composable
fun StatisticsContent(
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    tabContent: @Composable (StatisticsTab) -> Unit,
) {
    val enabledTabs = StatisticsTab.entries.filter(StatisticsTab::isEnabled)
    val pagerState = rememberPagerState { enabledTabs.size }
    val selectedTab = enabledTabs[pagerState.currentPage]
    val scope = rememberCoroutineScope()
    Column(modifier) {
        ActionStrip(
            actions = {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        painterResource(R.drawable.ic_settings),
                        stringResource(R.string.statistics_settings),
                    )
                }
                CloseButton(stringResource(R.string.statistics_close), onClose)
            },
        ) {
            Text(
                stringResource(R.string.statistics_title),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
        }
        PrimaryTabRow(StatisticsTab.entries.indexOf(selectedTab)) {
            StatisticsTab.entries.forEach { statisticsTab ->
                Tab(
                    selected = statisticsTab == selectedTab,
                    onClick = {
                        scope.launch {
                            pagerState.animateScrollToPage(enabledTabs.indexOf(statisticsTab))
                        }
                    },
                    enabled = statisticsTab.isEnabled,
                    text = { Text(stringResource(statisticsTab.titleStringId)) },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = if (statisticsTab.isEnabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA)
                    },
                )
            }
        }
        HorizontalPager(
            pagerState,
            Modifier.weight(1f),
            beyondViewportPageCount = NUMBER_OF_TABS_KEPT_BESIDE,
        ) { pageIndex ->
            tabContent(enabledTabs[pageIndex])
        }
    }
}

/**
 * How many tabs on each side of the selected one stay composed, so a swipe finds them already
 * read.
 */
private const val NUMBER_OF_TABS_KEPT_BESIDE = 1

/** Material's alpha for disabled content. */
private const val DISABLED_CONTENT_ALPHA = 0.38f

@PreviewLandscape
@PreviewLightDark
@Composable
private fun StatisticsContentPreview() = Theme {
    Surface {
        StatisticsContent(onOpenSettings = {}, onClose = {}) {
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
}
