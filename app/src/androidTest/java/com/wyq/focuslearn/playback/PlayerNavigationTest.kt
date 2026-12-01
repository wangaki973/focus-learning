package com.wyq.focuslearn.playback

import com.wyq.focuslearn.library.domain.MediaId
import com.wyq.focuslearn.library.domain.PlayableMedia
import com.wyq.focuslearn.navigation.AppDestination
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerNavigationTest {
    @Test
    fun 播放路由编码媒体名称与ContentUri() {
        val route = AppDestination.Player.createRoute(
            PlayableMedia(
                mediaId = MediaId(1L),
                contentUri = "content://media/external/video/media/1",
                displayName = "第一课 你好.mp4",
                durationMs = 1_000L,
            ),
        )

        assertTrue(route.startsWith("player/1/1000"))
        assertTrue(route.contains("content%3A%2F%2F"))
    }
}
