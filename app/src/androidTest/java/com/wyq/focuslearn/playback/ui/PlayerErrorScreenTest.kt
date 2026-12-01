package com.wyq.focuslearn.playback.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wyq.focuslearn.design.FocusLearnTheme
import com.wyq.focuslearn.playback.domain.PlaybackPhase
import com.wyq.focuslearn.playback.domain.PlayerError
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlayerErrorScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 权限撤回显示恢复权限入口() {
        var restored = 0
        composeRule.setErrorContent(
            error = PlayerError.PERMISSION_REQUIRED,
            onRestorePermission = { restored += 1 },
        )

        composeRule.onNodeWithText("视频权限已失效").assertIsDisplayed()
        composeRule.onNodeWithText("恢复视频权限").performClick()
        assertEquals(1, restored)
    }

    @Test
    fun 视频失效和格式不支持提供返回入口() {
        composeRule.setErrorContent(PlayerError.MEDIA_UNAVAILABLE)
        composeRule.onNodeWithText("视频已不可用").assertIsDisplayed()
        composeRule.onNodeWithText("返回课程列表").assertIsDisplayed()
    }

    @Test
    fun 一般读取失败提供重试入口() {
        var retried = 0
        composeRule.setErrorContent(
            error = PlayerError.READ_FAILED,
            onRetry = { retried += 1 },
        )

        composeRule.onNodeWithText("读取视频失败").assertIsDisplayed()
        composeRule.onNodeWithText("重试").performClick()
        assertEquals(1, retried)
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.setErrorContent(
        error: PlayerError,
        onRetry: () -> Unit = {},
        onRestorePermission: () -> Unit = {},
    ) {
        setContent {
            FocusLearnTheme {
                PlayerScreen(
                    state = PlayerUiState(
                        title = "第一课.mp4",
                        phase = PlaybackPhase.ERROR,
                        error = error,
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
                    onRetry = onRetry,
                    onRestorePermission = onRestorePermission,
                    videoSurface = {},
                )
            }
        }
    }
}
