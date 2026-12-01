package com.wyq.focuslearn.playback.platform

import androidx.media3.common.PlaybackException
import com.wyq.focuslearn.playback.domain.PlayerError
import org.junit.Assert.assertEquals
import org.junit.Test

class Media3ErrorMapperTest {
    @Test
    fun `权限错误映射为需要权限`() {
        assertEquals(
            PlayerError.PERMISSION_REQUIRED,
            Media3ErrorMapper.map(PlaybackException.ERROR_CODE_IO_NO_PERMISSION),
        )
        assertEquals(
            PlayerError.PERMISSION_REQUIRED,
            Media3ErrorMapper.map(PlaybackException.ERROR_CODE_PERMISSION_DENIED),
        )
    }

    @Test
    fun `文件不存在映射为媒体不可用`() {
        assertEquals(
            PlayerError.MEDIA_UNAVAILABLE,
            Media3ErrorMapper.map(PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND),
        )
    }

    @Test
    fun `解析和解码不支持映射为格式不支持`() {
        assertEquals(
            PlayerError.UNSUPPORTED_FORMAT,
            Media3ErrorMapper.map(PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED),
        )
        assertEquals(
            PlayerError.UNSUPPORTED_FORMAT,
            Media3ErrorMapper.map(PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED),
        )
    }

    @Test
    fun `其他错误映射为读取失败`() {
        assertEquals(
            PlayerError.READ_FAILED,
            Media3ErrorMapper.map(PlaybackException.ERROR_CODE_UNSPECIFIED),
        )
    }
}
