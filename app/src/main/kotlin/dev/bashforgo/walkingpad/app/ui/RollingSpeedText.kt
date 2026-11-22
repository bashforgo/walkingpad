package dev.bashforgo.walkingpad.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.preview.previewSpeed
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import kotlin.math.sign

/**
 * [speed] in [unitSystem]'s unit, a placeholder until known. A new speed rolls in: up from below
 * when faster, down from above when slower.
 */
@Composable
fun RollingSpeedText(
    speed: Speed?,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    AnimatedContent(
        speed,
        modifier,
        transitionSpec = {
            val rollSign = ((targetState?.kmh ?: 0.0) - (initialState?.kmh ?: 0.0)).sign.toInt()
            val rollIn = slideInVertically { height -> height * rollSign } + fadeIn()
            val rollOut = slideOutVertically { height -> -height * rollSign } + fadeOut()
            rollIn togetherWith rollOut
        },
    ) { shownSpeed ->
        val text = if (shownSpeed == null) {
            stringResource(R.string.treadmill_no_value)
        } else {
            formatSpeed(LocalResources.current, shownSpeed, UnitDisplay.of(unitSystem))
        }
        Text(text, style = style)
    }
}

@PreviewLightDark
@Composable
private fun RollingSpeedTextPreview() = Theme {
    Surface { RollingSpeedText(previewSpeed, UnitSystem.METRIC) }
}
