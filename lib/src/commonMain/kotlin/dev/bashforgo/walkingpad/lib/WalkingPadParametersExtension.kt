package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parametersQuery
import dev.bashforgo.walkingpad.lib.frames.parseParameters
import dev.bashforgo.walkingpad.lib.model.Parameters
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.withTimeoutOrNull

private val REPLY_TIMEOUT = 3.seconds

/** Asks the connected treadmill for its [Parameters]. Read-only. */
public suspend fun WalkingPad.parameters(): Parameters = exchangeParameters(parametersQuery)

// The treadmill answers the query and every parameter write with its parameters.
internal suspend fun WalkingPad.exchangeParameters(request: ByteArray): Parameters =
    withTimeoutOrNull(REPLY_TIMEOUT) {
        replies.onSubscription { write(request) }.mapNotNull(::parseParameters).first()
    } ?: error("No parameters reply within $REPLY_TIMEOUT")
