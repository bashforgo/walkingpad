package dev.bashforgo.walkingpad.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.material3.borderStroke
import dev.bashforgo.walkingpad.app.ui.material3.containerColor
import kotlinx.coroutines.launch

/**
 * A button that calls [onTap] on a tap, and [onLongPress] once at the long-press timeout; then
 * [onLongPressRelease] once let go, also when the finger slides off. Disabled mid-press, it calls
 * neither. [onLongPressChange] tells when a long press starts and ends, in either case. It looks
 * like an unselected `SegmentedButton`; while long-pressed, it takes a selected one's colors and
 * shrinks a little. [longPressDescription] offers the long press to accessibility services.
 * Without [onTap], it's long-press-only: a tap shakes it and buzzes a rejection, and accessibility
 * services get no click.
 */
@Composable
fun LongPressButton(
    onTap: (() -> Unit)?,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    longPressDescription: String? = null,
    onLongPressRelease: () -> Unit = {},
    onLongPressChange: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnLongPressRelease by rememberUpdatedState(onLongPressRelease)
    val currentOnLongPressChange by rememberUpdatedState(onLongPressChange)
    var isLongPressed by remember { mutableStateOf(false) }
    val hapticFeedback = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val shakeOffset = remember { Animatable(0.dp, Dp.VectorConverter) }

    /** A tap without an action shakes the button and buzzes a rejection. */
    fun tap() {
        val action = currentOnTap
        if (action == null) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.Reject)
            coroutineScope.launch { shakeOffset.animateTo(0.dp, SHAKE_ANIMATION) }
        } else {
            action()
        }
    }

    val colors = SegmentedButtonDefaults.colors()

    /**
     * Only the long press animates: fading to the translucent disabled color flashes on the way.
     * The selected fill fades in by its alpha: a fade from the transparent unselected fill would
     * pass through a darker color.
     */
    val selectedAlpha by animateFloatAsState(if (isLongPressed) 1f else 0f)
    val contentColor by animateColorAsState(
        if (isLongPressed) colors.activeContentColor else colors.inactiveContentColor,
    )
    val scale by animateFloatAsState(if (isLongPressed) LONG_PRESSED_SCALE else 1f)
    Surface(
        modifier = modifier
            .graphicsLayer {
                translationX = shakeOffset.value.toPx()
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .buttonSemantics(
                enabled,
                onTap,
                onLongPress = { currentOnLongPress() },
                longPressDescription,
            )
            .then(
                if (enabled) {
                    Modifier.longPressGestures(
                        interactionSource,
                        onTap = ::tap,
                        onLongPress = { currentOnLongPress() },
                        onLongPressRelease = { currentOnLongPressRelease() },
                        onLongPressChange = { isLongPressing ->
                            isLongPressed = isLongPressing
                            currentOnLongPressChange(isLongPressing)
                        },
                    )
                } else {
                    Modifier
                },
            )
            .indication(interactionSource, ripple()),
        shape = shape,
        color = colors.containerColor(enabled, selectedAlpha),
        contentColor = if (enabled) contentColor else colors.disabledInactiveContentColor,
        border = colors.borderStroke(enabled, isLongPressed),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

private const val LONG_PRESSED_SCALE = 0.95f

/** A side-to-side shake, fading out, that ends back at rest. */
private val SHAKE_ANIMATION = keyframes {
    durationMillis = 400
    (-12).dp at 50
    12.dp at 125
    (-8).dp at 200
    8.dp at 275
    (-4).dp at 350
}

/** The gestures replace clickable, so the button states its role and actions itself. */
private fun Modifier.buttonSemantics(
    enabled: Boolean,
    onTap: (() -> Unit)?,
    onLongPress: () -> Unit,
    longPressDescription: String?,
): Modifier = semantics {
    role = Role.Button
    if (onTap != null) {
        onClick {
            onTap()
            true
        }
    }
    if (longPressDescription != null) {
        onLongClick(longPressDescription) {
            onLongPress()
            true
        }
    }
    if (!enabled) disabled()
}

/**
 * Its callbacks read the latest state, so it never restarts. A long press also ends when the
 * gestures are dropped mid-press, as on disabling.
 */
private fun Modifier.longPressGestures(
    interactionSource: MutableInteractionSource,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onLongPressRelease: () -> Unit,
    onLongPressChange: (Boolean) -> Unit,
): Modifier = pointerInput(Unit) {
    var isLongPressed = false
    detectTapGestures(
        onPress = { offset ->
            val press = PressInteraction.Press(offset)
            interactionSource.emit(press)
            try {
                val end = if (tryAwaitRelease()) {
                    PressInteraction.Release(press)
                } else {
                    PressInteraction.Cancel(press)
                }
                interactionSource.emit(end)
                if (isLongPressed) onLongPressRelease()
            } finally {
                if (isLongPressed) {
                    isLongPressed = false
                    onLongPressChange(false)
                }
            }
        },
        onLongPress = {
            isLongPressed = true
            onLongPressChange(true)
            onLongPress()
        },
        onTap = { onTap() },
    )
}

@PreviewLightDark
@Composable
private fun LongPressButtonPreview() = Theme {
    Surface {
        LongPressButton(
            onTap = {},
            onLongPress = {},
            modifier = Modifier.size(120.dp),
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null)
        }
    }
}
