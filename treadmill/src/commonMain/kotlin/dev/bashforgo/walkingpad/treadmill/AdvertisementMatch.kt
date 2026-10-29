package dev.bashforgo.walkingpad.treadmill

import com.juul.kable.Bluetooth
import kotlin.uuid.Uuid

/**
 * How well a BLE advertisement fits a "Single"-chip (FE00) WalkingPad, judged before connecting.
 *
 * Advertisements often omit FE00, so a matching name also counts, at lower confidence.
 * Confirming the device needs service discovery after connecting.
 *
 * Entries are declared most confident first; callers may rely on this order.
 */
public enum class AdvertisementMatch {
    /** Advertises an FE00/FEE7 service. */
    LIKELY,

    /** Name looks like a KingSmith treadmill. */
    POSSIBLE
}

private val DUAL_CHIP_SERVICES =
    setOf(
        Bluetooth.BaseUuid + 0x1234,
        Bluetooth.BaseUuid + 0x0001_1234,
        Bluetooth.BaseUuid + 0x0002_1234
    )
private val FTMS_SERVICE = Bluetooth.BaseUuid + 0x1826
private val REMOTE_CONTROL_SERVICE = Bluetooth.BaseUuid + 0xfdf0

/** Services of a protocol stack other than the Single chip's. */
private val OTHER_STACK_SERVICES = DUAL_CHIP_SERVICES + FTMS_SERVICE + REMOTE_CONTROL_SERVICE

private val SINGLE_CHIP_SERVICES = setOf(Bluetooth.BaseUuid + 0xfe00, Bluetooth.BaseUuid + 0xfee7)

/** Case-sensitive name fragments the app classifies as dumbbell, spin bike and skipping rope. */
private val NON_TREADMILL_NAME_FRAGMENTS = listOf("KS-Dumbell", "KS-H1", "HM-J-01")

/** Case-insensitive name fragments of the treadmill's advertised name. */
private val TREADMILL_NAME_FRAGMENTS = listOf("walkingpad", "dynamax")

/** Case-insensitive prefix of KingSmith model names. */
private const val KINGSMITH_NAME_PREFIX = "ks-"

/** Returns how well an advertisement fits a WalkingPad, or `null` if it doesn't. */
internal fun matchAdvertisement(
    advertisedName: String?,
    serviceUuids: Collection<Uuid>
): AdvertisementMatch? {
    val name = advertisedName.orEmpty()
    return when {
        advertisesOtherStack(serviceUuids) || hasNonTreadmillName(name) -> null
        advertisesSingleChip(serviceUuids) -> AdvertisementMatch.LIKELY
        hasTreadmillName(name) -> AdvertisementMatch.POSSIBLE
        else -> null
    }
}

private fun advertisesOtherStack(serviceUuids: Collection<Uuid>): Boolean =
    serviceUuids.any { it in OTHER_STACK_SERVICES }

private fun advertisesSingleChip(serviceUuids: Collection<Uuid>): Boolean =
    serviceUuids.any { it in SINGLE_CHIP_SERVICES }

private fun hasNonTreadmillName(name: String): Boolean =
    NON_TREADMILL_NAME_FRAGMENTS.any { it in name }

private fun hasTreadmillName(name: String): Boolean =
    name.startsWith(KINGSMITH_NAME_PREFIX, ignoreCase = true) ||
        TREADMILL_NAME_FRAGMENTS.any { name.contains(it, ignoreCase = true) }
