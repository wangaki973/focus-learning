package com.wyq.focuslearn.library

import com.wyq.focuslearn.library.data.AlbumSelection
import com.wyq.focuslearn.library.data.AlbumSelectionStore
import com.wyq.focuslearn.library.data.DefaultLearningLibraryRepository
import com.wyq.focuslearn.library.data.MediaStoreReadResult
import com.wyq.focuslearn.library.data.MediaStoreRow
import com.wyq.focuslearn.library.data.MediaStoreSource
import com.wyq.focuslearn.library.domain.AlbumAvailability
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LibraryError
import com.wyq.focuslearn.library.domain.RefreshResult
import com.wyq.focuslearn.library.domain.VideoAccessScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryRecoveryTest {
    @Test
    fun `运行中撤回权限不会清空上次媒体与相册选择`() = runTest {
        val accessScope = MutableStateFlow(VideoAccessScope.FULL)
        val source = MutableMediaStoreSource(listOf(row(bucketId = 10L)))
        val repository = DefaultLearningLibraryRepository(
            accessScope = accessScope,
            mediaStoreSource = source,
            selectionStore = FakeSelectionStore(
                listOf(AlbumSelection(AlbumId(10L), "AI 课程")),
            ),
        )
        repository.refresh()

        accessScope.value = VideoAccessScope.DENIED
        source.rows = emptyList()
        val result = repository.refresh()

        assertEquals(RefreshResult.Failure(LibraryError.PERMISSION_REQUIRED), result)
        assertEquals(1, repository.observeVideos(AlbumId(10L)).first().size)
        assertEquals(
            AlbumAvailability.AVAILABLE,
            repository.observeSelectedAlbums().first().single().availability,
        )
    }

    @Test
    fun `视频移动到其他相册后原选择保留为不可用`() = runTest {
        val source = MutableMediaStoreSource(listOf(row(bucketId = 10L)))
        val repository = DefaultLearningLibraryRepository(
            accessScope = MutableStateFlow(VideoAccessScope.FULL),
            mediaStoreSource = source,
            selectionStore = FakeSelectionStore(
                listOf(AlbumSelection(AlbumId(10L), "AI 课程")),
            ),
        )
        repository.refresh()

        source.rows = listOf(row(bucketId = 20L))
        repository.refresh()

        assertEquals(0, repository.observeVideos(AlbumId(10L)).first().size)
        assertEquals(
            AlbumAvailability.UNAVAILABLE,
            repository.observeSelectedAlbums().first().single().availability,
        )
    }

    @Test
    fun `删除视频后从列表移除但不删除相册配置`() = runTest {
        val source = MutableMediaStoreSource(listOf(row(bucketId = 10L)))
        val store = FakeSelectionStore(listOf(AlbumSelection(AlbumId(10L), "AI 课程")))
        val repository = DefaultLearningLibraryRepository(
            accessScope = MutableStateFlow(VideoAccessScope.FULL),
            mediaStoreSource = source,
            selectionStore = store,
        )
        repository.refresh()

        source.rows = emptyList()
        repository.refresh()

        assertEquals(0, repository.observeVideos(AlbumId(10L)).first().size)
        assertEquals(listOf(AlbumId(10L)), store.selections.value.map { it.albumId })
    }

    private fun row(bucketId: Long) = MediaStoreRow(
        id = 1L,
        bucketId = bucketId,
        bucketDisplayName = if (bucketId == 10L) "AI 课程" else "新相册",
        displayName = "第一课.mp4",
        durationMs = 1_000L,
        sizeBytes = 100L,
        dateAddedEpochSeconds = 10L,
    )

    private class MutableMediaStoreSource(
        var rows: List<MediaStoreRow>,
    ) : MediaStoreSource {
        override suspend fun readRows(): MediaStoreReadResult = MediaStoreReadResult.Success(rows)
    }

    private class FakeSelectionStore(
        initial: List<AlbumSelection>,
    ) : AlbumSelectionStore {
        val selections = MutableStateFlow(initial)

        override fun observeSelections(): Flow<List<AlbumSelection>> = selections

        override suspend fun saveSelections(selections: List<AlbumSelection>) {
            this.selections.value = selections
        }
    }
}
