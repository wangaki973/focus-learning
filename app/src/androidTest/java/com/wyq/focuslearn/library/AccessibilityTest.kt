package com.wyq.focuslearn.library

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.wyq.focuslearn.design.FocusLearnTheme
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LearningVideo
import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.ui.videos.VideoListScreen
import com.wyq.focuslearn.library.ui.videos.VideoListUiState
import org.junit.Rule
import org.junit.Test

class AccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 视频完整名称与缩略图具有可读语义() {
        val fullName = "这是一个很长但辅助功能必须完整读出的课程视频名称.mp4"
        composeRule.setContent {
            FocusLearnTheme {
                VideoListScreen(
                    state = VideoListUiState(
                        albumName = "AI 课程",
                        videos = listOf(
                            LearningVideo(
                                id = MediaId(1L),
                                albumId = AlbumId(10L),
                                contentUri = "content://media/external/video/media/1",
                                displayName = fullName,
                                durationMs = 1_000L,
                                sizeBytes = 1_024L,
                                dateAddedEpochSeconds = 1L,
                            ),
                        ),
                    ),
                    onBack = {},
                    onRefresh = {},
                    onOpenVideo = {},
                    loadThumbnail = { _, _, _ ->
                        Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription("视频：$fullName").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(
            "$fullName 的视频缩略图",
            useUnmergedTree = true,
        ).assertIsDisplayed()
        composeRule.onNodeWithText("返回").assertIsDisplayed()
        composeRule.onNodeWithText("刷新").assertIsDisplayed()
    }
}
