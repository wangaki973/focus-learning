package com.wyq.focuslearn.library.domain

import kotlinx.coroutines.flow.Flow

interface LearningLibraryRepository {
    fun observeAccessScope(): Flow<VideoAccessScope>

    fun observeAvailableAlbums(): Flow<List<LearningAlbum>>

    fun observeSelectedAlbums(): Flow<List<LearningAlbum>>

    fun observeVideos(albumId: AlbumId): Flow<List<LearningVideo>>

    suspend fun refresh(): RefreshResult

    suspend fun saveSelection(albumIds: List<AlbumId>)

    suspend fun getPlayableMedia(mediaId: MediaId): PlayableMedia?
}
