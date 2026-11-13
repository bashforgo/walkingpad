package dev.bashforgo.walkingpad.app.console

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What the app remembers of the console's own state. Enums are stored by name: renaming an entry
 * in :lib, or removing a field, drops what was remembered.
 */
@Serializable
data class ConsoleState(val unitSystem: UnitSystem = UnitSystem.METRIC)

/** [ConsoleState] as JSON. */
internal object ConsoleStateSerializer : Serializer<ConsoleState> {
    override val defaultValue: ConsoleState = ConsoleState()

    /** A [kotlinx.serialization.SerializationException] is an [IllegalArgumentException]. */
    override suspend fun readFrom(input: InputStream): ConsoleState = try {
        Json.decodeFromString(input.readBytes().decodeToString())
    } catch (cause: IllegalArgumentException) {
        throw CorruptionException("Unreadable console state", cause)
    }

    override suspend fun writeTo(t: ConsoleState, output: OutputStream) {
        output.write(Json.encodeToString(t).encodeToByteArray())
    }
}
