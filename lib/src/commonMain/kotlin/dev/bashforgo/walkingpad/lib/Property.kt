package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.extensions.fromBoolean
import dev.bashforgo.walkingpad.lib.extensions.fromBytes
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Energy
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Handrail
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * A value the treadmill reports by ID (read with `B1`, reported in `B2`),
 * decoded as [T]. The entries are in the companion object, e.g. [Property.SPEED]. Those that can
 * be set are [WritableProperty]s.
 */
public open class Property<out T> internal constructor(
    /** The entry's name, e.g. `SPEED`. */
    public val name: String,
    internal val id: Byte,
    internal val length: Int,
    internal val decode: (List<Byte>) -> T,
) {
    override fun toString(): String = name

    public companion object {
        /** Set with `Connection.setMode`. */
        public val MODE: Property<Mode> =
            Property("MODE", 0x01, 1, decode = Mode::fromBytes)

        /** Distance in the current workout. */
        public val DISTANCE: Property<Distance> = Property(
            "DISTANCE",
            0x02,
            2,
            decode = Distance::fromBytes,
        )

        /**
         * The readouts shown on the panel. Can be set to at least one. None is refused: it's
         * untried, and the treadmill keeps it after a power cycle.
         */
        public val PANEL: WritableProperty<Set<PanelReadout>> = WritableProperty(
            "PANEL",
            0x03,
            1,
            decode = PanelReadout::fromBytes,
            encode = PanelReadout::toWritableBitmask,
        )

        /** The remote button pressed. */
        public val REMOTE_KEY: Property<RemoteKey> = Property(
            "REMOTE_KEY",
            0x04,
            2,
            decode = RemoteKey::fromBytes,
        )

        /** Goal, a plain number. */
        public val TARGET: Property<UInt> =
            Property("TARGET", 0x05, 4, decode = UInt::fromBytes)

        /** Tutorial step, its code (0 begin … 7 finish). */
        public val TUTORIAL: Property<UInt> =
            Property("TUTORIAL", 0x06, 1, decode = UInt::fromBytes)

        /**
         * The max walking speed setting (handrail down).
         * Inferred: it stays the same whichever way the handrail is. With the handrail down, the
         * treadmill caps belt speeds there, at the value it had when the belt started: written
         * while the belt runs, it caps it only from the next start. The treadmill raises a value
         * below 2.0 km/h to 2.0 and echoes that. Unchecked: can be set from 0 to 25.5 km/h;
         * keep it within `Connection.speedSettingLimits`.
         */
        public val MAXIMUM_WALKING_SPEED: WritableProperty<Speed> = WritableProperty(
            "MAXIMUM_WALKING_SPEED",
            0x07,
            1,
            decode = Speed::fromBytes,
            encode = Speed::toCode,
        )

        /** Meaning unknown, a plain number. Often left out of the property values. */
        public val INITIAL: Property<UInt> =
            Property("INITIAL", 0x08, 1, decode = UInt::fromBytes)

        /** The belt state. */
        public val BELT_STATE: Property<BeltState> = Property(
            "BELT_STATE",
            0x09,
            1,
            decode = BeltState::fromBytes,
        )

        /** Steps in the current workout. Often left out of big reads. */
        public val STEPS: Property<UInt> =
            Property("STEPS", 0x0A, 2, decode = UInt::fromBytes)

        /** Calories in the current workout. */
        public val CALORIES: Property<Energy> =
            Property("CALORIES", 0x0B, 3, decode = Energy::fromBytes)

        /** The belt speed. Set with `Connection.setSpeed`. */
        public val SPEED: Property<Speed> =
            Property("SPEED", 0x0C, 1, decode = Speed::fromBytes)

        /** Duration of the current workout. */
        public val DURATION: Property<Duration> =
            Property("DURATION", 0x0D, 2, decode = Duration::fromBytes)

        /** Steps per minute. */
        public val CADENCE: Property<UInt> =
            Property("CADENCE", 0x0E, 1, decode = UInt::fromBytes)

        /** Beats per minute. */
        public val HEART_RATE: Property<UInt> =
            Property("HEART_RATE", 0x0F, 1, decode = UInt::fromBytes)

        /**
         * While it is on, the treadmill ignores the remote and the start/stop toggle. Reads often
         * leave it out; the status shows it reliably, as [Mode.CHILD_LOCK]. Turns on only while
         * the belt is stopped: while it runs or ramps down, the treadmill beeps but ignores the
         * write and doesn't echo it. Its echo can come with the new mode in the same frame. Other
         * settings written while it is on apply; the panel shows them after it is off.
         */
        public val CHILD_LOCK: WritableProperty<Boolean> =
            WritableProperty(
                "CHILD_LOCK",
                0x10,
                1,
                decode = Boolean::fromBytes,
                encode = UInt::fromBoolean,
            )

        /**
         * The speed the belt ramps to when it starts; written while it runs, from the next start.
         * Unchecked: can be set from 0 to 25.5 km/h; keep it within
         * `Connection.speedSettingLimits`.
         */
        public val STARTUP_SPEED: WritableProperty<Speed> = WritableProperty(
            "STARTUP_SPEED",
            0x11,
            1,
            decode = Speed::fromBytes,
            encode = Speed::toCode,
        )

        /**
         * How strongly the belt follows the user in [Mode.AUTO]. Can be set to
         * [Sensitivity.WRITABLE] only.
         */
        public val SENSITIVITY: WritableProperty<Sensitivity> = WritableProperty(
            "SENSITIVITY",
            0x12,
            1,
            decode = Sensitivity::fromBytes,
            encode = Sensitivity::writableCode,
        )

        /** How the belt is started. Can be set to [StartupType.WRITABLE] only. */
        public val STARTUP_TYPE: WritableProperty<StartupType> = WritableProperty(
            "STARTUP_TYPE",
            0x13,
            1,
            decode = StartupType::fromBytes,
            encode = StartupType::writableCode,
        )

        /** The error, as in the status. */
        public val ERROR_CODE: Property<ErrorCode> =
            Property("ERROR_CODE", 0x14, 1, decode = ErrorCode::fromBytes)

        /**
         * The handrail, folded down for walking or up for running. While it is up, the treadmill
         * refuses auto mode, from the remote too. Moving it sends nothing: read it.
         */
        public val HANDRAIL: Property<Handrail> =
            Property("HANDRAIL", 0x15, 1, decode = Handrail::fromBytes)

        /**
         * Version of the treadmill's controller firmware. Probably the same number as
         * [DeviceInfo.firmwareVersion].
         */
        public val MCU_VERSION: Property<UInt> =
            Property("MCU_VERSION", 0x16, 2, decode = UInt::fromBytes)

        /** The unit system the panel shows. Can be set to [UnitSystem.WRITABLE] only. */
        public val UNIT_SYSTEM: WritableProperty<UnitSystem> = WritableProperty(
            "UNIT_SYSTEM",
            0x17,
            1,
            decode = UnitSystem::fromBytes,
            encode = UnitSystem::writableCode,
        )

        /**
         * The max speed setting. With the handrail up, the treadmill caps belt speeds there, at
         * the value it had when the belt started: written while the belt runs, it caps it only
         * from the next start. Unchecked: can be set from 0 to 25.5 km/h; keep it within
         * `Connection.speedSettingLimits`.
         */
        public val MAXIMUM_SPEED: WritableProperty<Speed> = WritableProperty(
            "MAXIMUM_SPEED",
            0x18,
            1,
            decode = Speed::fromBytes,
            encode = Speed::toCode,
        )

        /**
         * On the clock the device info request sets (UTC), which can run fast. While a workout is
         * on the counters, its start time, which its stored record carries too, sent unasked
         * right before the first running status; otherwise likely the time of the last power cycle.
         */
        public val RECORD_ID: Property<Instant> = Property(
            "RECORD_ID",
            0x19,
            4,
            decode = Instant::fromBytes,
        )

        public val ASCENSION: Property<Boolean> =
            Property("ASCENSION", 0x1A, 1, decode = Boolean::fromBytes)

        /** Unit unknown. */
        public val VOLTAGE: Property<UInt> =
            Property("VOLTAGE", 0x1B, 1, decode = UInt::fromBytes)

        /** Motor current, unit unknown. 0 while the belt stands still. */
        public val ELECTRIC_CURRENT: Property<UInt> =
            Property("ELECTRIC_CURRENT", 0x1C, 1, decode = UInt::fromBytes)

        /** Read-only: writing it could brick the treadmill. */
        public val BOOT_LOGO: Property<Boolean> =
            Property("BOOT_LOGO", 0x1D, 1, decode = Boolean::fromBytes)

        /** Stop when nobody is on the belt. */
        public val NO_LOAD_STOP: WritableProperty<Boolean> =
            WritableProperty(
                "NO_LOAD_STOP",
                0x1E,
                1,
                decode = Boolean::fromBytes,
                encode = UInt::fromBoolean,
            )

        /**
         * Every property, in ID order. Left out on purpose: boot logo data, 0xFC–0xFF. The
         * treadmill doesn't return it when asked, so its length can't be checked. Writing it could
         * brick the treadmill.
         */
        public val entries: List<Property<*>> = listOf(
            MODE, DISTANCE, PANEL, REMOTE_KEY, TARGET, TUTORIAL, MAXIMUM_WALKING_SPEED, INITIAL,
            BELT_STATE, STEPS, CALORIES, SPEED, DURATION, CADENCE, HEART_RATE, CHILD_LOCK,
            STARTUP_SPEED, SENSITIVITY, STARTUP_TYPE, ERROR_CODE, HANDRAIL, MCU_VERSION,
            UNIT_SYSTEM, MAXIMUM_SPEED, RECORD_ID, ASCENSION, VOLTAGE, ELECTRIC_CURRENT, BOOT_LOGO,
            NO_LOAD_STOP,
        )

        /** The entry with this [id], or null if there is none. */
        internal fun fromId(id: Byte): Property<*>? =
            entries.firstOrNull { property -> property.id == id }
    }
}

/** Property values as sent: each property's value bytes, not yet decoded. */
internal typealias RawPropertyValues = Map<Property<*>, List<Byte>>

/**
 * Values read from the treadmill, by [Property], each decoded once as it arrived. A property it
 * didn't report is missing.
 */
public class PropertyValues private constructor(private val values: Map<Property<*>, *>) {
    /** The properties that have a value. */
    public val properties: Set<Property<*>> get() = values.keys

    /**
     * The decoded value of [property], or null if the treadmill didn't report it. The cast is safe:
     * every value was decoded by its own property.
     */
    @Suppress("UNCHECKED_CAST")
    public operator fun <T> get(property: Property<T>): T? = values[property] as T?

    /**
     * These values with [property] at [value], the treadmill's echo of a write of it
     * (`Connection.setProperty`).
     */
    public fun <T> with(property: WritableProperty<T>, value: T): PropertyValues =
        PropertyValues(values + (property to value))

    override fun equals(other: Any?): Boolean = other is PropertyValues && values == other.values

    override fun hashCode(): Int = values.hashCode()

    override fun toString(): String =
        properties.joinToString(prefix = "{", postfix = "}") { property ->
            "$property=${values[property]}"
        }

    internal companion object {
        /** Each property's value bytes, as sent, decoded. */
        fun fromRawPropertyValues(rawPropertyValues: RawPropertyValues): PropertyValues =
            PropertyValues(
                rawPropertyValues.mapValues { (property, bytes) -> property.decode(bytes) },
            )
    }
}
