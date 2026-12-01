package com.wyq.focuslearn.library.data

import com.wyq.focuslearn.library.domain.AlbumAvailability
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LibraryError
import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.domain.RefreshResult
import com.wyq.focuslearn.library.domain.VideoAccessScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningLibraryRepositoryTest {
    @Test
    fun `保存选择后只观察到已选课程`() = runTest {
        val source = FakeMediaStoreSource(successRows())
        val store = FakeAlbumSelectionStore()
        val repository = repository(source, store)

        repository.refresh()
        repository.saveSelection(listOf(AlbumId(20L)))

        val selected = repository.observeSelectedAlbums().first()
        assertEquals(listOf(AlbumId(20L)), selected.map { it.id })
        assertEquals("产品课程", selected.single().displayName)
    }

    @Test
    fun `已选相册暂时不可访问时保留配置`() = runTest {
        val store = FakeAlbumSelectionStore(
            listOf(AlbumSelection(AlbumId(10L), "AI 课程")),
        )
        val repository = repository(FakeMediaStoreSource(emptyList()), store)

        repository.refresh()

        val album = repository.observeSelectedAlbums().first().single()
        assertEquals(AlbumAvailability.UNAVAILABLE, album.availability)
        assertEquals(0, album.accessibleVideoCount)
    }

    @Test
    fun `没有视频权限时不查询媒体也不清空选择`() = runTest {
        val accessScope = MutableStateFlow(VideoAccessScope.DENIED)
        val source = FakeMediaStoreSource(successRows())
        val store = FakeAlbumSelectionStore(
            listOf(AlbumSelection(AlbumId(10L), "AI 课程")),
        )
        val repository = DefaultLearningLibraryRepository(accessScope, source, store)

        val result = repository.refresh()

        assertEquals(RefreshResult.Failure(LibraryError.PERMISSION_REQUIRED), result)
        assertEquals(0, source.readCount)
        assertEquals(1, store.selections.value.size)
    }

    @Test
    fun `有效媒体可以转换为播放契约`() = runTest {
        val repository = repository(FakeMediaStoreSource(successRows()), FakeAlbumSelectionStore())
        repository.refresh()

        val playable = repository.getPlayableMedia(MediaId(2L))

        assertEquals("content://media/external/video/media/2", playable?.contentUri)
        assertTrue(playable?.displayName?.isNotBlank() == true)
    }

    private fun repository(
        source: FakeMediaStoreSource,
        store: FakeAlbumSelectionStore,
    ) = DefaultLearningLibraryRepository(
        accessScope = MutableStateFlow(VideoAccessScope.FULL),
        mediaStoreSource = source,
        selectionStore = store,
    )

    private fun successRows() = listOf(
        MediaStoreRow(1L, 10L, "AI 课程", "第 1 课.mp4", 1000L, 100L, 20L),
        MediaStoreRow(2L, 20L, "产品课程", "第 2 课.mp4", 2000L, 200L, 30L),
    )

    private class FakeMediaStoreSource(
        private val rows: List<MediaStoreRow>,
    ) : MediaStoreSource {
        var readCount = 0

        override suspend fun readRows(): MediaStoreReadResult {
            readCount += 1
            return MediaStoreReadResult.Success(rows)
        }
    }

    private class FakeAlbumSelectionStore(
        initial: List<AlbumSelection> = emptyList(),
    ) : AlbumSelectionStore {
        val selections = MutableStateFlow(initial)

        override fun observeSelections(): Flow<List<AlbumSelection>> = selections

        override suspend fun saveSelections(selections: List<AlbumSelection>) {
            this.selections.value = selections
        }
    }
}
