package dev.bashforgo.walkingpad.lib.model

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.enums.enumEntries

private val logger = KotlinLogging.logger {}

/** The entry of [E] whose [codes] hold [code], or [unknown] (logged as a warning) if none does. */
internal inline fun <reified E : Enum<E>> entryOf(
    code: UInt,
    unknown: E,
    codes: (E) -> Set<UInt>,
): E = enumEntries<E>().firstOrNull { entry -> code in codes(entry) }
    ?: unknown.also { logger.warn { "Unknown ${E::class.simpleName} code $code" } }

/** The code of [entry], whose [codes] hold exactly one; fails if [entry] isn't in [writable]. */
internal fun <E : Enum<E>> writableCodeOf(
    entry: E,
    writable: Set<E>,
    codes: (E) -> Set<UInt>,
): UInt {
    require(entry in writable) { "Can't set ${entry::class.simpleName} $entry" }
    return codes(entry).single()
}
