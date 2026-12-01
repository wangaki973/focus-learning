package com.wyq.focuslearn.playback.domain

import com.wyq.focuslearn.library.domain.PlayableMedia
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class PlaybackProgressCoordinator(
    private val repository: PlaybackProgressRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()
    private var lastSaved: PlaybackProgress? = null
    private var lastWriteAtMs: Long? = null

    fun seed(progress: PlaybackProgress?) {
        lastSaved = progress
    }

    suspend fun save(
        media: PlayableMedia,
        snapshot: PlaybackSnapshot,
        force: Boolean = false,
    ): Boolean = mutex.withLock {
        val now = clock().coerceAtLeast(0L)
        val durationMs = snapshot.durationMs.takeIf { it > 0L } ?: media.durationMs
        val progress = PlaybackProgress(
            mediaId = media.mediaId,
            contentUri = media.contentUri,
            positionMs = snapshot.positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
            isCompleted = snapshot.phase == PlaybackPhase.ENDED ||
                PlaybackRules.isCompleted(snapshot.positionMs, durationMs),
            updatedAtEpochMs = now,
        )
        if (lastSaved?.samePlaybackValue(progress) == true) return@withLock false
        val lastWrite = lastWriteAtMs
        if (!force && lastWrite != null && now - lastWrite < SAVE_INTERVAL_MS) {
            return@withLock false
        }
        repository.saveProgress(progress)
        lastSaved = progress
        lastWriteAtMs = now
        true
    }

    private fun PlaybackProgress.samePlaybackValue(other: PlaybackProgress): Boolean =
        mediaId == other.mediaId &&
            contentUri == other.contentUri &&
            positionMs == other.positionMs &&
            durationMs == other.durationMs &&
            isCompleted == other.isCompleted

    private companion object {
        const val SAVE_INTERVAL_MS = 5_000L
    }
}
