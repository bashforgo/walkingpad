package dev.bashforgo.walkingpad.lib.legacy

import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.exchangeParameters
import dev.bashforgo.walkingpad.lib.frames.legacyParameterRequest
import dev.bashforgo.walkingpad.lib.model.Parameters

/**
 * Sets [parameter] to [value] with the legacy parameter command and returns the [Parameters] the
 * treadmill answers with, which already hold the new value. The treadmill beeps. Fails without
 * sending anything if [value] has no code or doesn't fit in a frame.
 */
public suspend fun <T> WalkingPad.setLegacyParameter(
    parameter: LegacyParameter<T>,
    value: T
): Parameters = exchangeParameters(legacyParameterRequest(parameter, value))
