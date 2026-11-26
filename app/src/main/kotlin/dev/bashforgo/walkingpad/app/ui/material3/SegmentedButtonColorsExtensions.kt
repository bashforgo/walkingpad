package dev.bashforgo.walkingpad.app.ui.material3

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.ui.graphics.compositeOver

/**
 * A `SegmentedButton`'s fill: the unselected one, with the selected one over it at
 * [selectedAlpha], if [enabled].
 */
fun SegmentedButtonColors.containerColor(enabled: Boolean, selectedAlpha: Float) = if (enabled) {
    activeContainerColor.copy(alpha = selectedAlpha).compositeOver(inactiveContainerColor)
} else {
    disabledInactiveContainerColor
}

/** A `SegmentedButton`'s border: a selected one's where [isSelected], if [enabled]. */
fun SegmentedButtonColors.borderStroke(enabled: Boolean, isSelected: Boolean): BorderStroke =
    SegmentedButtonDefaults.borderStroke(
        when {
            !enabled -> disabledInactiveBorderColor
            isSelected -> activeBorderColor
            else -> inactiveBorderColor
        },
    )
