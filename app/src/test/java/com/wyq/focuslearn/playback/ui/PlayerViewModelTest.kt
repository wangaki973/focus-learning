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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val media = PlayableMedia(
        mediaId = MediaId(1L),
        contentUri = "content://media/external/video/media/1",
        displayName = "第一课.mp4",
        durationMs = 600_000L,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `初始化时恢复未完成进度和默认倍速并自动播放`() = runTest(dispatcher) {
        val controller = FakePlaybackController()
        val repository = FakeProgressRepository(
            progress = progress(positionMs = 120_000L),
            speed = 1.5f,
        )

        PlayerViewModel(media, controller, repository)
        advanceUntilIdle()

        assertEquals(media, controller.preparedMedia)
        assertEquals(120_000L, controller.preparedPositionMs)
        assertEquals(1.5f, controller.preparedSpeed)
        assertEquals(true, controller.preparedPlayWhenReady)
    }

    @Test
    fun `已完成进度从头播放`() = runTest(dispatcher) {
        val controller = FakePlaybackController()
        val repository = FakeProgressRepository(
            progress = progress(positionMs = 590_000L, isCompleted = true),
        )

        PlayerViewModel(media, controller, repository)
        advanceUntilIdle()

        assertEquals(0L, controller.preparedPositionMs)
    }

    @Test
    fun `播放控制和十秒跳转转发给播放器`() = runTest(dispatcher) {
        val controller = FakePlaybackController()
        val viewModel = PlayerViewModel(media, controller, FakeProgressRepository())
        advanceUntilIdle()
        (controller.snapshot as MutableStateFlow).value = PlaybackSnapshot(
            positionMs = 5_000L,
            durationMs = 60_000L,
        )
        advanceUntilIdle()

        viewModel.play()
        viewModel.pause()
        viewModel.seekBack()
        viewModel.seekForward()

        assertEquals(1, controller.playCount)
        assertEquals(1, controller.pauseCount)
        assertEquals(listOf(0L, 15_000L), controller.seekPositions)
    }

    @Test
    fun `非法倍速不会到达播放器或存储`() = runTest(dispatcher) {
        val controller = FakePlaybackController()
        val repository = FakeProgressRepository()
        val viewModel = PlayerViewModel(media, controller, repository)
        advanceUntilIdle()

        viewModel.setPlaybackSpeed(1.1f)
        advanceUntilIdle()

        assertEquals(emptyList<Float>(), controller.speeds)
        assertNull(repository.savedSpeed)
    }

    @Test
    fun `拖动期间忽略播放器位置并在结束时提交`() = runTest(dispatcher) {
        val controller = FakePlaybackController()
        val viewModel = PlayerViewModel(media, controller, FakeProgressRepository())
        advanceUntilIdle()

        viewModel.onSeekStarted()
        viewModel.onSeekChanged(200_000L)
        (controller.snapshot as MutableStateFlow).value = PlaybackSnapshot(
            positionMs = 15_000L,
            durationMs = media.durationMs,
        )
        advanceUntilIdle()

        assertEquals(200_000L, viewModel.state.value.positionMs)
        viewModel.onSeekFinished()
        assertEquals(200_000L, controller.seekPositions.last())
    }

    @Test
    fun `合法倍速同步到播放器和存储`() = runTest(dispatcher) {
        val controller = FakePlaybackController()
        val repository = FakeProgressRepository()
        val viewModel = PlayerViewModel(media, controller, repository)
        advanceUntilIdle()

        viewModel.setPlaybackSpeed(1.5f)
        advanceUntilIdle()

        assertEquals(listOf(1.5f), controller.speeds)
        assertEquals(1.5f, repository.savedSpeed)
    }

    @Test
    fun `恢复权限操作发送一次性事件`() = runTest(dispatcher) {
        val viewModel = PlayerViewModel(media, FakePlaybackController(), FakeProgressRepository())
        var event: PlayerEvent? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            event = viewModel.events.first()
        }

        viewModel.restorePermission()
        advanceUntilIdle()

        assertEquals(PlayerEvent.RestoreVideoPermission, event)
    }

    private fun progress(
        positionMs: Long,
        isCompleted: Boolean = false,
    ) = PlaybackProgress(
        mediaId = media.mediaId,
        contentUri = media.contentUri,
        positionMs = positionMs,
        durationMs = media.durationMs,
        isCompleted = isCompleted,
        updatedAtEpochMs = 1L,
    )

    private class FakeProgressRepository(
        progress: PlaybackProgress? = null,
        speed: Float = 1.0f,
    ) : PlaybackProgressRepository {
        private val progressFlow = MutableStateFlow(progress)
        private val speedFlow = MutableStateFlow(speed)
        var savedSpeed: Float? = null

        override fun observeProgress(mediaId: MediaId): Flow<PlaybackProgress?> = progressFlow

        override suspend fun saveProgress(progress: PlaybackProgress) {
            progressFlow.value = progress
        }

        override fun observeDefaultSpeed(): Flow<Float> = speedFlow

        override suspend fun saveDefaultSpeed(speed: Float) {
            savedSpeed = speed
            speedFlow.value = speed
        }
    }
}
