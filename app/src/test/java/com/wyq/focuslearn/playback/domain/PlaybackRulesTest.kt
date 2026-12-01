package com.wyq.focuslearn.playback.domain

import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.domain.PlayableMedia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackRulesTest {
    private val media = PlayableMedia(
        mediaId = MediaId(1L),
        contentUri = "content://media/external/video/media/1",
        displayName = "第一课.mp4",
        durationMs = 600_000L,
    )

    @Test
    fun `未完成且 URI 一致时恢复保存位置`() {
        val progress = progress(positionMs = 120_000L)

        assertEquals(120_000L, PlaybackRules.restorePosition(media, progress))
    }

    @Test
    fun `少于 5 秒或已完成或 URI 变化时从头开始`() {
        assertEquals(0L, PlaybackRules.restorePosition(media, progress(positionMs = 4_999L)))
        assertEquals(
            0L,
            PlaybackRules.restorePosition(media, progress(positionMs = 590_000L, isCompleted = true)),
        )
        assertEquals(
            0L,
            PlaybackRules.restorePosition(
                media,
                progress(positionMs = 120_000L).copy(contentUri = "content://media/other/1"),
            ),
        )
    }

    @Test
    fun `长视频达到 95 percent 或剩余 30 秒时完成`() {
        assertTrue(PlaybackRules.isCompleted(positionMs = 570_000L, durationMs = 600_000L))
        assertTrue(PlaybackRules.isCompleted(positionMs = 571_000L, durationMs = 600_000L))
        assertFalse(PlaybackRules.isCompleted(positionMs = 500_000L, durationMs = 600_000L))
    }

    @Test
    fun `30 秒内短视频只使用 95 percent 规则`() {
        assertFalse(PlaybackRules.isCompleted(positionMs = 5_000L, durationMs = 20_000L))
        assertTrue(PlaybackRules.isCompleted(positionMs = 19_000L, durationMs = 20_000L))
    }

    @Test
    fun `前后 10 秒跳转被裁剪到有效范围`() {
        assertEquals(0L, PlaybackRules.seekPosition(5_000L, -10_000L, 60_000L))
        assertEquals(60_000L, PlaybackRules.seekPosition(55_000L, 10_000L, 60_000L))
        assertEquals(25_000L, PlaybackRules.seekPosition(15_000L, 10_000L, 60_000L))
    }

    @Test
    fun `只接受 6 档倍速且非法存量值回退`() {
        assertEquals(
            listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f),
            PlaybackRules.ALLOWED_SPEEDS,
        )
        assertTrue(PlaybackRules.isAllowedSpeed(1.5f))
        assertFalse(PlaybackRules.isAllowedSpeed(1.1f))
        assertEquals(1.0f, PlaybackRules.normalizeStoredSpeed(1.1f))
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
}
