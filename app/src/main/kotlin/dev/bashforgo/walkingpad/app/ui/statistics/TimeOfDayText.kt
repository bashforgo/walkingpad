package dev.bashforgo.walkingpad.app.ui.statistics

import android.text.format.DateFormat
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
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
    val skeleton = if (DateFormat.is24HourFormat(LocalContext.current)) "Hm" else "hm"
    val text = localizedText(time, skeleton, LocalConfiguration.current.locales[0])
    Text(text, modifier, style = style)
}

@PreviewLightDark
@Composable
private fun TimeOfDayTextPreview() = Theme {
    Surface { TimeOfDayText(LocalTime.parse("12:27")) }
}
