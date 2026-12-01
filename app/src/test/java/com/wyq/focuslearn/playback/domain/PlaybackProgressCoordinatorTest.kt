package com.wyq.focuslearn.playback.domain

import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.domain.PlayableMedia
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackProgressCoordinatorTest {
    private val media = PlayableMedia(
        mediaId = MediaId(1L),
        contentUri = "content://media/external/video/media/1",
        displayName = "第一课.mp4",
        durationMs = 600_000L,
    )

    @Test
    fun `播放中最多每 5 秒保存一次`() = runTest {
        val repository = RecordingRepository()
        var now = 0L
        val coordinator = PlaybackProgressCoordinator(repository) { now }

        assertTrue(coordinator.save(media, snapshot(positionMs = 10_000L)))
        now = 1_000L
        assertFalse(coordinator.save(media, snapshot(positionMs = 11_000L)))
        now = 5_000L
        assertTrue(coordinator.save(media, snapshot(positionMs = 15_000L)))

        assertEquals(listOf(10_000L, 15_000L), repository.saved.map { it.positionMs })
    }

    @Test
    fun `关键事件绕过节流但相同数据不重复写入`() = runTest {
        val repository = RecordingRepository()
        var now = 0L
        val coordinator = PlaybackProgressCoordinator(repository) { now }
        coordinator.save(media, snapshot(positionMs = 10_000L))
        now = 1_000L

        assertTrue(coordinator.save(media, snapshot(positionMs = 12_000L), force = true))
        assertFalse(coordinator.save(media, snapshot(positionMs = 12_000L), force = true))
        assertEquals(2, repository.saved.size)
    }

    @Test
    fun `结束位置按领域规则保存完成状态`() = runTest {
        val repository = RecordingRepository()
        val coordinator = PlaybackProgressCoordinator(repository) { 10L }

        coordinator.save(
            media,
            snapshot(positionMs = 580_000L).copy(phase = PlaybackPhase.ENDED),
            force = true,
        )

        assertTrue(repository.saved.single().isCompleted)
    }

    private fun snapshot(positionMs: Long) = PlaybackSnapshot(
        phase = PlaybackPhase.READY,
        isPlaying = true,
        positionMs = positionMs,
        durationMs = media.durationMs,
    )

    private class RecordingRepository : PlaybackProgressRepository {
        val saved = mutableListOf<PlaybackProgress>()
        private val progress = MutableStateFlow<PlaybackProgress?>(null)

        override fun observeProgress(mediaId: MediaId): Flow<PlaybackProgress?> = progress

        override suspend fun saveProgress(progress: PlaybackProgress) {
            saved += progress
            this.progress.value = progress
        }

        override fun observeDefaultSpeed(): Flow<Float> = MutableStateFlow(1.0f)

        override suspend fun saveDefaultSpeed(speed: Float) = Unit
    }
}
