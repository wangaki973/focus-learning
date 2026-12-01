package com.wyq.focuslearn.playback.data

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.playback.domain.PlaybackProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaybackProgressRepositoryTest {
    @Test
    fun 进度和默认倍速可以跨仓储实例恢复() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val mediaId = MediaId(8_888_001L)
        val progress = PlaybackProgress(
            mediaId = mediaId,
            contentUri = "content://media/external/video/media/${mediaId.value}",
            positionMs = 30_000L,
            durationMs = 120_000L,
            isCompleted = false,
            updatedAtEpochMs = 1L,
        )
        val firstRepository = DataStorePlaybackProgressRepository(context)
        firstRepository.saveProgress(progress)
        firstRepository.saveDefaultSpeed(1.5f)

        val rebuiltRepository = DataStorePlaybackProgressRepository(context)

        assertEquals(progress, rebuiltRepository.observeProgress(mediaId).first())
        assertEquals(1.5f, rebuiltRepository.observeDefaultSpeed().first())
    }
}
