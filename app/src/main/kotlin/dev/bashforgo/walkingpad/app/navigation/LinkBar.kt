package dev.bashforgo.walkingpad.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.ui.Theme

/**
 * The [LinkIndicator] for [linkState], and [action] (an icon button) on the right, centered on
 * it. The action's place stays when there is none, so nothing shifts.
 */
@Composable
fun LinkBar(
    linkState: LinkState,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        LinkIndicator(linkState, Modifier.weight(1f))
        Box(
            Modifier.size(LocalMinimumInteractiveComponentSize.current),
            contentAlignment = Alignment.Center,
        ) {
            action()
        }
    }
}

@PreviewLightDark
@Composable
private fun LinkBarPreview() = Theme {
    Surface {
        LinkBar(LinkState.Up) {
            IconButton(onClick = {}) {
                Icon(
                    painterResource(R.drawable.ic_settings),
                    stringResource(R.string.treadmill_settings),
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun NoActionPreview() = Theme {
    Surface { LinkBar(LinkState.Connecting) }
}
