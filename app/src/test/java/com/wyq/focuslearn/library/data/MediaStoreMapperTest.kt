package com.wyq.focuslearn.library.data

import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.MediaId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaStoreMapperTest {
    @Test
    fun `相同 bucket 只生成一个相册`() {
        val albums = MediaStoreMapper.toAlbums(
            rows = listOf(
                row(id = 1L, bucketId = 10L, bucketName = "AI 课程"),
                row(id = 2L, bucketId = 10L, bucketName = "AI 课程"),
            ),
            selectedAlbumIds = setOf(AlbumId(10L)),
        )

        assertEquals(1, albums.size)
        assertEquals(2, albums.single().accessibleVideoCount)
        assertTrue(albums.single().isSelected)
    }

    @Test
    fun `缺失相册名称时归入其他本地视频`() {
        val album = MediaStoreMapper.toAlbums(
            rows = listOf(row(id = 3L, bucketId = null, bucketName = null)),
            selectedAlbumIds = emptySet(),
        ).single()

        assertEquals(MediaStoreMapper.OTHER_ALBUM_ID, album.id)
        assertEquals("其他本地视频", album.displayName)
    }

    @Test
    fun `视频按新增时间和媒体 ID 稳定倒序`() {
        val videos = MediaStoreMapper.toVideos(
            rows = listOf(
                row(id = 1L, bucketId = 10L, dateAdded = 100L),
                row(id = 3L, bucketId = 10L, dateAdded = 200L),
                row(id = 2L, bucketId = 10L, dateAdded = 200L),
            ),
            albumId = AlbumId(10L),
        )

        assertEquals(listOf(MediaId(3L), MediaId(2L), MediaId(1L)), videos.map { it.id })
    }

    @Test
    fun `映射视频只生成 content URI 并修正非法数值`() {
        val video = MediaStoreMapper.toVideos(
            rows = listOf(
                row(
                    id = 5L,
                    bucketId = 10L,
                    displayName = "",
                    duration = -1L,
                    size = -1L,
                    dateAdded = -1L,
                ),
            ),
            albumId = AlbumId(10L),
        ).single()

        assertEquals("content://media/external/video/media/5", video.contentUri)
        assertEquals("未命名视频 5", video.displayName)
        assertEquals(0L, video.durationMs)
        assertEquals(0L, video.sizeBytes)
        assertEquals(0L, video.dateAddedEpochSeconds)
    }

    @Test
    fun `无效媒体 ID 被忽略`() {
        val videos = MediaStoreMapper.toVideos(
            rows = listOf(row(id = 0L, bucketId = 10L)),
            albumId = AlbumId(10L),
        )

        assertTrue(videos.isEmpty())
    }

    private fun row(
        id: Long,
        bucketId: Long?,
        bucketName: String? = "课程",
        displayName: String? = "视频 $id.mp4",
        duration: Long = 60_000L,
        size: Long = 1024L,
        dateAdded: Long = 100L,
    ) = MediaStoreRow(
        id = id,
        bucketId = bucketId,
        bucketDisplayName = bucketName,
        displayName = displayName,
        durationMs = duration,
        sizeBytes = size,
        dateAddedEpochSeconds = dateAdded,
    )
}
