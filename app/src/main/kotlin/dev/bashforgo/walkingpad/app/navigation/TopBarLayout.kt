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
import dev.bashforgo.walkingpad.app.ui.Theme

/**
 * [topBar] at the top, behind [content], which fills the layout. As in a `Scaffold`, [content]
 * gets padding for the bar, for each screen in it to take or to cover the bar with. Not applied
 * here: while a back swipe leaves a screen that covers the bar, it and the screen below are both
 * in [content], and only the second takes the padding.
 */
@Composable
fun TopBarLayout(
    topBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (contentPadding: PaddingValues) -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val topBarPlaceables = subcompose(TopBarLayoutSlot.TOP_BAR, topBar)
            .map { measurable -> measurable.measure(looseConstraints) }
        val topBarHeight = topBarPlaceables.maxOfOrNull { placeable -> placeable.height } ?: 0
        val contentPlaceables = subcompose(TopBarLayoutSlot.CONTENT) {
            content(PaddingValues(top = topBarHeight.toDp()))
        }.map { measurable -> measurable.measure(constraints) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            topBarPlaceables.forEach { placeable -> placeable.place(0, 0) }
            contentPlaceables.forEach { placeable -> placeable.place(0, 0) }
        }
    }
}

private enum class TopBarLayoutSlot { TOP_BAR, CONTENT }

@PreviewLightDark
@Composable
private fun TopBarLayoutPreview() = Theme {
    Surface {
        TopBarLayout(topBar = { TopBar(LinkState.Up) }) { contentPadding ->
            Box(Modifier.fillMaxSize().padding(contentPadding)) {
                Text("Screen", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
