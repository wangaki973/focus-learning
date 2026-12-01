package com.wyq.focuslearn.library.data

import com.wyq.focuslearn.library.domain.AlbumAvailability
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LearningAlbum
import com.wyq.focuslearn.library.domain.LearningLibraryRepository
import com.wyq.focuslearn.library.domain.LearningVideo
import com.wyq.focuslearn.library.domain.LibraryError
import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.domain.PlayableMedia
import com.wyq.focuslearn.library.domain.RefreshResult
import com.wyq.focuslearn.library.domain.VideoAccessScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class DefaultLearningLibraryRepository(
    private val accessScope: Flow<VideoAccessScope>,
    private val mediaStoreSource: MediaStoreSource,
    private val selectionStore: AlbumSelectionStore,
) : LearningLibraryRepository {
    private val rows = MutableStateFlow<List<MediaStoreRow>>(emptyList())

    override fun observeAccessScope(): Flow<VideoAccessScope> = accessScope

    override fun observeAvailableAlbums(): Flow<List<LearningAlbum>> = combine(
        rows,
        selectionStore.observeSelections(),
    ) { currentRows, selections ->
        MediaStoreMapper.toAlbums(
            rows = currentRows,
            selectedAlbumIds = selections.mapTo(linkedSetOf()) { it.albumId },
        )
    }

    override fun observeSelectedAlbums(): Flow<List<LearningAlbum>> = combine(
        rows,
        selectionStore.observeSelections(),
    ) { currentRows, selections ->
        val availableById = MediaStoreMapper.toAlbums(
            rows = currentRows,
            selectedAlbumIds = selections.mapTo(linkedSetOf()) { it.albumId },
        ).associateBy { it.id }

        selections.map { selection ->
            availableById[selection.albumId] ?: LearningAlbum(
                id = selection.albumId,
                displayName = selection.displayName,
                accessibleVideoCount = 0,
                isSelected = true,
                availability = AlbumAvailability.UNAVAILABLE,
            )
        }
    }

    override fun observeVideos(albumId: AlbumId): Flow<List<LearningVideo>> = rows.map { currentRows ->
        MediaStoreMapper.toVideos(currentRows, albumId)
    }

    override suspend fun refresh(): RefreshResult {
        val scope = accessScope.first()
        if (scope != VideoAccessScope.FULL && scope != VideoAccessScope.PARTIAL) {
            return RefreshResult.Failure(LibraryError.PERMISSION_REQUIRED)
        }

        return when (val result = mediaStoreSource.readRows()) {
            is MediaStoreReadResult.Success -> {
                rows.value = result.rows
                val albums = MediaStoreMapper.toAlbums(result.rows, emptySet())
                RefreshResult.Success(
                    albumCount = albums.size,
                    videoCount = result.rows.count { it.id > 0L },
                )
            }

            is MediaStoreReadResult.Failure -> RefreshResult.Failure(result.error)
        }
    }

    override suspend fun saveSelection(albumIds: List<AlbumId>) {
        val currentSelections = selectionStore.observeSelections().first().associateBy { it.albumId }
        val currentAlbums = MediaStoreMapper.toAlbums(rows.value, emptySet()).associateBy { it.id }
        val selections = albumIds.distinct().mapNotNull { albumId ->
            currentAlbums[albumId]?.let { album ->
                AlbumSelection(albumId, album.displayName)
            } ?: currentSelections[albumId]
        }
        selectionStore.saveSelections(selections)
    }

    override suspend fun getPlayableMedia(mediaId: MediaId): PlayableMedia? {
        val row = rows.value.firstOrNull { it.id == mediaId.value } ?: return null
        val album = MediaStoreMapper.toAlbums(listOf(row), emptySet()).singleOrNull() ?: return null
        val video = MediaStoreMapper.toVideos(listOf(row), album.id).singleOrNull() ?: return null
        return PlayableMedia(
            mediaId = video.id,
            contentUri = video.contentUri,
            displayName = video.displayName,
            durationMs = video.durationMs,
        )
    }
}
