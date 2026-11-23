package dev.bashforgo.walkingpad.app.ui.statistics.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.ui.AnimatedPresence
import dev.bashforgo.walkingpad.app.ui.LabeledSegmentedButton
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewStatisticsSettingsUiState
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.statistics.summary.summaryUiState
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * One chart's measure: its [titleText] over a segment per measure, [selected] selected, another
 * going to [onSelect]; under them a [blurbText] of what it changes, as supporting text, then the
 * chart's [example] as set, drawn by [content] as a [SettingExample], coming and going with it.
 */
@Composable
fun <T : Any> MeasureSetting(
    titleText: String,
    blurbText: String,
    selected: Measure,
    onSelect: (Measure) -> Unit,
    example: T?,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    Column(modifier) {
        LabeledSegmentedButton(titleText, MEASURE_STRING_IDS, selected, onSelect = onSelect)
        Text(
            blurbText,
            Modifier.padding(top = Spacing.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        AnimatedPresence(
            example,
            contentPadding = PaddingValues(top = Spacing.Large),
        ) { shownExample ->
            SettingExample { content(shownExample) }
        }
    }
}

@PreviewLightDark
@Composable
private fun MeasureSettingPreview() = Theme {
    Surface {
        val statisticsSettingsExamples =
            previewStatisticsSettingsUiState.statisticsSettingsExamples
        MeasureSetting(
            stringResource(R.string.statistics_settings_best_workout),
            stringResource(R.string.statistics_settings_best_workout_blurb),
            Measure.Duration,
            onSelect = {},
            statisticsSettingsExamples?.summaryUiState,
        ) { example ->
            BestsExample(example.bestWorkout, example.bestBout, previewToday, UnitSystem.METRIC)
        }
    }
}
