package com.wyq.focuslearn.playback.domain

import com.wyq.focuslearn.library.domain.MediaId
import org.junit.Assert.assertThrows
import org.junit.Test

class PlaybackContractTest {
    @Test
    fun `进度拒绝文件路径和负数值`() {
        assertThrows(IllegalArgumentException::class.java) {
            PlaybackProgress(
                mediaId = MediaId(1L),
                contentUri = "/storage/emulated/0/course.mp4",
                positionMs = 0L,
                durationMs = 1_000L,
                isCompleted = false,
                updatedAtEpochMs = 1L,
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            PlaybackProgress(
                mediaId = MediaId(1L),
                contentUri = "content://media/external/video/media/1",
                positionMs = -1L,
                durationMs = 1_000L,
                isCompleted = false,
                updatedAtEpochMs = 1L,
            )
        }
    }

    @Test
    fun `播放快照拒绝非法倍速`() {
        assertThrows(IllegalArgumentException::class.java) {
            PlaybackSnapshot(playbackSpeed = 1.1f)
        }
    }
}
