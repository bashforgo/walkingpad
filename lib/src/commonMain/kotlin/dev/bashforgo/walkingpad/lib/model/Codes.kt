package dev.bashforgo.walkingpad.lib.model

import kotlin.enums.enumEntries

/** The entry of [E] whose [codes] hold [code], or [unknown] if none does. */
internal inline fun <reified E : Enum<E>> entryOf(
    code: UInt,
    unknown: E,
    codes: (E) -> Set<UInt>,
): E = enumEntries<E>().firstOrNull { entry -> code in codes(entry) } ?: unknown

/** The code of [entry], whose [codes] hold exactly one; fails if [entry] isn't in [writable]. */
internal fun <E : Enum<E>> writableCodeOf(
    entry: E,
    writable: Set<E>,
    codes: (E) -> Set<UInt>,
): UInt {
    require(entry in writable) { "Can't set ${entry::class.simpleName} $entry" }
    return codes(entry).single()
}
