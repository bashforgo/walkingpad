package dev.bashforgo.walkingpad.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R

/**
 * [content] of [value] while it isn't null. It fades in as its space opens and out, with its last
 * value, as its space closes, so the layout below moves rather than jumps; a new value while it
 * shows just recomposes it. `AnimatedVisibility` alone would have no value to show on the way
 * out.
 */
@Composable
fun <T : Any> AnimatedPresence(
    value: T?,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        value,
        modifier,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        contentKey = { shownValue -> shownValue != null },
    ) { shownValue ->
        if (shownValue != null) content(shownValue)
    }
}

@PreviewLightDark
@Composable
private fun AnimatedPresencePreview() = Theme {
    Surface {
        AnimatedPresence(R.string.summary_time_of_day) { text -> Text(stringResource(text)) }
    }
}
