package com.wyq.focuslearn.library

import com.wyq.focuslearn.library.data.MediaStoreMapper
import com.wyq.focuslearn.library.data.MediaStoreRow
import kotlin.system.measureTimeMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryPerformanceTest {
    @Test
    fun `5000 条媒体记录可以快速完成分组与排序`() {
        val rows = (1L..5_000L).map { id ->
            MediaStoreRow(
                id = id,
                bucketId = id % 50L,
                bucketDisplayName = "课程 ${id % 50L}",
                displayName = "第 $id 课.mp4",
                durationMs = id * 1_000L,
                sizeBytes = id * 100L,
                dateAddedEpochSeconds = id % 100L,
            )
        }

        var albumCount = 0
        var videoCount = 0
        val elapsedMs = measureTimeMillis {
            val albums = MediaStoreMapper.toAlbums(rows, emptySet())
            albumCount = albums.size
            videoCount = albums.sumOf { album ->
                MediaStoreMapper.toVideos(rows, album.id).size
            }
        }

        assertEquals(50, albumCount)
        assertEquals(5_000, videoCount)
        assertTrue("分组与排序耗时 ${elapsedMs} ms", elapsedMs < 2_000L)
    }
}
