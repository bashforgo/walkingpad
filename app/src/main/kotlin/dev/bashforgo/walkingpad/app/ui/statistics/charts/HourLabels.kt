package dev.bashforgo.walkingpad.app.ui.statistics.charts

import android.text.format.DateFormat
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatLocalized
import java.time.LocalTime

/**
 * The hours 0, 6, 12, 18 and 24 of a day as wide as the layout, in the phone's 12 or 24 hour
 * format (so midnight at both ends), each centered where it falls, the first and last kept
 * inside. Not evenly spaced: labels of different widths would drift off their hours.
 */
@Composable
fun HourLabels(modifier: Modifier = Modifier) {
    val skeleton = if (DateFormat.is24HourFormat(LocalContext.current)) "H" else "ha"
    val locale = LocalConfiguration.current.locales[0]
    Layout(
        content = {
            LABELED_HOURS.forEach { hour ->
                Text(
                    formatLocalized(LocalTime.MIDNIGHT.plusHours(hour.toLong()), skeleton, locale),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        },
        modifier,
    ) { measurables, constraints ->
        val placeables = measurables.map { measurable ->
            measurable.measure(constraints.copy(minWidth = 0))
        }
        val width = constraints.maxWidth
        layout(width, placeables.maxOf { placeable -> placeable.height }) {
            placeables.zip(LABELED_HOURS) { placeable, hour ->
                val center = width * hour / LABELED_HOURS.last()
                val x = (center - placeable.width / 2).coerceIn(0, width - placeable.width)
                placeable.place(x, 0)
            }
        }
    }
}

/** From the day's start to its end, which the last one is. */
private val LABELED_HOURS = listOf(0, 6, 12, 18, 24)

@PreviewLightDark
@Composable
private fun HourLabelsPreview() = Theme {
    Surface { HourLabels(Modifier.fillMaxWidth()) }
}
