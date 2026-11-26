package dev.bashforgo.walkingpad.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R

/** A [Disclosure]'s [titleText], with an arrow that turns up while it's [expanded]. */
@Composable
fun DisclosureHeader(titleText: String, expanded: Boolean, modifier: Modifier = Modifier) {
    val arrowRotation by animateFloatAsState(if (expanded) HALF_TURN else 0f)
    Row(
        modifier.fillMaxWidth().heightIn(min = LocalMinimumInteractiveComponentSize.current),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(titleText, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Icon(
            painterResource(R.drawable.ic_keyboard_arrow_down),
            contentDescription = null,
            modifier = Modifier.graphicsLayer { rotationZ = arrowRotation },
        )
    }
}

private const val HALF_TURN = 180f

@PreviewLightDark
@Composable
private fun CollapsedPreview() = Theme {
    Surface { DisclosureHeader(stringResource(R.string.settings_speeds), expanded = false) }
}

@PreviewLightDark
@Composable
private fun ExpandedPreview() = Theme {
    Surface { DisclosureHeader(stringResource(R.string.settings_speeds), expanded = true) }
}
