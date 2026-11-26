package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R

/** A speed button: the steps it moves the speed, its [iconId] and its [descriptionStringId]. */
enum class SpeedDirection(
    val numberOfSteps: Int,
    @DrawableRes val iconId: Int,
    @StringRes val descriptionStringId: Int,
) {
    SLOWER(-1, R.drawable.ic_remove, R.string.treadmill_slower),
    FASTER(1, R.drawable.ic_add, R.string.treadmill_faster),
}
