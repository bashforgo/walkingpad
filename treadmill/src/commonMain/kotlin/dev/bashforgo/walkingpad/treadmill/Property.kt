package dev.bashforgo.walkingpad.treadmill

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val CENTI_KCAL_PER_KCAL = 100.0

/**
 * A value the treadmill reports by ID (read with `B1`, reported in `B2`),
 * decoded as [T]. The entries are in the companion object, e.g. [Property.SPEED].
 */
public class Property<out T> private constructor(
    /** The entry's name, e.g. `SPEED`. */
    public val name: String,
    internal val id: Int,
    internal val length: Int,
    internal val decode: (List<Byte>) -> T
) {
    override fun toString(): String = name

    public companion object {
        public val MODE: Property<Mode> =
            Property("MODE", 0x01, 1) { Mode.fromCode(it.number().toInt()) }

        /** Distance in the current workout. */
        public val DISTANCE: Property<Distance> = Property("DISTANCE", 0x02, 2) {
            Distance.fromTensOfMeters(it.number().toInt())
        }

        /** The readouts shown on the console. */
        public val PANEL: Property<Set<PanelReadout>> = Property("PANEL", 0x03, 1) {
            PanelReadout.fromBitmask(it.number())
        }

        /** The remote button pressed. */
        public val REMOTE_KEY: Property<RemoteKey> = Property("REMOTE_KEY", 0x04, 2) {
            RemoteKey.fromCode(it.number().toInt())
        }

        /** Goal, raw. */
        public val TARGET: Property<Long> = Property("TARGET", 0x05, 4) { it.number() }

        /** Tutorial step, raw code (0 begin … 7 finish). */
        public val TUTORIAL: Property<Int> = Property("TUTORIAL", 0x06, 1) { it.number().toInt() }

        /**
         * Top walking speed (handrail down).
         * Inferred: it stays the same whichever way the handrail is.
         */
        public val MAX_WALKING_SPEED: Property<Speed> =
            Property("MAX_WALKING_SPEED", 0x07, 1) { it.speed() }

        /** Meaning unknown, raw. Often left out of replies. */
        public val INITIAL: Property<Int> = Property("INITIAL", 0x08, 1) { it.number().toInt() }

        /** The belt state. */
        public val BELT_STATE: Property<BeltState> = Property("BELT_STATE", 0x09, 1) {
            BeltState.fromCode(it.number().toInt())
        }

        /** Steps in the current workout. Often left out of big reads. */
        public val STEPS: Property<Int> = Property("STEPS", 0x0A, 2) { it.number().toInt() }

        /** Calories in the current workout, kcal (sent in 0.01 kcal). */
        public val CALORIES: Property<Double> = Property("CALORIES", 0x0B, 3) {
            it.number() / CENTI_KCAL_PER_KCAL
        }

        public val SPEED: Property<Speed> = Property("SPEED", 0x0C, 1) { it.speed() }

        /** Time in the current workout. */
        public val TIME: Property<Duration> = Property("TIME", 0x0D, 2) { it.number().seconds }

        /** Steps per minute. */
        public val CADENCE: Property<Int> = Property("CADENCE", 0x0E, 1) { it.number().toInt() }

        /** Beats per minute. */
        public val HEART_RATE: Property<Int> =
            Property("HEART_RATE", 0x0F, 1) { it.number().toInt() }

        public val CHILD_LOCK: Property<Boolean> = Property("CHILD_LOCK", 0x10, 1) { it.isOn() }

        /** The speed the belt ramps to when it starts. */
        public val STARTUP_SPEED: Property<Speed> =
            Property("STARTUP_SPEED", 0x11, 1) { it.speed() }

        /** How strongly the belt follows the user in [Mode.AUTO]. */
        public val SENSITIVITY: Property<Sensitivity> =
            Property("SENSITIVITY", 0x12, 1) { Sensitivity.fromCode(it.number().toInt()) }

        public val STARTUP_TYPE: Property<StartupType> =
            Property("STARTUP_TYPE", 0x13, 1) { StartupType.fromCode(it.number().toInt()) }

        /** Raw fault code. */
        public val ERROR_CODE: Property<Int> =
            Property("ERROR_CODE", 0x14, 1) { it.number().toInt() }

        public val HANDRAIL: Property<Handrail> =
            Property("HANDRAIL", 0x15, 1) { Handrail.fromCode(it.number().toInt()) }

        /**
         * Version of the treadmill's controller firmware. Probably the same number as
         * [DeviceInfo.firmwareVersion].
         */
        public val MCU_VERSION: Property<Int> =
            Property("MCU_VERSION", 0x16, 2) { it.number().toInt() }

        public val UNIT_SYSTEM: Property<UnitSystem> =
            Property("UNIT_SYSTEM", 0x17, 1) { UnitSystem.fromCode(it.number().toInt()) }

        /** Top speed. */
        public val MAX_SPEED: Property<Speed> = Property("MAX_SPEED", 0x18, 1) { it.speed() }

        /**
         * On the clock the device info request sets (UTC). Likely the current or last workout's
         * start time.
         */
        public val RECORD_ID: Property<Instant> = Property("RECORD_ID", 0x19, 4) {
            Instant.fromEpochSeconds(it.number())
        }

        public val ASCENSION: Property<Boolean> = Property("ASCENSION", 0x1A, 1) { it.isOn() }

        /** Raw; unit unknown. */
        public val VOLTAGE: Property<Int> = Property("VOLTAGE", 0x1B, 1) { it.number().toInt() }

        /** Motor current, raw; unit unknown. 0 while the belt stands still. */
        public val ELECTRIC_CURRENT: Property<Int> =
            Property("ELECTRIC_CURRENT", 0x1C, 1) { it.number().toInt() }

        /** Reading only: writing it could brick the treadmill. */
        public val BOOT_LOGO: Property<Boolean> = Property("BOOT_LOGO", 0x1D, 1) { it.isOn() }

        /** Stop when nobody is on the belt. */
        public val NO_LOAD_STOP: Property<Boolean> =
            Property("NO_LOAD_STOP", 0x1E, 1) { it.isOn() }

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
    }
}

/** Values read from the treadmill, by [Property]. A property it didn't report is missing. */
public class PropertyValues internal constructor(private val raw: Map<Property<*>, List<Byte>>) {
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

private fun List<Byte>.speed(): Speed = Speed.fromTenthsKmh(number().toInt())

// Any non-zero value is on.
private fun List<Byte>.isOn(): Boolean = number() != 0L
