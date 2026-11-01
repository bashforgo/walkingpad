package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.extensions.fromBoolean
import dev.bashforgo.walkingpad.lib.extensions.fromBytes
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Handrail
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val CENTI_KCAL_PER_KCAL = 100.0

/**
 * A value the treadmill reports by ID (read with `B1`, reported in `B2`),
 * decoded as [T]. The entries are in the companion object, e.g. [Property.SPEED]. Those that can
 * be set are [WritableProperty]s.
 */
public open class Property<out T> internal constructor(
    /** The entry's name, e.g. `SPEED`. */
    public val name: String,
    internal val id: UInt,
    internal val length: Int,
    internal val decode: (List<Byte>) -> T
) {
    override fun toString(): String = name

    public companion object {
        /** Set with `WalkingPad.setMode`. */
        public val MODE: Property<Mode> =
            Property("MODE", 0x01u, 1, decode = { Mode.fromCode(UInt.fromBytes(it)) })

        /** Distance in the current workout. */
        public val DISTANCE: Property<Distance> = Property(
            "DISTANCE",
            0x02u,
            2,
            decode = { Distance.fromTensOfMeters(UInt.fromBytes(it)) }
        )

        /**
         * The readouts shown on the console. Can be set to at least one.
         * None is refused: it's untried, and the treadmill keeps it after a
         * power cycle.
         */
        public val PANEL: WritableProperty<Set<PanelReadout>> = WritableProperty(
            "PANEL",
            0x03u,
            1,
            decode = { PanelReadout.fromBitmask(UInt.fromBytes(it)) },
            encode = {
                require(it.isNotEmpty()) { "The panel needs at least one readout" }
                PanelReadout.toBitmask(it)
            }
        )

        /** The remote button pressed. */
        public val REMOTE_KEY: Property<RemoteKey> = Property(
            "REMOTE_KEY",
            0x04u,
            2,
            decode = { RemoteKey.fromCode(UInt.fromBytes(it)) }
        )

        /** Goal, raw. */
        public val TARGET: Property<UInt> =
            Property("TARGET", 0x05u, 4, decode = UInt::fromBytes)

        /** Tutorial step, raw code (0 begin … 7 finish). */
        public val TUTORIAL: Property<UInt> =
            Property("TUTORIAL", 0x06u, 1, decode = UInt::fromBytes)

        /**
         * Top walking speed (handrail down).
         * Inferred: it stays the same whichever way the handrail is. With the handrail down, the
         * treadmill caps belt speeds there. Unchecked: can be set from 0 to 25.5 km/h;
         * keep it within `WalkingPad.speedSettingLimits`.
         */
        public val MAX_WALKING_SPEED: WritableProperty<Speed> = WritableProperty(
            "MAX_WALKING_SPEED",
            0x07u,
            1,
            decode = Speed::fromBytes,
            encode = Speed::toCode
        )

        /** Meaning unknown, raw. Often left out of replies. */
        public val INITIAL: Property<UInt> =
            Property("INITIAL", 0x08u, 1, decode = UInt::fromBytes)

        /** The belt state. */
        public val BELT_STATE: Property<BeltState> = Property(
            "BELT_STATE",
            0x09u,
            1,
            decode = { BeltState.fromCode(UInt.fromBytes(it)) }
        )

        /** Steps in the current workout. Often left out of big reads. */
        public val STEPS: Property<UInt> =
            Property("STEPS", 0x0Au, 2, decode = UInt::fromBytes)

        /** Calories in the current workout, kcal (sent in 0.01 kcal). */
        public val CALORIES: Property<Double> = Property(
            "CALORIES",
            0x0Bu,
            3,
            decode = { UInt.fromBytes(it).toDouble() / CENTI_KCAL_PER_KCAL }
        )

        /** The belt speed. Set with `WalkingPad.setSpeed`. */
        public val SPEED: Property<Speed> =
            Property("SPEED", 0x0Cu, 1, decode = Speed::fromBytes)

        /** Time in the current workout. */
        public val TIME: Property<Duration> =
            Property("TIME", 0x0Du, 2, decode = { UInt.fromBytes(it).toLong().seconds })

        /** Steps per minute. */
        public val CADENCE: Property<UInt> =
            Property("CADENCE", 0x0Eu, 1, decode = UInt::fromBytes)

        /** Beats per minute. */
        public val HEART_RATE: Property<UInt> =
            Property("HEART_RATE", 0x0Fu, 1, decode = UInt::fromBytes)

        /** While it is on, the treadmill ignores the remote and the start/stop toggle. */
        public val CHILD_LOCK: WritableProperty<Boolean> =
            WritableProperty(
                "CHILD_LOCK",
                0x10u,
                1,
                decode = Boolean::fromBytes,
                encode = UInt::fromBoolean
            )

        /**
         * The speed the belt ramps to when it starts. Unchecked: can be set from 0 to 25.5 km/h;
         * keep it within `WalkingPad.speedSettingLimits`.
         */
        public val STARTUP_SPEED: WritableProperty<Speed> = WritableProperty(
            "STARTUP_SPEED",
            0x11u,
            1,
            decode = Speed::fromBytes,
            encode = Speed::toCode
        )

        /**
         * How strongly the belt follows the user in [Mode.AUTO]. Can be set to
         * [Sensitivity.WRITABLE] only.
         */
        public val SENSITIVITY: WritableProperty<Sensitivity> = WritableProperty(
            "SENSITIVITY",
            0x12u,
            1,
            decode = { Sensitivity.fromCode(UInt.fromBytes(it)) },
            encode = Sensitivity::writableCode
        )

        /** How the belt is started. Can be set to [StartupType.WRITABLE] only. */
        public val STARTUP_TYPE: WritableProperty<StartupType> = WritableProperty(
            "STARTUP_TYPE",
            0x13u,
            1,
            decode = { StartupType.fromCode(UInt.fromBytes(it)) },
            encode = StartupType::writableCode
        )

        /** Raw fault code. */
        public val ERROR_CODE: Property<UInt> =
            Property("ERROR_CODE", 0x14u, 1, decode = UInt::fromBytes)

        public val HANDRAIL: Property<Handrail> =
            Property("HANDRAIL", 0x15u, 1, decode = { Handrail.fromCode(UInt.fromBytes(it)) })

        /**
         * Version of the treadmill's controller firmware. Probably the same number as
         * [DeviceInfo.firmwareVersion].
         */
        public val MCU_VERSION: Property<UInt> =
            Property("MCU_VERSION", 0x16u, 2, decode = UInt::fromBytes)

        /** The units the console shows. Can be set to [UnitSystem.WRITABLE] only. */
        public val UNIT_SYSTEM: WritableProperty<UnitSystem> = WritableProperty(
            "UNIT_SYSTEM",
            0x17u,
            1,
            decode = { UnitSystem.fromCode(UInt.fromBytes(it)) },
            encode = UnitSystem::writableCode
        )

        /**
         * Top speed. With the handrail up, the treadmill caps belt speeds there.
         * Unchecked: can be set from 0 to 25.5 km/h; keep it within
         * `WalkingPad.speedSettingLimits`.
         */
        public val MAX_SPEED: WritableProperty<Speed> = WritableProperty(
            "MAX_SPEED",
            0x18u,
            1,
            decode = Speed::fromBytes,
            encode = Speed::toCode
        )

        /**
         * On the clock the device info request sets (UTC). Likely the current or last workout's
         * start time.
         */
        public val RECORD_ID: Property<Instant> = Property(
            "RECORD_ID",
            0x19u,
            4,
            decode = { Instant.fromEpochSeconds(UInt.fromBytes(it).toLong()) }
        )

        public val ASCENSION: Property<Boolean> =
            Property("ASCENSION", 0x1Au, 1, decode = Boolean::fromBytes)

        /** Raw; unit unknown. */
        public val VOLTAGE: Property<UInt> =
            Property("VOLTAGE", 0x1Bu, 1, decode = UInt::fromBytes)

        /** Motor current, raw; unit unknown. 0 while the belt stands still. */
        public val ELECTRIC_CURRENT: Property<UInt> =
            Property("ELECTRIC_CURRENT", 0x1Cu, 1, decode = UInt::fromBytes)

        /** Reading only: writing it could brick the treadmill. */
        public val BOOT_LOGO: Property<Boolean> =
            Property("BOOT_LOGO", 0x1Du, 1, decode = Boolean::fromBytes)

        /** Stop when nobody is on the belt. */
        public val NO_LOAD_STOP: WritableProperty<Boolean> =
            WritableProperty(
                "NO_LOAD_STOP",
                0x1Eu,
                1,
                decode = Boolean::fromBytes,
                encode = UInt::fromBoolean
            )

        // Left out on purpose: boot logo data, 0xFC–0xFF. The treadmill
        // doesn't return it when asked, so its length can't be checked. Writing it could brick
        // the treadmill.

        /** Every property, in ID order. */
        public val entries: List<Property<*>> = listOf(
            MODE, DISTANCE, PANEL, REMOTE_KEY, TARGET, TUTORIAL, MAX_WALKING_SPEED, INITIAL,
            BELT_STATE, STEPS, CALORIES, SPEED, TIME, CADENCE, HEART_RATE, CHILD_LOCK,
            STARTUP_SPEED, SENSITIVITY, STARTUP_TYPE, ERROR_CODE, HANDRAIL, MCU_VERSION,
            UNIT_SYSTEM, MAX_SPEED, RECORD_ID, ASCENSION, VOLTAGE, ELECTRIC_CURRENT, BOOT_LOGO,
            NO_LOAD_STOP
        )

        /** The entry with this [id], or null if there is none. */
        internal fun fromId(id: UInt): Property<*>? = entries.firstOrNull { it.id == id }
    }
}

/** Property values as sent: each property's value bytes, not yet decoded. */
internal typealias RawPropertyValues = Map<Property<*>, List<Byte>>

/** Values read from the treadmill, by [Property]. A property it didn't report is missing. */
public class PropertyValues internal constructor(private val raw: RawPropertyValues) {
    /** The properties that have a value. */
    public val properties: Set<Property<*>> get() = raw.keys

    /** The decoded value of [property], or null if the treadmill didn't report it. */
    public operator fun <T> get(property: Property<T>): T? = raw[property]?.let(property.decode)

    override fun equals(other: Any?): Boolean = other is PropertyValues && raw == other.raw

    override fun hashCode(): Int = raw.hashCode()

    override fun toString(): String = properties.joinToString(prefix = "{", postfix = "}") {
        "$it=${get(it)}"
    }
}
