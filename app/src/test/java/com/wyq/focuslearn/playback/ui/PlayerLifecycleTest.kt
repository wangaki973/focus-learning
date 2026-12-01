package com.wyq.focuslearn.playback.ui

import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.domain.PlayableMedia
import com.wyq.focuslearn.playback.domain.PlaybackProgress
import com.wyq.focuslearn.playback.domain.PlaybackProgressRepository
import com.wyq.focuslearn.playback.domain.PlaybackSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerLifecycleTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `进入后台时暂停并立即保存当前位置`() = runTest(dispatcher) {
        val controller = FakePlaybackController()
        val repository = RecordingRepository()
        val media = PlayableMedia(
            mediaId = MediaId(1L),
            contentUri = "content://media/external/video/media/1",
            displayName = "第一课.mp4",
            durationMs = 120_000L,
        )
        val viewModel = PlayerViewModel(media, controller, repository)
        advanceUntilIdle()
        (controller.snapshot as MutableStateFlow).value = PlaybackSnapshot(
            isPlaying = true,
            positionMs = 45_000L,
            durationMs = 120_000L,
        )
        advanceUntilIdle()

        viewModel.onBackground()
        advanceUntilIdle()

        assertEquals(1, controller.pauseCount)
        assertEquals(45_000L, repository.saved.last().positionMs)
    }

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
