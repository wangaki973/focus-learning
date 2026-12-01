package com.wyq.focuslearn.library.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LibraryContractTest {
    @Test
    fun `可播放媒体接受 content URI`() {
        val media = PlayableMedia(
            mediaId = MediaId(7L),
            contentUri = "content://media/external/video/media/7",
            displayName = "第 1 课.mp4",
            durationMs = 90_000L,
        )

        assertEquals(MediaId(7L), media.mediaId)
    }

    @Test
    fun `可播放媒体拒绝绝对文件路径`() {
        assertThrows(IllegalArgumentException::class.java) {
            PlayableMedia(
                mediaId = MediaId(7L),
                contentUri = "/storage/emulated/0/Movies/course.mp4",
                displayName = "课程.mp4",
                durationMs = 90_000L,
            )
        }
    }

    @Test
    fun `领域时长与大小不能为负数`() {
        assertThrows(IllegalArgumentException::class.java) {
            LearningVideo(
                id = MediaId(3L),
                albumId = AlbumId(1L),
                contentUri = "content://media/external/video/media/3",
                displayName = "课程.mp4",
                durationMs = -1L,
                sizeBytes = 10L,
                dateAddedEpochSeconds = 1L,
            )
        }
    }
}
