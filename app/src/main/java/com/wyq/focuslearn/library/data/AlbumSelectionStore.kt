package com.wyq.focuslearn.library.data

import com.wyq.focuslearn.library.domain.AlbumId
import kotlinx.coroutines.flow.Flow

data class AlbumSelection(
    val albumId: AlbumId,
    val displayName: String,
)

interface AlbumSelectionStore {
    fun observeSelections(): Flow<List<AlbumSelection>>

    suspend fun saveSelections(selections: List<AlbumSelection>)
}
