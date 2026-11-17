package dev.bashforgo.walkingpad.lib.testing

import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits

/** [SpeedSettingLimits] from each setting's [Limits], as if read from the treadmill. */
@TestOnly
public fun speedSettingLimitsOf(
    maximumSpeed: Limits,
    maximumWalkingSpeed: Limits,
    startupSpeed: Limits,
): SpeedSettingLimits = SpeedSettingLimits(maximumSpeed, maximumWalkingSpeed, startupSpeed)
