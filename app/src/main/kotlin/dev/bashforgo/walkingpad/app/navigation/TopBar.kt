package dev.bashforgo.walkingpad.app.navigation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
 * The [LinkIndicator] for [linkState], and [actions] (icon buttons) on the right, centered on
 * it. The bar keeps an icon button's height when there are none, so nothing shifts.
 */
@Composable
fun TopBar(
    linkState: LinkState,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = LocalMinimumInteractiveComponentSize.current),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LinkIndicator(linkState, Modifier.weight(1f))
        actions()
    }
}

@PreviewLightDark
@Composable
private fun TopBarPreview() = Theme {
    Surface {
        TopBar(LinkState.Up) {
            IconButton(onClick = {}) {
                Icon(
                    painterResource(R.drawable.ic_bar_chart),
                    stringResource(R.string.treadmill_statistics),
                )
            }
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
    Surface { TopBar(LinkState.Connecting) }
}
