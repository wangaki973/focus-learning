package com.wyq.focuslearn.playback.data

import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.playback.domain.PlaybackProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackProgressCodecTest {
    @Test
    fun `进度编码后可以完整恢复`() {
        val progress = PlaybackProgress(
            mediaId = MediaId(42L),
            contentUri = "content://media/external/video/media/42",
            positionMs = 123_456L,
            durationMs = 600_000L,
            isCompleted = false,
            updatedAtEpochMs = 999L,
        )

        val decoded = PlaybackProgressCodec.decode(PlaybackProgressCodec.encode(progress))

        assertEquals(progress, decoded)
    }

    @Test
    fun `损坏记录返回空而不是抛出异常`() {
        assertNull(PlaybackProgressCodec.decode("broken|record"))
        assertNull(PlaybackProgressCodec.decode(""))
    }
}
