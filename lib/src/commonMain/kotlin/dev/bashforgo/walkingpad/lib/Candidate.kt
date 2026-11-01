package dev.bashforgo.walkingpad.lib

import com.juul.kable.Advertisement
import com.juul.kable.ManufacturerData
import dev.bashforgo.walkingpad.lib.utilities.hex

/** A scanned device that advertises the WalkingPad service. */
public class Candidate internal constructor(internal val advertisement: Advertisement) {
    public val name: String? get() = advertisement.name
    public val identifier: String get() = "${advertisement.identifier}"

    /** MAC address as `AA:BB:CC:DD:EE:FF`, if the advertisement carries it. */
    public val macAddress: String? get() = advertisement.manufacturerData?.let(::macAddress)
    public val rssi: Int get() = advertisement.rssi

    override fun toString(): String = "Candidate(name=$name, macAddress=$macAddress, rssi=$rssi)"
}

private const val NUMBER_OF_MAC_BYTES = 6
private const val NUMBER_OF_COMPANY_CODE_BYTES = 2

/**
 * The treadmill puts its MAC address in the manufacturer data: the little-endian "company
 * identifier" holds the first two bytes and the data the other four. Confirmed against the
 * address BlueZ shows.
 */
internal fun macAddress(manufacturerData: ManufacturerData): String? = with(manufacturerData) {
    val companyBytes =
        ByteArray(NUMBER_OF_COMPANY_CODE_BYTES) { index ->
            (code shr (Byte.SIZE_BITS * index)).toByte()
        }
    (companyBytes + data)
        .takeIf { bytes -> bytes.size == NUMBER_OF_MAC_BYTES }
        ?.let { bytes -> hex(bytes, separator = ":") }
}
