package dev.bashforgo.walkingpad.treadmill

import com.juul.kable.ManufacturerData

private const val MAC_BYTES = 6
private const val COMPANY_CODE_BYTES = 2

/**
 * The treadmill puts its MAC address in the manufacturer data: the little-endian "company
 * identifier" holds the first two bytes and the data the other four. Confirmed by scanning the
 * user's treadmill, whose BlueZ path showed the same address.
 */
internal fun macAddress(manufacturerData: ManufacturerData): String? = with(manufacturerData) {
    val companyBytes =
        ByteArray(COMPANY_CODE_BYTES) { (code shr (Byte.SIZE_BITS * it)).toByte() }
    (companyBytes + data)
        .takeIf { it.size == MAC_BYTES }
        ?.joinToString(":") { it.toUByte().toHexString().uppercase() }
}
