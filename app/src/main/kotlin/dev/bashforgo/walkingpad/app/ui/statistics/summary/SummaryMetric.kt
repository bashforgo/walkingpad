package dev.bashforgo.walkingpad.app.ui.statistics.summary

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Theme
import kotlin.math.sign

/**
 * A small [labelText] over a big [valueText], over its smaller [change], if any, neutral
 * whichever way: whether more is better is the user's call. A new text rolls in, up from below
 * when its [value] is higher, down from above when lower; the same text stays put. A new change
 * fades in. Read out as one sentence.
 */
@Composable
fun SummaryMetric(
    labelText: String,
    valueText: String,
    value: Double,
    modifier: Modifier = Modifier,
    change: MetricChange? = null,
) {
    val changeText = if (change == null) {
        null
    } else {
        when (change.direction) {
            ChangeDirection.UP -> stringResource(R.string.summary_change_up, change.formattedSize)

            ChangeDirection.DOWN -> stringResource(
                R.string.summary_change_down,
                change.formattedSize,
            )

            ChangeDirection.NONE -> change.formattedSize
        }
    }
    val description = if (change == null) {
        stringResource(R.string.summary_metric_description, labelText, valueText)
    } else {
        val changeDescription = when (change.direction) {
            ChangeDirection.UP ->
                stringResource(R.string.summary_change_up_description, change.formattedSize)

            ChangeDirection.DOWN ->
                stringResource(R.string.summary_change_down_description, change.formattedSize)

            ChangeDirection.NONE -> stringResource(R.string.summary_change_none_description)
        }
        stringResource(
            R.string.summary_metric_change_description,
            labelText,
            valueText,
            changeDescription,
        )
    }
    Column(modifier.clearAndSetSemantics { contentDescription = description }) {
        Text(
            labelText,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        AnimatedContent(
            ShownValue(valueText, value),
            contentKey = ShownValue::text,
            transitionSpec = {
                val direction = (targetState.value - initialState.value).sign.toInt()
                val rollIn = slideInVertically { height -> height * direction } + fadeIn()
                val rollOut = slideOutVertically { height -> -height * direction } + fadeOut()
                rollIn togetherWith rollOut
            },
        ) { shownValue ->
            Text(shownValue.text, style = MaterialTheme.typography.headlineSmall)
        }
        AnimatedContent(changeText) { shownChangeText ->
            if (shownChangeText != null) {
                Text(
                    shownChangeText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

/** A [value] as shown, [text]; the value says which way it rolls. */
private data class ShownValue(val text: String, val value: Double)

@PreviewLightDark
@Composable
private fun SummaryMetricPreview() = Theme {
    Surface {
        SummaryMetric(
            stringResource(R.string.summary_distance),
            "23.40 km",
            value = 23_400.0,
            change = MetricChange(ChangeDirection.UP, "12%"),
        )
    }
}
