package dev.bashforgo.walkingpad.app.ui.statistics.bests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.statistics.text.DayText
import dev.bashforgo.walkingpad.app.ui.statistics.text.TimeOfDayText
import java.time.LocalDate

/**
 * The overline of a best item's list item: [date] relative to [today], then [content], its time,
 * beside it. [content] comes last, after [modifier], as Material's required content slots do.
 */
@Composable
fun DayAndTimeOverline(
    date: LocalDate,
    today: LocalDate,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        DayText(date, today)
        content()
    }
}

@PreviewLightDark
@Composable
private fun DayAndTimeOverlinePreview() = Theme {
    Surface {
        val start = localStartOf(previewWorkouts.first())
        DayAndTimeOverline(start.toLocalDate(), previewToday) {
            TimeOfDayText(start.toLocalTime())
        }
    }
}
