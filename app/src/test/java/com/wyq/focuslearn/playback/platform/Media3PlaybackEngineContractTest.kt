package com.wyq.focuslearn.playback.platform

import androidx.media3.common.PlaybackException
import com.wyq.focuslearn.playback.domain.PlayerError
import org.junit.Assert.assertEquals
import org.junit.Test

class Media3PlaybackEngineContractTest {
    @Test
    fun `Media3 异常只通过领域错误向内传递`() {
        assertEquals(
            PlayerError.MEDIA_UNAVAILABLE,
            Media3ErrorMapper.map(PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND),
        )
    }
}
