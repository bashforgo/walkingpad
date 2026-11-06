package dev.bashforgo.walkingpad.lib.testing

import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.utilities.hex

/** The [Status] in an `A2` [frame], such as one in `KnownValues.kt`. */
@TestOnly
public fun statusOf(frame: ByteArray): Status =
    requireNotNull(parseStatus(frame)) { "Not a status frame: ${hex(frame)}" }
