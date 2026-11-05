package dev.bashforgo.walkingpad.lib.testing

import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits

/** [SpeedSettingLimits] from each setting's [Limits], as if read from the treadmill. */
@TestOnly
public fun speedSettingLimitsOf(
    maxSpeed: Limits,
    maxWalkingSpeed: Limits,
    startupSpeed: Limits,
): SpeedSettingLimits = SpeedSettingLimits(maxSpeed, maxWalkingSpeed, startupSpeed)
