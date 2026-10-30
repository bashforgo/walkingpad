package dev.bashforgo.walkingpad.treadmill

import com.juul.kable.Advertisement

/** A scanned device that advertises the WalkingPad service. */
public class Candidate internal constructor(internal val advertisement: Advertisement) {
    public val name: String? get() = advertisement.name
    public val identifier: String get() = "${advertisement.identifier}"

    /** MAC address as `AA:BB:CC:DD:EE:FF`, if the advertisement carries it. */
    public val macAddress: String? get() = advertisement.manufacturerData?.let(::macAddress)
    public val rssi: Int get() = advertisement.rssi

    override fun toString(): String = "Candidate(name=$name, macAddress=$macAddress, rssi=$rssi)"
}
