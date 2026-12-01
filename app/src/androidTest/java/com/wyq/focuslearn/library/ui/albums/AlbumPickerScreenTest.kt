package com.wyq.focuslearn.library.ui.albums

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wyq.focuslearn.design.FocusLearnTheme
import com.wyq.focuslearn.library.domain.AlbumAvailability
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LearningAlbum
import com.wyq.focuslearn.library.domain.LibraryError
import com.wyq.focuslearn.library.domain.VideoAccessScope
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AlbumPickerScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 点击相册会发送切换选择事件() {
        var toggled: AlbumId? = null
        composeRule.setContent {
            FocusLearnTheme {
                AlbumPickerScreen(
                    state = stateWithAlbums(),
                    onToggleAlbum = { toggled = it },
                    onSearchQueryChange = {},
                    onSave = {},
                    onRefresh = {},
                    onBack = {},
                    onIncreaseAccess = {},
                )
            }
        }

        composeRule.onNodeWithText("AI 课程").performClick()

        assertEquals(AlbumId(10L), toggled)
    }

    @Test
    fun 部分权限显示增加授权入口() {
        composeRule.setContent {
            FocusLearnTheme {
                AlbumPickerScreen(
                    state = stateWithAlbums().copy(accessScope = VideoAccessScope.PARTIAL),
                    onToggleAlbum = {},
                    onSearchQueryChange = {},
                    onSave = {},
                    onRefresh = {},
                    onBack = {},
                    onIncreaseAccess = {},
                )
            }
        }

        composeRule.onNodeWithText("当前只能访问部分视频").assertIsDisplayed()
        composeRule.onNodeWithText("增加授权").assertIsDisplayed()
    }

    @Test
    fun 没有本地视频时显示空状态() {
        composeRule.setContent {
            FocusLearnTheme {
                AlbumPickerScreen(
                    state = AlbumPickerUiState(accessScope = VideoAccessScope.FULL),
                    onToggleAlbum = {},
                    onSearchQueryChange = {},
                    onSave = {},
                    onRefresh = {},
                    onBack = {},
                    onIncreaseAccess = {},
                )
            }
        }

        composeRule.onNodeWithText("没有找到本地视频相册").assertIsDisplayed()
    }

    @Test
    fun 搜索无结果时显示筛选空状态() {
        composeRule.setContent {
            FocusLearnTheme {
                AlbumPickerScreen(
                    state = AlbumPickerUiState(
                        accessScope = VideoAccessScope.FULL,
                        searchQuery = "不存在的课程",
                    ),
                    onToggleAlbum = {},
                    onSearchQueryChange = {},
                    onSave = {},
                    onRefresh = {},
                    onBack = {},
                    onIncreaseAccess = {},
                )
            }
        }

        composeRule.onNodeWithText("没有匹配的相册").assertIsDisplayed()
    }

    @Test
    fun 查询失败时可以重试() {
        var retried = false
        composeRule.setContent {
            FocusLearnTheme {
                AlbumPickerScreen(
                    state = AlbumPickerUiState(
                        accessScope = VideoAccessScope.FULL,
                        error = LibraryError.QUERY_FAILED,
                    ),
                    onToggleAlbum = {},
                    onSearchQueryChange = {},
                    onSave = {},
                    onRefresh = { retried = true },
                    onBack = {},
                    onIncreaseAccess = {},
                )
            }
        }

        composeRule.onNodeWithText("重试").performClick()

        assertEquals(true, retried)
    }

    private fun stateWithAlbums() = AlbumPickerUiState(
        accessScope = VideoAccessScope.FULL,
        albums = listOf(
            LearningAlbum(
                id = AlbumId(10L),
                displayName = "AI 课程",
                accessibleVideoCount = 12,
                isSelected = false,
                availability = AlbumAvailability.AVAILABLE,
            ),
        ),
    )
}
