package com.wyq.focuslearn.playback.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wyq.focuslearn.design.FocusLearnTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlaybackSpeedSelectorTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun 可以从六档倍速中选择() {
        var selected: Float? = null
        composeRule.setContent {
            FocusLearnTheme {
                PlaybackSpeedSelector(
                    selectedSpeed = 1.0f,
                    onSpeedSelected = { selected = it },
                )
            }
        }

        composeRule.onNodeWithText("1x").performClick()
        composeRule.onNodeWithText("1.5x").performClick()

        assertEquals(1.5f, selected)
    }
}
