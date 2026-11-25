package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.LongPressButton
import dev.bashforgo.walkingpad.app.ui.PopupAbove
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewNormal
import kotlin.math.pow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SELECTED_SPEED_HIDE_DELAY = 1.seconds

/**
 * Speed +/-. A tap steps the speed; a long press steps the target speed ever faster
 * ([longPressRepeatDelay]) and sends it on release. The [SelectedSpeed] floats above the button
 * pressed while it's long-pressed and for 1 s after a tap or a release; a press on the other one
 * takes it over. The speed callbacks return whether the new speed is at a limit, for a stronger
 * haptic.
 */
@Composable
fun SpeedButtons(
    treadmillView: TreadmillView.Normal,
    enabled: Boolean,
    onStepSpeed: (Int) -> Boolean,
    onStepTargetSpeed: (Int) -> Boolean,
    onSendTargetSpeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    fun pressed(isAtLimit: Boolean) = hapticFeedback.performHapticFeedback(
        if (isAtLimit) HapticFeedbackType.LongPress else HapticFeedbackType.VirtualKey,
    )
    var popupOwner by remember { mutableStateOf<SpeedDirection?>(null) }
    var longPressedButton by remember { mutableStateOf<SpeedDirection?>(null) }
    val scope = rememberCoroutineScope()
    var hidePopupJob by remember { mutableStateOf<Job?>(null) }

    /** Called from the press's own callbacks, so it shows without a gap. */
    fun showPopup(owner: SpeedDirection) {
        hidePopupJob?.cancel()
        popupOwner = owner
    }
    fun hidePopupLater() {
        hidePopupJob?.cancel()
        hidePopupJob = scope.launch {
            delay(SELECTED_SPEED_HIDE_DELAY)
            popupOwner = null
        }
    }
    // The steps after onLongPress's first; checked before each, so none comes after the release.
    LaunchedEffect(longPressedButton) {
        val direction = longPressedButton ?: return@LaunchedEffect
        repeat(Int.MAX_VALUE) { numberOfRepeats ->
            delay(longPressRepeatDelay(numberOfRepeats))
            if (longPressedButton != direction) return@LaunchedEffect
            pressed(onStepTargetSpeed(direction.numberOfSteps))
        }
    }

    @Composable
    fun RowScope.SpeedButton(direction: SpeedDirection) {
        val description = stringResource(direction.descriptionStringId)
        LongPressButton(
            onTap = {
                pressed(onStepSpeed(direction.numberOfSteps))
                showPopup(direction)
                hidePopupLater()
            },
            onLongPress = { pressed(onStepTargetSpeed(direction.numberOfSteps)) },
            modifier = Modifier
                .weight(1f)
                .height(BELT_BUTTON_HEIGHT)
                .semantics { contentDescription = description },
            enabled = enabled,
            onLongPressRelease = onSendTargetSpeed,
            onLongPressChange = { isLongPressing ->
                longPressedButton = if (isLongPressing) direction else null
                if (isLongPressing) showPopup(direction) else hidePopupLater()
            },
        ) {
            Text(
                stringResource(direction.labelStringId),
                style = MaterialTheme.typography.displayMedium,
            )
            val selectedSpeed = treadmillView.selectedSpeed
            if (popupOwner == direction && selectedSpeed != null) {
                PopupAbove(Modifier.padding(bottom = Spacing.Medium)) {
                    SelectedSpeed(selectedSpeed, treadmillView.readoutValues.unitSystem)
                }
            }
        }
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        SpeedButton(SpeedDirection.SLOWER)
        SpeedButton(SpeedDirection.FASTER)
    }
}

/**
 * A speed button: the steps it moves the speed, its [labelStringId] and its
 * [descriptionStringId].
 */
private enum class SpeedDirection(
    val numberOfSteps: Int,
    @StringRes val labelStringId: Int,
    @StringRes val descriptionStringId: Int,
) {
    SLOWER(-1, R.string.treadmill_slower_label, R.string.treadmill_slower),
    FASTER(1, R.string.treadmill_faster_label, R.string.treadmill_faster),
}

@PreviewLightDark
@Composable
private fun SpeedButtonsPreview() = Theme {
    Surface {
        SpeedButtons(
            previewNormal,
            enabled = true,
            onStepSpeed = { false },
            onStepTargetSpeed = { false },
            onSendTargetSpeed = {},
        )
    }
}

private val INITIAL_LONG_PRESS_REPEAT_DELAY = 200.milliseconds
private val MINIMUM_LONG_PRESS_REPEAT_DELAY = 30.milliseconds
private const val LONG_PRESS_ACCELERATION = 0.85

/** The delay after [numberOfRepeats] repeats of a long press: shorter the longer it lasts. */
internal fun longPressRepeatDelay(numberOfRepeats: Int): Duration = maxOf(
    MINIMUM_LONG_PRESS_REPEAT_DELAY,
    INITIAL_LONG_PRESS_REPEAT_DELAY * LONG_PRESS_ACCELERATION.pow(numberOfRepeats),
)
