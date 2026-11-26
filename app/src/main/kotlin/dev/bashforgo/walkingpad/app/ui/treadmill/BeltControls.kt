package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.ui.AnimatedPresence
import dev.bashforgo.walkingpad.app.ui.PopupAbove
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewSpeed
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem

val BELT_BUTTON_HEIGHT = 120.dp

/** A third of [BELT_BUTTON_HEIGHT], as Material's extra large button has its icon. */
val BELT_ICON_SIZE = 40.dp

/**
 * Speed -, start/stop and speed + for a treadmill out of standby, side by side, looking like one
 * segmented button: they overlap by a border's width, so neighbors share one border. A press on
 * -/+ sends immediately; long-pressed, it moves the target speed and sends it on release. The
 * [selectedSpeed], in [unitSystem]'s unit, floats centered above the buttons while either is
 * pressed and for 1 s after ([SelectedSpeedVisibility]). The speed callbacks return whether the
 * new speed is at a limit, for a stronger haptic. Holding start/stop powers the treadmill off.
 * Each second of the countdown climbs from behind the buttons ([CountdownNumber], drawn first and
 * sized by them, so it takes no space of its own), only while [enabled]: a last-seen countdown is
 * no countdown, and would play again on a rotation. The cooldown and the safety pin out are labeled
 * above the buttons ([StartStopButtonState.labelStringId]), as start/stop shows neither. None
 * takes a press unless [enabled]; -/+ only where [canChangeSpeed], start/stop only where
 * [StartStopButtonState.canPress].
 */
@Composable
fun BeltControls(
    startStopButtonState: StartStopButtonState,
    canChangeSpeed: Boolean,
    selectedSpeed: Speed?,
    unitSystem: UnitSystem,
    enabled: Boolean,
    onStepSpeed: (Int) -> Boolean,
    onStepTargetSpeed: (Int) -> Boolean,
    onSendTargetSpeed: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onPowerOff: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedSpeedVisibility = rememberSelectedSpeedVisibility()
    Column(modifier) {
        AnimatedPresence(
            startStopButtonState.labelStringId,
            Modifier.align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(bottom = Spacing.Medium),
        ) { stringId ->
            PanelText(
                stringResource(stringId),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFeatureSettings = PanelFontFeature.SMALL_CAPS.tag,
                ),
            )
        }
        Box {
            CountdownNumber(
                (startStopButtonState as? StartStopButtonState.Countdown)
                    ?.numberOfSecondsToStart
                    ?.takeIf { enabled },
                Modifier.matchParentSize().wrapContentSize(unbounded = true),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(-SegmentedButtonDefaults.BorderWidth),
            ) {
                @Composable
                fun SpeedButtonAt(index: Int, direction: SpeedDirection) = SpeedButton(
                    direction,
                    enabled = enabled && canChangeSpeed,
                    onStepSpeed,
                    onStepTargetSpeed,
                    onSendTargetSpeed,
                    selectedSpeedVisibility,
                    SegmentedButtonDefaults.itemShape(index, NUMBER_OF_BELT_BUTTONS),
                    Modifier.weight(1f),
                )
                SpeedButtonAt(0, SpeedDirection.SLOWER)
                StartStopButton(
                    startStopButtonState,
                    enabled = enabled && startStopButtonState.canPress,
                    onStart,
                    onStop,
                    onPowerOff,
                    SegmentedButtonDefaults.itemShape(1, NUMBER_OF_BELT_BUTTONS),
                    Modifier.weight(1f),
                )
                SpeedButtonAt(2, SpeedDirection.FASTER)
            }
            if (selectedSpeedVisibility.isShown && selectedSpeed != null) {
                PopupAbove(Modifier.padding(bottom = Spacing.Medium)) {
                    SelectedSpeed(selectedSpeed, unitSystem)
                }
            }
        }
    }
}

/** The belt buttons side by side: slower, start/stop, faster. */
private const val NUMBER_OF_BELT_BUTTONS = 3

@Composable
private fun BeltControlsPreview(startStopButtonState: StartStopButtonState) = Theme {
    Surface {
        BeltControls(
            startStopButtonState,
            canChangeSpeed = true,
            previewSpeed,
            UnitSystem.METRIC,
            enabled = true,
            onStepSpeed = { false },
            onStepTargetSpeed = { false },
            onSendTargetSpeed = {},
            onStart = {},
            onStop = {},
            onPowerOff = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun RunningPreview() = BeltControlsPreview(StartStopButtonState.Stop)

@PreviewLightDark
@Composable
private fun CooldownPreview() = BeltControlsPreview(StartStopButtonState.Cooldown)

@PreviewLightDark
@Composable
private fun SafetyPinOutPreview() = BeltControlsPreview(StartStopButtonState.SafetyPinOut)
