package com.wyq.focuslearn.library.ui.home

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.wyq.focuslearn.design.FocusLearnTheme
import com.wyq.focuslearn.library.domain.AlbumAvailability
import com.wyq.focuslearn.library.domain.AlbumId
import com.wyq.focuslearn.library.domain.LearningAlbum
import com.wyq.focuslearn.library.domain.VideoAccessScope
import org.junit.Rule
import org.junit.Test

class CourseHomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 首页只展示仓储提供的已选课程() {
        composeRule.setContent {
            FocusLearnTheme {
                CourseHomeScreen(
                    state = CourseHomeUiState(
                        accessScope = VideoAccessScope.FULL,
                        albums = listOf(album("AI 课程")),
                    ),
                    onManageAlbums = {},
                    onOpenAlbum = {},
                    onRefresh = {},
                    onIncreaseAccess = {},
                )
            }
        }

        composeRule.onNodeWithText("AI 课程").assertIsDisplayed()
        composeRule.onAllNodesWithText("娱乐视频").assertCountEquals(0)
    }

    @Test
    fun 没有选择课程时引导添加学习相册() {
        composeRule.setContent {
            FocusLearnTheme {
                CourseHomeScreen(
                    state = CourseHomeUiState(accessScope = VideoAccessScope.FULL),
                    onManageAlbums = {},
                    onOpenAlbum = {},
                    onRefresh = {},
                    onIncreaseAccess = {},
                )
            }
        }

        composeRule.onNodeWithText("还没有学习分类").assertIsDisplayed()
        composeRule.onNodeWithText("选择学习相册").assertIsDisplayed()
    }

    @Test
    fun 不可用课程仍保留并说明状态() {
        composeRule.setContent {
            FocusLearnTheme {
                CourseHomeScreen(
                    state = CourseHomeUiState(
                        accessScope = VideoAccessScope.PARTIAL,
                        albums = listOf(
                            album("产品课程").copy(
                                accessibleVideoCount = 0,
                                availability = AlbumAvailability.UNAVAILABLE,
                            ),
                        ),
                    ),
                    onManageAlbums = {},
                    onOpenAlbum = {},
                    onRefresh = {},
                    onIncreaseAccess = {},
                )
            }
        }

        composeRule.onNodeWithText("产品课程").assertIsDisplayed()
        composeRule.onNodeWithText("暂时无法访问").assertIsDisplayed()
        composeRule.onNodeWithText("当前只能访问部分视频").assertIsDisplayed()
    }

    private fun album(name: String) = LearningAlbum(
        id = AlbumId(10L),
        displayName = name,
        accessibleVideoCount = 12,
        isSelected = true,
        availability = AlbumAvailability.AVAILABLE,
    )
}
