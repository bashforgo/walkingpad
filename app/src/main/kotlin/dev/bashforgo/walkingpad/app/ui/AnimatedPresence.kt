package dev.bashforgo.walkingpad.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R

/**
 * [content] of [value] while it isn't null, inset by [contentPadding]. It fades in as its space
 * opens and out, with its last value, as its space closes, so the layout below moves rather than
 * jumps; a new value while it shows just recomposes it. The inset opens and closes with it, so a
 * gap to what's around it leaves no blank space once it's gone. `AnimatedVisibility` alone would
 * have no value to show on the way out.
 */
@Composable
fun <T : Any> AnimatedPresence(
    value: T?,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        value,
        modifier,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        contentKey = { shownValue -> shownValue != null },
    ) { shownValue ->
        if (shownValue != null) Box(Modifier.padding(contentPadding)) { content(shownValue) }
    }
}

@PreviewLightDark
@Composable
private fun AnimatedPresencePreview() = Theme {
    Surface {
        AnimatedPresence(R.string.summary_time_of_day) { stringId ->
            Text(stringResource(stringId))
        }
    }
}
