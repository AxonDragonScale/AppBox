package com.axondragonscale.wallmatic.repository

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import com.axondragonscale.commons.catching
import com.axondragonscale.commons.log
import com.axondragonscale.wallmatic.model.WallmaticConfig
import com.axondragonscale.wallmatic.proto.Config
import com.axondragonscale.wallmatic.util.toDomain
import com.axondragonscale.wallmatic.util.toProto
import com.google.protobuf.InvalidProtocolBufferException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlin.time.Duration

/**
 * Created by Ronak Harkhani on 19/06/24
 */

object ConfigSerializer : Serializer<Config> {
    override val defaultValue: Config
        get() = Config.getDefaultInstance()

    override suspend fun readFrom(input: InputStream): Config = try {
        Config.parseFrom(input)
    } catch (e: InvalidProtocolBufferException) {
        throw CorruptionException("Config proto is unreadable", e)
    }

    override suspend fun writeTo(t: Config, output: OutputStream) = t.writeTo(output)
}

private val Context.configStore: DataStore<Config> by dataStore(
    fileName = "wallmatic_config_store",
    serializer = ConfigSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler { e ->
        "ConfigStore".log { e }
        Config.getDefaultInstance()
    },
)

class ConfigRepository(private val context: Context) {

    val configFlow: Flow<WallmaticConfig> = context.configStore.data
        .catch { e ->
            if (e is IOException) {
                this@ConfigRepository.log { e }
                emit(Config.getDefaultInstance())
            } else {
                throw e
            }
        }
        .map { it.toDomain() }

    /** Read-modify-write against the latest stored document; the only config write path. */
    suspend fun update(transform: (WallmaticConfig) -> WallmaticConfig) {
        catching {
            context.configStore.updateData { current -> transform(current.toDomain()).toProto() }
        }
    }

    suspend fun setInterval(interval: Duration) = update { it.copy(interval = interval) }
}
