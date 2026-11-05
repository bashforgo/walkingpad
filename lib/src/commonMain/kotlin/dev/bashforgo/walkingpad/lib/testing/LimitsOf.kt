package dev.bashforgo.walkingpad.lib.testing

import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed

/** [Limits] from [minimumSpeed] to [maximumSpeed], as if the treadmill had reported them. */
@TestOnly
public fun limitsOf(minimumSpeed: Speed, maximumSpeed: Speed): Limits =
    Limits(minimumSpeed, maximumSpeed)
