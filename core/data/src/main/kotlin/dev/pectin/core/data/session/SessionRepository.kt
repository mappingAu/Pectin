package dev.pectin.core.data.session

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

class SessionRepository private constructor(
    private val dataStore: DataStore<SessionSnapshot>,
) {
    suspend fun read(): SessionSnapshot = dataStore.data.first()

    suspend fun write(snapshot: SessionSnapshot) {
        dataStore.updateData { snapshot.copy(schemaVersion = SessionSnapshot.CURRENT_SCHEMA) }
    }

    companion object {
        fun create(context: Context): SessionRepository {
            val store = DataStoreFactory.create(
                serializer = SessionSerializer,
                corruptionHandler = ReplaceFileCorruptionHandler { SessionSnapshot() },
                scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
                produceFile = { context.dataStoreFile("pectin_session.json") },
            )
            return SessionRepository(store)
        }
    }
}

private object SessionSerializer : Serializer<SessionSnapshot> {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val defaultValue: SessionSnapshot = SessionSnapshot()

    override suspend fun readFrom(input: InputStream): SessionSnapshot {
        val text = try {
            input.readBytes().decodeToString()
        } catch (e: Exception) {
            throw CorruptionException("Unable to read session", e)
        }
        if (text.isBlank()) return defaultValue
        return try {
            json.decodeFromString<SessionSnapshot>(text)
        } catch (e: SerializationException) {
            throw CorruptionException("Invalid session JSON", e)
        }
    }

    override suspend fun writeTo(t: SessionSnapshot, output: OutputStream) {
        output.write(json.encodeToString(SessionSnapshot.serializer(), t).encodeToByteArray())
    }
}
