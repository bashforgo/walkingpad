package dev.bashforgo.walkingpad.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R

/**
 * A button that calls [onTap] on a tap, and [onLongPress] once at the long-press timeout; then
 * [onLongPressRelease] once let go, also when the finger slides off. Disabled mid-press, it calls
 * neither. [onLongPressChange] tells when a long press starts and ends, in either case; while
 * long-pressed, it turns primary and shrinks a little. [onLongPressLabel] offers the long press to
 * accessibility services.
 */
@Composable
fun LongPressButton(
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    onLongPressLabel: String? = null,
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
    val colors = if (isLongPressed) {
        ButtonDefaults.buttonColors()
    } else {
        ButtonDefaults.filledTonalButtonColors()
    }

    /**
     * Only the long press animates: fading to the translucent disabled color flashes on the way.
     */
    val containerColor by animateColorAsState(colors.containerColor)
    val contentColor by animateColorAsState(colors.contentColor)
    val scale by animateFloatAsState(if (isLongPressed) LONG_PRESSED_SCALE else 1f)
    Surface(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .buttonSemantics(
                enabled,
                onTap = { currentOnTap() },
                onLongPress = { currentOnLongPress() },
                onLongPressLabel,
            )
            .then(
                if (enabled) {
                    Modifier.longPressGestures(
                        interactionSource,
                        onTap = { currentOnTap() },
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
        color = if (enabled) containerColor else colors.disabledContainerColor,
        contentColor = if (enabled) contentColor else colors.disabledContentColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

private const val LONG_PRESSED_SCALE = 0.95f

/** The gestures replace clickable, so the button states its role and actions itself. */
private fun Modifier.buttonSemantics(
    enabled: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onLongPressLabel: String?,
): Modifier = semantics {
    role = Role.Button
    onClick {
        onTap()
        true
    }
    if (onLongPressLabel != null) {
        onLongClick(onLongPressLabel) {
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
    LongPressButton(
        onTap = {},
        onLongPress = {},
        modifier = Modifier.size(120.dp),
    ) {
        Text(
            stringResource(R.string.treadmill_faster_label),
            Modifier.padding(16.dp),
            style = MaterialTheme.typography.displayMedium,
        )
    }
}
