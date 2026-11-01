package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parametersQuery
import dev.bashforgo.walkingpad.lib.frames.parseParameters
import dev.bashforgo.walkingpad.lib.model.Parameters

/** Asks the connected treadmill for its [Parameters]. Read-only. */
public suspend fun Connection.parameters(): Parameters =
    exchange(parametersQuery, ::parseParameters)
