package dev.bashforgo.walkingpad.app.ui.settings

import dev.bashforgo.walkingpad.app.treadmill.Phase

/**
 * Whether a settings screen can write: while [isLive], one write at a time, and nothing during
 * the cooldown, as what the treadmill does then is untested.
 */
internal fun canWriteSettings(isLive: Boolean, isWriting: Boolean, phase: Phase?): Boolean {
    val isCooldown = phase == Phase.Cooldown
    return isLive && !isWriting && !isCooldown
}
