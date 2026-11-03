package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Status

/**
 * Polls the treadmill once and returns its [Status]. Read-only; the poll waits behind belt control
 * and settings. For a live view, call it in a loop. A loop that should outlast a silent link
 * skips a [Reply.NoReply], so requests keep going out and [link] notices the silence.
 */
public suspend fun Connection.status(): Reply<Status> = exchangeStatus(statusRequest)

/** Sends [request] and returns the [Status] the treadmill replies with. */
internal suspend fun Connection.exchangeStatus(request: Request): Reply<Status> =
    exchange(request, ::parseStatus)
