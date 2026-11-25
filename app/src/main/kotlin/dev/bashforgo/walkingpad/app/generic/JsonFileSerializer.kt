package dev.bashforgo.walkingpad.app.generic

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/**
 * A typed DataStore file of [T] as JSON, through [serializer], [defaultValue] until one is stored.
 * A file it can't read is corrupt, named [contentName] in the error: a
 * [kotlinx.serialization.SerializationException] is an [IllegalArgumentException], as is a
 * `require` in [T]'s `init`, which runs while decoding.
 */
class JsonFileSerializer<T>(
    private val serializer: KSerializer<T>,
    override val defaultValue: T,
    private val contentName: String,
) : Serializer<T> {
    override suspend fun readFrom(input: InputStream): T = try {
        Json.decodeFromString(serializer, input.readBytes().decodeToString())
    } catch (cause: IllegalArgumentException) {
        throw CorruptionException("Unreadable $contentName", cause)
    }

    override suspend fun writeTo(t: T, output: OutputStream) {
        output.write(Json.encodeToString(serializer, t).encodeToByteArray())
    }
}
