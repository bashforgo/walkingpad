package dev.bashforgo.walkingpad.app.ui.statistics.text

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.ui.Theme
import java.time.LocalTime

/** [time] of day in the phone's 12 or 24 hour format. */
@Composable
fun TimeOfDayText(
    time: LocalTime,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    Text(formatTimeOfDay(LocalContext.current, time), modifier, style = style)
}

/**
 * [time] of day in the 12 or 24 hour format and the locale of [context], for strings. A [Context],
 * not `Resources`: the 12 or 24 hour setting is read through one.
 */
fun formatTimeOfDay(context: Context, time: LocalTime): String {
    val skeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"
    return formatLocalized(time, skeleton, context.resources.configuration.locales[0])
}

@PreviewLightDark
@Composable
private fun TimeOfDayTextPreview() = Theme {
    Surface { TimeOfDayText(LocalTime.parse("12:27")) }
}
