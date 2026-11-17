package dev.bashforgo.walkingpad.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.linkDescription

/** A colored dot and the [linkState]'s description. */
@Composable
fun LinkIndicator(linkState: LinkState, modifier: Modifier = Modifier) {
    val color = when (linkState) {
        LinkState.Up -> MaterialTheme.colorScheme.primary
        LinkState.Connecting -> MaterialTheme.colorScheme.tertiary
        is LinkState.Down, LinkState.NotRunning -> MaterialTheme.colorScheme.error
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        Text(
            linkDescription(LocalResources.current, linkState),
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun LinkIndicatorPreview(linkState: LinkState) = Theme {
    Surface { LinkIndicator(linkState) }
}

@PreviewLightDark
@Composable
private fun NotRunningPreview() = LinkIndicatorPreview(LinkState.NotRunning)

@PreviewLightDark
@Composable
private fun ConnectingPreview() = LinkIndicatorPreview(LinkState.Connecting)

@PreviewLightDark
@Composable
private fun DownPreview() = LinkIndicatorPreview(
    LinkState.Down(IllegalStateException("Peripheral disconnected")),
)

@PreviewLightDark
@Composable
private fun UpPreview() = LinkIndicatorPreview(LinkState.Up)
