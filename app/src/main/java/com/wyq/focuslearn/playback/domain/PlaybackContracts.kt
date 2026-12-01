package com.wyq.focuslearn.playback.domain

import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.domain.PlayableMedia
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface PlaybackController {
    val snapshot: StateFlow<PlaybackSnapshot>

    fun prepare(
        media: PlayableMedia,
        startPositionMs: Long,
        playbackSpeed: Float,
        playWhenReady: Boolean = true,
    )

    fun play()

    fun pause()

    fun seekTo(positionMs: Long)

    fun setPlaybackSpeed(speed: Float)

    fun retry()

    fun release()
}

interface PlaybackProgressRepository {
    fun observeProgress(mediaId: MediaId): Flow<PlaybackProgress?>

    suspend fun saveProgress(progress: PlaybackProgress)

    fun observeDefaultSpeed(): Flow<Float>

    suspend fun saveDefaultSpeed(speed: Float)
}
