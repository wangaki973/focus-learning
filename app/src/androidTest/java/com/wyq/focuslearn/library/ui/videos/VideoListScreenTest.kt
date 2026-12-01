package com.wyq.focuslearn.library.ui.videos

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wyq.focuslearn.design.FocusLearnTheme
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LearningVideo
import com.wyq.focuslearn.library.domain.MediaId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class VideoListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 视频条目展示名称时长与大小并可点击() {
        var opened: MediaId? = null
        composeRule.setContent {
            FocusLearnTheme {
                VideoListScreen(
                    state = VideoListUiState(
                        albumName = "AI 课程",
                        videos = listOf(video()),
                    ),
                    onBack = {},
                    onRefresh = {},
                    onOpenVideo = { opened = it },
                )
            }
        }

        composeRule.onNodeWithText("第 1 课：认识大模型.mp4").assertIsDisplayed()
        composeRule.onNodeWithText("02:05 · 10.0 MB").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("视频：第 1 课：认识大模型.mp4").performClick()

        assertEquals(MediaId(1L), opened)
    }

    @Test
    fun 空分类显示明确提示() {
        composeRule.setContent {
            FocusLearnTheme {
                VideoListScreen(
                    state = VideoListUiState(albumName = "空课程"),
                    onBack = {},
                    onRefresh = {},
                    onOpenVideo = {},
                )
            }
        }

        composeRule.onNodeWithText("这个分类暂时没有可访问视频").assertIsDisplayed()
    }

    @Test
    fun 超长名称保留完整无障碍描述() {
        val longName = "这是一个用于验证两行截断但无障碍仍能读出完整内容的超长课程视频名称.mp4"
        composeRule.setContent {
            FocusLearnTheme {
                VideoListScreen(
                    state = VideoListUiState(videos = listOf(video().copy(displayName = longName))),
                    onBack = {},
                    onRefresh = {},
                    onOpenVideo = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("视频：$longName").assertIsDisplayed()
    }

    private fun video() = LearningVideo(
        id = MediaId(1L),
        albumId = AlbumId(10L),
        contentUri = "content://media/external/video/media/1",
        displayName = "第 1 课：认识大模型.mp4",
        durationMs = 125_000L,
        sizeBytes = 10L * 1024L * 1024L,
        dateAddedEpochSeconds = 100L,
    )
}
