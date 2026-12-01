package com.wyq.focuslearn.playback

import android.content.res.Resources
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.wyq.focuslearn.design.FocusLearnTheme
import com.wyq.focuslearn.playback.domain.PlaybackPhase
import com.wyq.focuslearn.playback.ui.PlayerScreen
import com.wyq.focuslearn.playback.ui.PlayerUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlayerAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 核心播放控制具有完整语义与最小触控范围() {
        val title = "完整课程标题.mp4"
        composeRule.setContent {
            FocusLearnTheme {
                PlayerScreen(
                    state = PlayerUiState(
                        title = title,
                        phase = PlaybackPhase.READY,
                        isPlaying = true,
                        positionMs = 30_000L,
                        durationMs = 120_000L,
                    ),
                    onBack = {},
                    onTogglePlayback = {},
                    onReplay = {},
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

        composeRule.onNodeWithContentDescription("课程标题：$title").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("播放进度").assertIsDisplayed()
        composeRule.onNodeWithText("−10 秒").assertIsDisplayed()
        composeRule.onNodeWithText("+10 秒").assertIsDisplayed()
        composeRule.onNodeWithText("全屏").assertIsDisplayed()

        val pauseBounds = composeRule.onNodeWithContentDescription("暂停")
            .fetchSemanticsNode().boundsInRoot
        val density = Resources.getSystem().displayMetrics.density
        assertTrue(pauseBounds.width >= 48f * density)
        assertTrue(pauseBounds.height >= 48f * density)
    }
}
