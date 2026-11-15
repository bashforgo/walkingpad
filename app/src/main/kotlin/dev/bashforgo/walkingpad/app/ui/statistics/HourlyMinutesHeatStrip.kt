package dev.bashforgo.walkingpad.app.ui.statistics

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
import dev.bashforgo.walkingpad.app.statistics.HourlyMinutes
import dev.bashforgo.walkingpad.app.ui.DIMMED_ALPHA
import dev.bashforgo.walkingpad.app.ui.Labeled
import dev.bashforgo.walkingpad.app.ui.Loadable
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewHourlyMinutes
import java.time.LocalTime
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/**
 * "Time of day" over [hourlyMinutes] as a heat strip in the segmented buttons' outlined pill:
 * one [LevelCells] cell per hour of the local day, shaded by its level, empty for none, over
 * [HourLabels], then the busiest hour, dim. TalkBack reads that text, not the cells. While
 * loading for longer than [LOADING_INDICATOR_DELAY], they dim under a progress indicator,
 * and TalkBack hears it instead of the stale text.
 */
@Composable
fun HourlyMinutesHeatStrip(hourlyMinutes: Loadable<HourlyMinutes>, modifier: Modifier = Modifier) {
    val shownHourlyMinutes = hourlyMinutes.value
    val isLoading = hourlyMinutes is Loadable.Loading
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
    val loadingText = stringResource(R.string.summary_loading)
    val shape = SegmentedButtonDefaults.baseShape
    val borderStroke = SegmentedButtonDefaults.borderStroke(MaterialTheme.colorScheme.outline)
    Labeled(stringResource(R.string.summary_time_of_day), modifier) {
        Box(contentAlignment = Alignment.Center) {
            LevelCells(
                shownHourlyMinutes.levels,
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
                        .size(24.dp)
                        .semantics { contentDescription = loadingText },
                )
            }
        }
        HourLabels(contentModifier.fillMaxWidth().clearAndSetSemantics {})
        shownHourlyMinutes.busiestHour?.let { busiestHour ->
            Text(
                busiestHourText(context, busiestHour, shownHourlyMinutes),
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

/** The outline's 1 dp, then the 2 dp between cells. */
private val CELL_INSET = 3.dp

/** A read quicker than this shows no indicator, so the strip doesn't flicker. */
private val LOADING_INDICATOR_DELAY = 200.milliseconds

/** When [busiestHour] starts and ends, as [timeOfDayText] has it, and how long the belt ran. */
private fun busiestHourText(
    context: Context,
    busiestHour: Int,
    hourlyMinutes: HourlyMinutes,
): String {
    val start = LocalTime.of(busiestHour, 0)
    return context.getString(
        R.string.summary_busiest_hour,
        timeOfDayText(context, start),
        timeOfDayText(context, start.plusHours(1)),
        durationText(context.resources, hourlyMinutes.durations[busiestHour]),
    )
}

@PreviewLightDark
@Composable
private fun HourlyMinutesHeatStripPreview() = Theme {
    Surface { HourlyMinutesHeatStrip(Loadable.Loaded(previewHourlyMinutes)) }
}

@PreviewLightDark
@Composable
private fun LoadingPreview() = Theme {
    Surface { HourlyMinutesHeatStrip(Loadable.Loading(previewHourlyMinutes)) }
}
