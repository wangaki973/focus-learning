package com.wyq.focuslearn.library.ui.videos

import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LearningAlbum
import com.wyq.focuslearn.library.domain.LearningLibraryRepository
import com.wyq.focuslearn.library.domain.LearningVideo
import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.domain.PlayableMedia
import com.wyq.focuslearn.library.domain.RefreshResult
import com.wyq.focuslearn.library.domain.VideoAccessScope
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
class PlayableMediaViewModelTest {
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
    fun `点击有效视频发送一次性播放事件`() = runTest(dispatcher) {
        val playable = PlayableMedia(
            mediaId = MediaId(1L),
            contentUri = "content://media/external/video/media/1",
            displayName = "第一课.mp4",
            durationMs = 1_000L,
        )
        val viewModel = VideoListViewModel(AlbumId(10L), FakeRepository(playable))
        var event: PlayableMedia? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            event = viewModel.openEvents.first()
        }

        viewModel.openVideo(MediaId(1L))
        advanceUntilIdle()

        assertEquals(playable, event)
    }

    @Test
    fun `媒体失效时不发送播放事件并显示可恢复错误`() = runTest(dispatcher) {
        val viewModel = VideoListViewModel(AlbumId(10L), FakeRepository(null))
        var event: PlayableMedia? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            event = viewModel.openEvents.first()
        }

        viewModel.openVideo(MediaId(404L))
        advanceUntilIdle()

        assertNull(event)
        assertEquals(true, viewModel.state.value.mediaUnavailable)
    }

    private class FakeRepository(
        private val playableMedia: PlayableMedia?,
    ) : LearningLibraryRepository {
        override fun observeAccessScope(): Flow<VideoAccessScope> =
            MutableStateFlow(VideoAccessScope.FULL)

        override fun observeAvailableAlbums(): Flow<List<LearningAlbum>> =
            MutableStateFlow(emptyList())

        override fun observeSelectedAlbums(): Flow<List<LearningAlbum>> =
            MutableStateFlow(emptyList())

        override fun observeVideos(albumId: AlbumId): Flow<List<LearningVideo>> =
            MutableStateFlow(emptyList())

        override suspend fun refresh(): RefreshResult = RefreshResult.Success(0, 0)

        override suspend fun saveSelection(albumIds: List<AlbumId>) = Unit

        override suspend fun getPlayableMedia(mediaId: MediaId): PlayableMedia? = playableMedia
    }
}
