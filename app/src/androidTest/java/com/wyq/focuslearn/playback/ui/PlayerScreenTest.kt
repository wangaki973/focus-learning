package com.wyq.focuslearn.playback.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wyq.focuslearn.design.FocusLearnTheme
import com.wyq.focuslearn.playback.domain.PlaybackPhase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlayerScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 准备中显示明确反馈() {
        composeRule.setPlayerContent(
            PlayerUiState(
                title = "第一课.mp4",
                phase = PlaybackPhase.PREPARING,
            ),
        )

        composeRule.onNodeWithText("正在准备视频").assertIsDisplayed()
    }

    @Test
    fun 播放中点击暂停按钮发送切换事件() {
        var toggled = 0
        composeRule.setPlayerContent(
            state = PlayerUiState(
                title = "第一课.mp4",
                phase = PlaybackPhase.READY,
                isPlaying = true,
            ),
            onTogglePlayback = { toggled += 1 },
        )

        composeRule.onNodeWithContentDescription("暂停").performClick()

        assertEquals(1, toggled)
    }

    @Test
    fun 播放结束显示重新播放() {
        var replayed = 0
        composeRule.setPlayerContent(
            state = PlayerUiState(
                title = "第一课.mp4",
                phase = PlaybackPhase.ENDED,
            ),
            onReplay = { replayed += 1 },
        )

        composeRule.onNodeWithText("重新播放").performClick()

        assertEquals(1, replayed)
    }

    @Test
    fun 显示当前位置总时长和完整标题语义() {
        val title = "这是一个很长但辅助功能必须完整读出的课程视频标题.mp4"
        composeRule.setPlayerContent(
            PlayerUiState(
                title = title,
                phase = PlaybackPhase.READY,
                positionMs = 125_000L,
                durationMs = 600_000L,
            ),
        )

        composeRule.onNodeWithText("02:05 / 10:00").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("课程标题：$title").assertIsDisplayed()
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.setPlayerContent(
        state: PlayerUiState,
        onTogglePlayback: () -> Unit = {},
        onReplay: () -> Unit = {},
    ) {
        setContent {
            FocusLearnTheme {
                PlayerScreen(
                    state = state,
                    onBack = {},
                    onTogglePlayback = onTogglePlayback,
                    onReplay = onReplay,
                    onToggleControls = {},
                    onSeekBack = {},
                    onSeekForward = {},
                    onSeekStarted = {},
                    onSeekChanged = {},
                    onSeekFinished = {},
                    onSetSpeed = {},
                    onToggleFullscreen = {},
                    onRetry = {},
                    onRestorePermission = {},
                    videoSurface = {},
                )
            }
        }
    }
}
