package dev.bashforgo.walkingpad.app.ui.statistics.charts

import android.content.Context
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.generic.Loadable
import dev.bashforgo.walkingpad.app.statistics.HourlyTotals
import dev.bashforgo.walkingpad.app.ui.DIMMED_ALPHA
import dev.bashforgo.walkingpad.app.ui.Labeled
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewHourlyTotals
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatAmount
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatTimeOfDay
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalTime
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/**
 * [hourlyTotals] under their title as a heat strip in the segmented buttons' outlined pill: one
 * [LevelCells] cell per hour of the local day, shaded by its level and as tall as its height
 * (its shade absolute, its height relative), empty for none, over
 * [HourLabels], then the busiest hour, dim, its amount in [unitSystem]. TalkBack reads that text,
 * not the cells. While loading for longer than [LOADING_INDICATOR_DELAY], they dim under a
 * loading indicator, and TalkBack hears it instead of the last period's text.
 */
@Composable
fun HourlyTotalsChart(
    hourlyTotals: Loadable<HourlyTotals>,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    val isLoading = hourlyTotals is Loadable.Loading
    val context = LocalContext.current
    var hasLoadingLastedLong by remember { mutableStateOf(false) }
    LaunchedEffect(isLoading) {
        hasLoadingLastedLong = false
        if (isLoading) {
            delay(LOADING_INDICATOR_DELAY)
            hasLoadingLastedLong = true
        }
    }
    val isLoadingIndicatorShown = isLoading && hasLoadingLastedLong
    val contentModifier = Modifier.alpha(if (isLoadingIndicatorShown) DIMMED_ALPHA else 1f)
    val loadingDescription = stringResource(R.string.summary_loading)
    val shape = SegmentedButtonDefaults.baseShape
    val borderStroke = SegmentedButtonDefaults.borderStroke(MaterialTheme.colorScheme.outline)
    Labeled(stringResource(R.string.summary_time_of_day), modifier) {
        Box(contentAlignment = Alignment.Center) {
            LevelCells(
                hourlyTotals.value.cells,
                contentModifier
                    .fillMaxWidth()
                    .height(ButtonDefaults.MinHeight)
                    .border(borderStroke, shape)
                    .padding(CELL_INSET)
                    .clip(shape),
            )
            if (isLoadingIndicatorShown) {
                CircularProgressIndicator(
                    Modifier
                        .size(LOADING_INDICATOR_SIZE)
                        .semantics { contentDescription = loadingDescription },
                )
            }
        }
        HourLabels(contentModifier.fillMaxWidth().clearAndSetSemantics {})
        hourlyTotals.value.busiestHour?.let { busiestHour ->
            Text(
                formatBusiestHour(context, busiestHour, hourlyTotals.value, unitSystem),
                if (isLoadingIndicatorShown) {
                    contentModifier.clearAndSetSemantics {}
                } else {
                    contentModifier
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** The outline, then the gap between cells. */
private val CELL_INSET = SegmentedButtonDefaults.BorderWidth + Spacing.ExtraSmall

/** A read quicker than this shows no indicator, so the strip doesn't flicker. */
private val LOADING_INDICATOR_DELAY = 200.milliseconds

private val LOADING_INDICATOR_SIZE = 24.dp

/**
 * When [busiestHour] starts and ends, as [formatTimeOfDay] has it, and its amount on an average
 * workout day, in [unitSystem]; with one workout day, that day's, not called an average.
 */
private fun formatBusiestHour(
    context: Context,
    busiestHour: Int,
    hourlyTotals: HourlyTotals,
    unitSystem: UnitSystem,
): String {
    val start = LocalTime.of(busiestHour, 0)
    val dailyAverage = hourlyTotals.dailyAverageOf(busiestHour)
    val isOneWorkoutDay = hourlyTotals.numberOfWorkoutDays == 1
    return context.getString(
        if (isOneWorkoutDay) {
            R.string.summary_busiest_hour_one_workout_day
        } else {
            R.string.summary_busiest_hour
        },
        formatTimeOfDay(context, start),
        formatTimeOfDay(context, start.plusHours(1)),
        formatAmount(context.resources, dailyAverage, unitSystem),
    )
}

@PreviewLightDark
@Composable
private fun HourlyTotalsChartPreview() = Theme {
    Surface { HourlyTotalsChart(Loadable.Loaded(previewHourlyTotals), UnitSystem.METRIC) }
}

@PreviewLightDark
@Composable
private fun LoadingPreview() = Theme {
    Surface { HourlyTotalsChart(Loadable.Loading(previewHourlyTotals), UnitSystem.METRIC) }
}
