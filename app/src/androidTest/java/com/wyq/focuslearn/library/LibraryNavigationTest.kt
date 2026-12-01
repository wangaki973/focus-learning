package com.wyq.focuslearn.library

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wyq.focuslearn.design.FocusLearnTheme
import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.domain.PlayableMedia
import com.wyq.focuslearn.library.ui.videos.PlayableMediaPreviewScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LibraryNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 播放契约确认页显示媒体类型并可返回() {
        var backCount = 0
        composeRule.setContent {
            FocusLearnTheme {
                PlayableMediaPreviewScreen(
                    media = PlayableMedia(
                        mediaId = MediaId(1L),
                        contentUri = "content://media/external/video/media/1",
                        displayName = "第一课.mp4",
                        durationMs = 1_000L,
                    ),
                    onBack = { backCount += 1 },
                )
            }
        }

        composeRule.onNodeWithText("第一课.mp4").assertIsDisplayed()
        composeRule.onNodeWithText("媒体地址类型：content://").assertIsDisplayed()
        composeRule.onNodeWithText("返回课程列表").performClick()

        assertEquals(1, backCount)
    }
}
