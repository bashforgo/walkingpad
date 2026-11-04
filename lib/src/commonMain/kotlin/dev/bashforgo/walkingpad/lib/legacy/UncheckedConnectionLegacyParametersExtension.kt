package dev.bashforgo.walkingpad.lib.legacy

import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.exchange
import dev.bashforgo.walkingpad.lib.frames.legacyParameterRequest
import dev.bashforgo.walkingpad.lib.frames.legacyParametersRequest
import dev.bashforgo.walkingpad.lib.frames.parseLegacyParameters
import dev.bashforgo.walkingpad.lib.unchecked.UncheckedConnection

/**
 * Asks the connected treadmill for its [LegacyParameters] with the legacy parameters query.
 * Read-only.
 */
public suspend fun UncheckedConnection.legacyParameters(): Reply<LegacyParameters> =
    connection.exchange(legacyParametersRequest, ::parseLegacyParameters)

/**
 * Sets [parameter] to [value] with the legacy parameter command and returns the
 * [LegacyParameters] the treadmill replies with, which already hold the new value. The treadmill
 * beeps. Fails without sending anything if [value] has no code or doesn't fit in a frame.
 */
public suspend fun <T> UncheckedConnection.setLegacyParameter(
    parameter: LegacyParameter<T>,
    value: T,
): Reply<LegacyParameters> =
    connection.exchange(legacyParameterRequest(parameter, value), ::parseLegacyParameters)
