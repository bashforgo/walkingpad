package dev.bashforgo.walkingpad.cli

import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.toggleStartStop

internal class ToggleCommand :
    ControlCommand(
        "toggle",
        "Send the start/stop toggle: starts a stopped belt, stops a running one. Unchecked."
    ) {
    override suspend fun send(walkingPad: WalkingPad) = walkingPad.toggleStartStop()
}
