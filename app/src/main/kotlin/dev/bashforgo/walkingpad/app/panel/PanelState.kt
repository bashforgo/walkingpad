package dev.bashforgo.walkingpad.app.panel

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What the app remembers of the panel's own state. Enums are stored by name: renaming an entry
 * in :lib, or removing a field, drops what was remembered.
 */
@Serializable
data class PanelState(val unitSystem: UnitSystem = UnitSystem.METRIC)

/** [PanelState] as JSON. */
internal object PanelStateSerializer : Serializer<PanelState> {
    override val defaultValue: PanelState = PanelState()

    /** A [kotlinx.serialization.SerializationException] is an [IllegalArgumentException]. */
    override suspend fun readFrom(input: InputStream): PanelState = try {
        Json.decodeFromString(input.readBytes().decodeToString())
    } catch (cause: IllegalArgumentException) {
        throw CorruptionException("Unreadable panel state", cause)
    }

    override suspend fun writeTo(t: PanelState, output: OutputStream) {
        output.write(Json.encodeToString(t).encodeToByteArray())
    }
}
