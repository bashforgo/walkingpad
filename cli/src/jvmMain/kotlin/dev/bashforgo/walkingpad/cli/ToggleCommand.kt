package dev.bashforgo.walkingpad.cli

import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.toggleStartStop

internal class ToggleCommand :
    ControlCommand(
        "toggle",
        "Start the belt if it's ready in manual mode, stop it if it's running; otherwise send " +
            "nothing."
    ) {
    override suspend fun send(walkingPad: WalkingPad) = report(walkingPad.toggleStartStop())
}
