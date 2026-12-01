package com.wyq.focuslearn.library.data

import com.wyq.focuslearn.library.domain.VideoAccessScope
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoPermissionEvaluatorTest {
    @Test
    fun `从未请求权限时返回未请求`() {
        val result = VideoPermissionEvaluator.evaluate(
            VideoPermissionSnapshot(previouslyRequested = false),
        )

        assertEquals(VideoAccessScope.NOT_REQUESTED, result)
    }

    @Test
    fun `完整视频权限优先返回全部访问`() {
        val result = VideoPermissionEvaluator.evaluate(
            VideoPermissionSnapshot(
                fullAccessGranted = true,
                selectedAccessGranted = true,
                previouslyRequested = true,
            ),
        )

        assertEquals(VideoAccessScope.FULL, result)
    }

    @Test
    fun `Android 14 以上选中媒体权限返回部分访问`() {
        val result = VideoPermissionEvaluator.evaluate(
            VideoPermissionSnapshot(
                selectedAccessGranted = true,
                previouslyRequested = true,
                supportsPartialAccess = true,
            ),
        )

        assertEquals(VideoAccessScope.PARTIAL, result)
    }

    @Test
    fun `Android 13 忽略选中媒体权限`() {
        val result = VideoPermissionEvaluator.evaluate(
            VideoPermissionSnapshot(
                selectedAccessGranted = true,
                previouslyRequested = true,
                supportsPartialAccess = false,
                shouldShowRationale = true,
            ),
        )

        assertEquals(VideoAccessScope.DENIED, result)
    }

    @Test
    fun `拒绝后仍可解释原因时返回普通拒绝`() {
        val result = VideoPermissionEvaluator.evaluate(
            VideoPermissionSnapshot(
                previouslyRequested = true,
                shouldShowRationale = true,
            ),
        )

        assertEquals(VideoAccessScope.DENIED, result)
    }

    @Test
    fun `请求过且不再显示原因时返回永久拒绝`() {
        val result = VideoPermissionEvaluator.evaluate(
            VideoPermissionSnapshot(
                previouslyRequested = true,
                shouldShowRationale = false,
            ),
        )

        assertEquals(VideoAccessScope.PERMANENTLY_DENIED, result)
    }
}
