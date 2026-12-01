package com.wyq.focuslearn.library.ui.permission

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wyq.focuslearn.design.FocusLearnTheme
import com.wyq.focuslearn.library.domain.VideoAccessScope
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PermissionScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 首次使用先解释用途再请求权限() {
        var requested = false
        composeRule.setContent {
            FocusLearnTheme {
                PermissionScreen(
                    state = PermissionUiState(VideoAccessScope.NOT_REQUESTED),
                    onRequestPermission = { requested = true },
                    onOpenSettings = {},
                    onExit = {},
                    onContinue = {},
                )
            }
        }

        composeRule.onNodeWithText("允许读取本地视频").assertIsDisplayed()
        composeRule.onNodeWithText("继续").performClick()

        assertTrue(requested)
    }

    @Test
    fun 永久拒绝时显示前往设置() {
        composeRule.setContent {
            FocusLearnTheme {
                PermissionScreen(
                    state = PermissionUiState(VideoAccessScope.PERMANENTLY_DENIED),
                    onRequestPermission = {},
                    onOpenSettings = {},
                    onExit = {},
                    onContinue = {},
                )
            }
        }

        composeRule.onNodeWithText("前往设置").assertIsDisplayed()
    }

    @Test
    fun 部分访问时允许继续并显示提示() {
        composeRule.setContent {
            FocusLearnTheme {
                PermissionScreen(
                    state = PermissionUiState(VideoAccessScope.PARTIAL),
                    onRequestPermission = {},
                    onOpenSettings = {},
                    onExit = {},
                    onContinue = {},
                )
            }
        }

        composeRule.onNodeWithText("当前只能访问部分视频").assertIsDisplayed()
        composeRule.onNodeWithText("进入课程库").assertIsDisplayed()
    }
}
