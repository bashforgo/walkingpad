package dev.bashforgo.walkingpad.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R

/**
 * A thin full-width strip: [content] filling it, then [actions] (icon buttons) on the right, both
 * vertically centered, inside [contentPadding]. It keeps an icon button's height without actions,
 * so nothing shifts.
 */
@Composable
fun ActionStrip(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ActionStripDefaults.ContentPadding,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(contentPadding)
            .heightIn(min = LocalMinimumInteractiveComponentSize.current),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) { content() }
        actions()
    }
}

/** The defaults of [ActionStrip]. */
object ActionStripDefaults {
    /** Insets the strip from the sides and the top of the screen. */
    val ContentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp)
}

@PreviewLightDark
@Composable
private fun ActionStripPreview() = Theme {
    Surface {
        ActionStrip(
            actions = {
                CloseButton(stringResource(R.string.statistics_close), onClick = {})
            },
        ) {
            Text(
                stringResource(R.string.statistics_title),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun NoActionPreview() = Theme {
    Surface {
        ActionStrip {
            Text(stringResource(R.string.statistics_title))
        }
    }
}
