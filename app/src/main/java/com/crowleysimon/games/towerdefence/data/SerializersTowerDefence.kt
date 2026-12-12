package com.crowleysimon.games.towerdefence.data

import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

private val tdJson = Json { ignoreUnknownKeys = true }

object SavedTowerDefenceSerializer : Serializer<SavedTowerDefence?> {
    override val defaultValue: SavedTowerDefence? = null

    override suspend fun readFrom(input: InputStream): SavedTowerDefence? {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return null
        return tdJson.decodeFromString(SavedTowerDefence.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: SavedTowerDefence?, output: OutputStream) {
        if (t == null) return
        output.write(tdJson.encodeToString(SavedTowerDefence.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}

object StatsTowerDefenceSerializer : Serializer<StatsTowerDefence> {
    override val defaultValue: StatsTowerDefence = StatsTowerDefence()

    override suspend fun readFrom(input: InputStream): StatsTowerDefence {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return StatsTowerDefence()
        return tdJson.decodeFromString(StatsTowerDefence.serializer(), bytes.decodeToString())
    }

    override suspend fun writeTo(t: StatsTowerDefence, output: OutputStream) {
        output.write(tdJson.encodeToString(StatsTowerDefence.serializer(), t).toByteArray(Charsets.UTF_8))
    }
}
