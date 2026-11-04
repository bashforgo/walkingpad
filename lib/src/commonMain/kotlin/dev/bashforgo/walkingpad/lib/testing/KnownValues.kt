package dev.bashforgo.walkingpad.lib.testing

import dev.bashforgo.walkingpad.lib.Property

// Values captured from the treadmill, as it sends them, for building replies in tests.

/** A [Property.VOLTAGE] value captured while walking: 159. */
@TestOnly
public val walkingVoltage: List<Byte> = listOf(0x9F.toByte())
