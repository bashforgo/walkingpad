package dev.bashforgo.walkingpad.app.ui.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Theme

/** The speed settings' title, with an arrow that turns up while they're [isOpen]. */
@Composable
fun SpeedSettingsHeader(isOpen: Boolean, modifier: Modifier = Modifier) {
    val arrowRotation by animateFloatAsState(if (isOpen) HALF_TURN else 0f)
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.settings_speeds),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        Icon(
            painterResource(R.drawable.ic_keyboard_arrow_down),
            contentDescription = null,
            modifier = Modifier.rotate(arrowRotation),
        )
    }
}

private const val HALF_TURN = 180f

@PreviewLightDark
@Composable
private fun ClosedPreview() = Theme {
    Surface { SpeedSettingsHeader(isOpen = false) }
}

@PreviewLightDark
@Composable
private fun OpenPreview() = Theme {
    Surface { SpeedSettingsHeader(isOpen = true) }
}
