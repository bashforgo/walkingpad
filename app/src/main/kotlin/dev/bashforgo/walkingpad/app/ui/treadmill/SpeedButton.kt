package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.ui.LongPressButton
import dev.bashforgo.walkingpad.app.ui.Theme
import kotlin.math.pow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/**
 * Speed - or +, by [direction], in [shape]. A tap steps the speed; a long press steps the target
 * speed ever faster ([longPressRepeatDelay]) and sends it on release, its steps after the first
 * each checked first, so none comes after the release. Each press shows the selected speed through
 * [selectedSpeedVisibility]. The speed callbacks return whether the new speed is at a limit, for a
 * stronger haptic.
 */
@Composable
fun SpeedButton(
    direction: SpeedDirection,
    enabled: Boolean,
    onStepSpeed: (Int) -> Boolean,
    onStepTargetSpeed: (Int) -> Boolean,
    onSendTargetSpeed: () -> Unit,
    selectedSpeedVisibility: SelectedSpeedVisibility,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    fun pressed(isAtLimit: Boolean) = hapticFeedback.performHapticFeedback(
        if (isAtLimit) HapticFeedbackType.LongPress else HapticFeedbackType.VirtualKey,
    )
    var isLongPressed by remember { mutableStateOf(false) }
    val currentOnStepTargetSpeed by rememberUpdatedState(onStepTargetSpeed)
    LaunchedEffect(isLongPressed) {
        if (!isLongPressed) return@LaunchedEffect
        repeat(Int.MAX_VALUE) { numberOfRepeats ->
            delay(longPressRepeatDelay(numberOfRepeats))
            if (!isLongPressed) return@LaunchedEffect
            pressed(currentOnStepTargetSpeed(direction.numberOfSteps))
        }
    }
    val description = stringResource(direction.descriptionStringId)
    LongPressButton(
        onTap = {
            pressed(onStepSpeed(direction.numberOfSteps))
            selectedSpeedVisibility.show()
            selectedSpeedVisibility.hideLater()
        },
        onLongPress = { pressed(onStepTargetSpeed(direction.numberOfSteps)) },
        modifier = modifier
            .height(BELT_BUTTON_HEIGHT)
            .semantics { contentDescription = description },
        enabled = enabled,
        shape = shape,
        onLongPressRelease = onSendTargetSpeed,
        onLongPressChange = { isLongPressing ->
            isLongPressed = isLongPressing
            if (isLongPressing) {
                selectedSpeedVisibility.show()
            } else {
                selectedSpeedVisibility.hideLater()
            }
        },
    ) {
        Icon(
            painterResource(direction.iconId),
            contentDescription = null,
            Modifier.size(BELT_ICON_SIZE),
        )
    }
}

@PreviewLightDark
@Composable
private fun SpeedButtonPreview() = Theme {
    Surface {
        SpeedButton(
            SpeedDirection.FASTER,
            enabled = true,
            onStepSpeed = { false },
            onStepTargetSpeed = { false },
            onSendTargetSpeed = {},
            rememberSelectedSpeedVisibility(),
            SegmentedButtonDefaults.baseShape,
            Modifier.width(120.dp),
        )
    }
}

private val INITIAL_LONG_PRESS_REPEAT_DELAY = 200.milliseconds
private val MINIMUM_LONG_PRESS_REPEAT_DELAY = 30.milliseconds
private const val LONG_PRESS_ACCELERATION = 0.85

/** The delay after [numberOfRepeats] repeats of a long press: shorter the longer it lasts. */
fun longPressRepeatDelay(numberOfRepeats: Int): Duration = maxOf(
    MINIMUM_LONG_PRESS_REPEAT_DELAY,
    INITIAL_LONG_PRESS_REPEAT_DELAY * LONG_PRESS_ACCELERATION.pow(numberOfRepeats),
)
