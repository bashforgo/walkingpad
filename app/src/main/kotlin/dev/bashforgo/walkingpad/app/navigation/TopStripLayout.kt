package dev.bashforgo.walkingpad.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.ui.ActionStrip
import dev.bashforgo.walkingpad.app.ui.Theme

/**
 * [topStrip] at the top, behind [content], which fills the layout. As in a `Scaffold`, [content]
 * gets padding for the strip, for each screen in it to take or to cover the strip with. Not applied
 * here: while a back swipe leaves a screen that covers the strip, it and the screen below are both
 * in [content], and only the second takes the padding.
 */
@Composable
fun TopStripLayout(
    topStrip: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (contentPadding: PaddingValues) -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val topStripPlaceables = subcompose(TopStripLayoutSlot.TOP_STRIP, topStrip)
            .map { measurable -> measurable.measure(looseConstraints) }
        val topStripHeight = topStripPlaceables.maxOfOrNull { placeable -> placeable.height } ?: 0
        val contentPlaceables = subcompose(TopStripLayoutSlot.CONTENT) {
            content(PaddingValues(top = topStripHeight.toDp()))
        }.map { measurable -> measurable.measure(constraints) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            topStripPlaceables.forEach { placeable -> placeable.place(0, 0) }
            contentPlaceables.forEach { placeable -> placeable.place(0, 0) }
        }
    }
}

private enum class TopStripLayoutSlot { TOP_STRIP, CONTENT }

@PreviewLightDark
@Composable
private fun TopStripLayoutPreview() = Theme {
    Surface {
        TopStripLayout(topStrip = {
            ActionStrip { LinkIndicator(LinkState.Up) }
        }) { contentPadding ->
            Box(Modifier.fillMaxSize().padding(contentPadding)) {
                Text("Screen", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
