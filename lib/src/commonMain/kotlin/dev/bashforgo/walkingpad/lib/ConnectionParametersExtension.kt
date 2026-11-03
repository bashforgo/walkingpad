package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parametersRequest
import dev.bashforgo.walkingpad.lib.frames.parseParameters
import dev.bashforgo.walkingpad.lib.model.Parameters

/** Asks the connected treadmill for its [Parameters]. Read-only. */
public suspend fun Connection.parameters(): Reply<Parameters> =
    exchange(parametersRequest, ::parseParameters)
