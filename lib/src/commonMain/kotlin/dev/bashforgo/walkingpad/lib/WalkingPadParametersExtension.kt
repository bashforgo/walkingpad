package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.frames.parametersQuery
import dev.bashforgo.walkingpad.lib.frames.parseParameters
import dev.bashforgo.walkingpad.lib.model.Parameters

/** Asks the connected treadmill for its [Parameters]. Read-only. */
public suspend fun WalkingPad.parameters(): Parameters = exchangeParameters(parametersQuery)

// The treadmill answers the query and every parameter write with its parameters.
internal suspend fun WalkingPad.exchangeParameters(request: Request): Parameters =
    exchange(request, ::parseParameters)
