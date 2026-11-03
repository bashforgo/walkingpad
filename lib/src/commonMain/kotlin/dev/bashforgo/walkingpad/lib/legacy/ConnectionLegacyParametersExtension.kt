package dev.bashforgo.walkingpad.lib.legacy

import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.exchange
import dev.bashforgo.walkingpad.lib.frames.legacyParameterRequest
import dev.bashforgo.walkingpad.lib.frames.parseParameters
import dev.bashforgo.walkingpad.lib.model.Parameters

/**
 * Sets [parameter] to [value] with the legacy parameter command and returns the [Parameters] the
 * treadmill replies with, which already hold the new value. The treadmill beeps. Fails without
 * sending anything if [value] has no code or doesn't fit in a frame.
 */
public suspend fun <T> Connection.setLegacyParameter(
    parameter: LegacyParameter<T>,
    value: T,
): Reply<Parameters> = exchange(legacyParameterRequest(parameter, value), ::parseParameters)
