package com.wyq.focuslearn.playback.ui

import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.domain.PlayableMedia
import com.wyq.focuslearn.playback.domain.PlaybackProgress
import com.wyq.focuslearn.playback.domain.PlaybackProgressRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FullscreenBehaviorTest {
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
    fun `返回键优先退出全屏再发送页面返回事件`() = runTest(dispatcher) {
        val viewModel = PlayerViewModel(
            media = PlayableMedia(
                mediaId = MediaId(1L),
                contentUri = "content://media/external/video/media/1",
                displayName = "第一课.mp4",
                durationMs = 1_000L,
            ),
            controller = FakePlaybackController(),
            progressRepository = EmptyRepository(),
        )
        advanceUntilIdle()
        viewModel.setFullscreen(true)
        var event: PlayerEvent? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            event = viewModel.events.first()
        }

        viewModel.onSystemBack()
        advanceUntilIdle()
        assertFalse(viewModel.state.value.isFullscreen)
        assertEquals(null, event)

        viewModel.onSystemBack()
        advanceUntilIdle()
        assertEquals(PlayerEvent.NavigateBack, event)
    }

    private class EmptyRepository : PlaybackProgressRepository {
        override fun observeProgress(mediaId: MediaId): Flow<PlaybackProgress?> =
            MutableStateFlow(null)

        override suspend fun saveProgress(progress: PlaybackProgress) = Unit

        override fun observeDefaultSpeed(): Flow<Float> = MutableStateFlow(1.0f)

        override suspend fun saveDefaultSpeed(speed: Float) = Unit
    }
}
