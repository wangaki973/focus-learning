package com.wyq.focuslearn.library.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wyq.focuslearn.library.domain.AlbumId
import java.nio.charset.StandardCharsets
import java.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.albumSelectionDataStore by preferencesDataStore(name = "album_selection")

class DataStoreAlbumSelectionStore(context: Context) : AlbumSelectionStore {
    private val dataStore = context.applicationContext.albumSelectionDataStore

    override fun observeSelections(): Flow<List<AlbumSelection>> = dataStore.data.map { preferences ->
        AlbumSelectionCodec.decode(preferences[SELECTIONS].orEmpty())
    }

    override suspend fun saveSelections(selections: List<AlbumSelection>) {
        dataStore.edit { preferences ->
            preferences[SELECTIONS] = AlbumSelectionCodec.encode(selections)
        }
    }

    private companion object {
        val SELECTIONS = stringPreferencesKey("selected_albums")
    }
}

object AlbumSelectionCodec {
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun encode(selections: List<AlbumSelection>): String = selections.joinToString(separator = "\n") { selection ->
        val encodedName = encoder.encodeToString(
            selection.displayName.toByteArray(StandardCharsets.UTF_8),
        )
        "${selection.albumId.value}|$encodedName"
    }

    fun decode(rawValue: String): List<AlbumSelection> = rawValue
        .lineSequence()
        .filter(String::isNotBlank)
        .mapNotNull(::decodeLine)
        .distinctBy { it.albumId }
        .toList()

    private fun decodeLine(line: String): AlbumSelection? = runCatching {
        val parts = line.split('|', limit = 2)
        require(parts.size == 2)
        val albumId = parts[0].toLong()
        val displayName = String(decoder.decode(parts[1]), StandardCharsets.UTF_8)
        require(displayName.isNotBlank())
        AlbumSelection(AlbumId(albumId), displayName)
    }.getOrNull()
}
