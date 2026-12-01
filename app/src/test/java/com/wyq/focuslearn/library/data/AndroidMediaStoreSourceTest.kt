package com.wyq.focuslearn.library.data

import android.provider.MediaStore
import com.wyq.focuslearn.library.domain.LibraryError
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidMediaStoreSourceTest {
    @Test
    fun `查询成功时返回媒体行`() = runTest {
        val rows = listOf(
            MediaStoreRow(
                id = 1L,
                bucketId = 10L,
                bucketDisplayName = "课程",
                displayName = "第 1 课.mp4",
                durationMs = 1000L,
                sizeBytes = 2000L,
                dateAddedEpochSeconds = 100L,
            ),
        )
        val source = AndroidMediaStoreSource(
            queryRows = { rows },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = source.readRows()

        assertEquals(rows, (result as MediaStoreReadResult.Success).rows)
    }

    @Test
    fun `权限异常映射为需要权限`() = runTest {
        val source = AndroidMediaStoreSource(
            queryRows = { throw SecurityException("denied") },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = source.readRows()

        assertEquals(
            LibraryError.PERMISSION_REQUIRED,
            (result as MediaStoreReadResult.Failure).error,
        )
    }

    @Test
    fun `其他查询异常映射为查询失败`() = runTest {
        val source = AndroidMediaStoreSource(
            queryRows = { error("provider failed") },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = source.readRows()

        assertEquals(LibraryError.QUERY_FAILED, (result as MediaStoreReadResult.Failure).error)
    }

    @Test
    fun `投影只包含允许字段且不读取 DATA`() {
        assertTrue(AndroidMediaStoreSource.VIDEO_PROJECTION.contains(MediaStore.Video.Media._ID))
        assertTrue(AndroidMediaStoreSource.VIDEO_PROJECTION.contains(MediaStore.Video.Media.BUCKET_ID))
        assertTrue(AndroidMediaStoreSource.VIDEO_PROJECTION.contains(MediaStore.Video.Media.BUCKET_DISPLAY_NAME))
        assertFalse(AndroidMediaStoreSource.VIDEO_PROJECTION.contains(MediaStore.Video.Media.DATA))
    }
}
